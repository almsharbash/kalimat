package com.kalimat.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.ApiException
import com.kalimat.app.data.NET_MSG
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.util.Pbkdf2
import com.kalimat.app.util.Validators
import com.kalimat.app.util.Validators.emailOk
import com.kalimat.app.util.Validators.latin
import com.kalimat.app.util.Validators.normEmail
import com.kalimat.app.util.Validators.pwOk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

enum class AuthScr { LOGIN, REGISTER, VERIFY, FORGOT, RESET }

data class AuthState(
    val screen: AuthScr = AuthScr.LOGIN,
    val email: String = "",
    val errors: Map<String, String> = emptyMap(),
    val busy: Boolean = false,
)

/** منطق AUTH_FORMS في النسخة الأصلية (register / verify / login / forgot / reset) بالحرف. */
class AuthViewModel : ViewModel() {
    private val app = KalimatApp.instance
    private val _s = MutableStateFlow(AuthState())
    val state: StateFlow<AuthState> = _s.asStateFlow()
    private var lastSend = 0L

    fun reset() { _s.value = AuthState() }

    /** data-act="auth-go": يحمل البريد المكتوب إلى الشاشة التالية */
    fun go(screen: AuthScr, typedEmail: String?) {
        val em = (typedEmail ?: _s.value.email).trim()
        _s.value = AuthState(screen = screen, email = em)
    }

    private fun clearErr() = _s.update { it.copy(errors = emptyMap()) }
    private fun err(field: String, msg: String) = _s.update { it.copy(errors = it.errors + (field to msg)) }
    private fun toast(m: String) = ToastBus.show(m)

    /** apiFail(): true عند المعالجة، وإلا يُرمى الخطأ */
    private fun apiFail(x: ApiException, field: String): Boolean {
        if (x.net) { toast(NET_MSG); return false }
        if (x.status == 401 && x.code == "unauthorized") { toast("انتهت الجلسة، سجّل الدخول من جديد."); return false }
        if (x.status >= 429) toast(x.msg) else err(field, x.msg)
        return false
    }

    private fun guarded(block: suspend () -> Unit) {
        if (_s.value.busy) return
        _s.update { it.copy(busy = true) }
        viewModelScope.launch {
            try { block() } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                toast("حدث خطأ غير متوقع.")
            } finally { _s.update { it.copy(busy = false) } }
        }
    }

    private suspend fun derive(pw: String, email: String) =
        withContext(Dispatchers.Default) { Pbkdf2.derivePw(pw, email) }

    private fun body(vararg kv: Pair<String, String>): JsonObject = buildJsonObject { kv.forEach { (k, v) -> put(k, v) } }

    private fun startSession(r: JsonObject, remember: Boolean) {
        val user = r["user"] as JsonObject
        val token = (r["token"] as JsonPrimitive).content
        app.session.start(user, token, remember)
    }

    // ---------------- register ----------------
    fun register(nameIn: String, emailIn: String, pw: String, pw2: String, terms: Boolean) {
        clearErr()
        val name = nameIn.trim(); val email = normEmail(emailIn)
        var bad = false
        fun b(n: String, m: String) { err(n, m); bad = true }
        if (!Validators.validName(name)) b("name", "الاسم حروف فقط (٢–٤٠) دون رموز أو إيموجي.")
        if (!emailOk(email)) b("email", "اكتب بريداً إلكترونياً صحيحاً.")
        if (!pwOk(pw)) b("password", "٨ أحرف على الأقل وتشمل حرفاً ورقماً.")
        else if (pw != pw2) b("password2", "كلمتا المرور غير متطابقتين.")
        if (!terms) b("terms", "يجب الموافقة على الشروط للمتابعة.")
        if (bad) return
        guarded {
            try {
                app.api.call("/api/register", body("name" to name, "email" to email, "pw" to derive(pw, email)))
            } catch (x: ApiException) { apiFail(x, "email"); return@guarded }
            lastSend = System.currentTimeMillis()
            _s.value = AuthState(screen = AuthScr.VERIFY, email = email)
            toast("أرسلنا رمز التأكيد إلى بريدك")
        }
    }

    // ---------------- verify ----------------
    fun verify(codeIn: String) {
        clearErr()
        val email = _s.value.email; val code = latin(codeIn)
        if (!Regex("^\\d{6}$").matches(code)) { err("code", "اكتب الرمز المكوّن من ٦ أرقام."); return }
        guarded {
            val r = try { app.api.call("/api/verify", body("email" to email, "code" to code)) }
            catch (x: ApiException) { apiFail(x, "code"); return@guarded }
            startSession(r, true)
            toast("تم تأكيد بريدك. أهلاً بك في كلمات!")
        }
    }

    // ---------------- login ----------------
    fun login(emailIn: String, pw: String, remember: Boolean) {
        clearErr()
        val email = normEmail(emailIn)
        if (!emailOk(email) || pw.isEmpty()) { err("password", "أدخل البريد وكلمة المرور."); return }
        guarded {
            val r = try { app.api.call("/api/login", body("email" to email, "pw" to derive(pw, email))) }
            catch (x: ApiException) {
                when {
                    x.net -> toast(NET_MSG)
                    x.code == "unverified" -> {
                        runCatching { app.api.call("/api/resend", body("email" to email)); lastSend = System.currentTimeMillis() }
                        _s.value = AuthState(screen = AuthScr.VERIFY, email = email)
                        toast("أكّد بريدك أولاً. أرسلنا رمزاً جديداً.")
                    }
                    x.code == "bad_credentials" -> err("password", "البريد أو كلمة المرور غير صحيحة.")
                    else -> apiFail(x, "password")
                }
                return@guarded
            }
            startSession(r, remember)
        }
    }

    // ---------------- forgot ----------------
    fun forgot(emailIn: String) {
        clearErr()
        val email = normEmail(emailIn)
        if (!emailOk(email)) { err("email", "اكتب بريداً إلكترونياً صحيحاً."); return }
        guarded {
            try { app.api.call("/api/forgot", body("email" to email)) }
            catch (x: ApiException) { apiFail(x, "email"); return@guarded }
            lastSend = System.currentTimeMillis()
            _s.value = AuthState(screen = AuthScr.RESET, email = email)
            toast("إن كان البريد مسجّلاً فقد أرسلنا إليه رمزاً.")
        }
    }

    // ---------------- reset ----------------
    fun reset(codeIn: String, pw: String, pw2: String) {
        clearErr()
        val email = _s.value.email; val code = latin(codeIn)
        if (!Regex("^\\d{6}$").matches(code)) { err("code", "اكتب الرمز المكوّن من ٦ أرقام."); return }
        if (!pwOk(pw)) { err("password", "٨ أحرف على الأقل وتشمل حرفاً ورقماً."); return }
        if (pw != pw2) { err("password2", "كلمتا المرور غير متطابقتين."); return }
        guarded {
            try { app.api.call("/api/reset", body("email" to email, "code" to code, "pw" to derive(pw, email))) }
            catch (x: ApiException) { apiFail(x, "code"); return@guarded }
            _s.value = AuthState(screen = AuthScr.LOGIN, email = email)
            toast("تم تغيير كلمة المرور. سجّل الدخول الآن.")
        }
    }

    // ---------------- resendCode ----------------
    fun resend(kind: String) {
        val email = _s.value.email
        val w = 30_000 - (System.currentTimeMillis() - lastSend)
        if (w > 0) { toast("انتظر " + Validators.arDigits(Math.ceil(w / 1000.0).toInt()) + " ثانية قبل إعادة الإرسال"); return }
        lastSend = System.currentTimeMillis()
        viewModelScope.launch {
            try {
                app.api.call(if (kind == "reset") "/api/forgot" else "/api/resend", body("email" to email))
                toast("أُرسل رمز جديد إلى بريدك")
            } catch (x: ApiException) {
                lastSend = 0
                toast(if (x.net) NET_MSG else x.msg.ifBlank { "تعذّر الإرسال." })
            }
        }
    }
}
