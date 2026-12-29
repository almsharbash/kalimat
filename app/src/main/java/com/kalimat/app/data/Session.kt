package com.kalimat.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

/** الحساب المسجّل على الخادم (حقول u.* القادمة من /api/login و /api/me). */
data class Account(
    val id: String,
    val email: String,
    val name: String,
    val handle: String,
    val role: String,
    val notifOff: List<String>,
    val token: String,
    val raw: JsonObject,
) {
    val isAdmin get() = role == "admin"
    val isMod get() = isAdmin || role == "mod"
}

private fun JsonElement?.str() = (this as? JsonPrimitive)?.contentOrNull.orEmpty()

fun accountFrom(user: JsonObject, token: String) = Account(
    id = user["id"].str(),
    email = user["email"].str(),
    name = user["name"].str(),
    handle = user["handle"].str(),
    role = user["role"].str(),
    notifOff = (user["notifOff"] as? JsonArray)?.map { it.str() } ?: emptyList(),
    token = token,
    raw = user,
)

/**
 * يعادل SESSION_KEY في النسخة الأصلية:
 *  - remember=true  → يبقى بعد إغلاق التطبيق (localStorage)
 *  - remember=false → في الذاكرة فقط حتى يُغلق التطبيق (sessionStorage)
 */
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("kalimat-session", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val _account = MutableStateFlow(loadPersisted())
    val account: StateFlow<Account?> = _account

    private fun loadPersisted(): Account? {
        val t = prefs.getString("token", null) ?: return null
        val u = prefs.getString("user", null) ?: return null
        val o = runCatching { json.parseToJsonElement(u) as JsonObject }.getOrNull() ?: return null
        return accountFrom(o, t)
    }

    fun start(user: JsonObject, token: String, remember: Boolean) {
        prefs.edit().clear().apply()
        if (remember) prefs.edit().putString("token", token).putString("user", user.toString()).apply()
        _account.value = accountFrom(user, token)
    }

    /** تحديث بيانات المستخدم بعد /api/me دون تغيير التوكن. */
    fun updateUser(user: JsonObject) {
        val cur = _account.value ?: return
        val merged = buildJsonObject {
            cur.raw.forEach { (k, v) -> put(k, v) }
            user.forEach { (k, v) -> put(k, v) }
        }
        val persisted = prefs.getString("token", null) != null
        if (persisted) prefs.edit().putString("user", merged.toString()).apply()
        _account.value = accountFrom(merged, cur.token)
    }

    fun clear() {
        prefs.edit().clear().apply()
        _account.value = null
    }
}
