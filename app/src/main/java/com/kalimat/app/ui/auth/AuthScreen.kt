package com.kalimat.app.ui.auth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kalimat.app.R
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KField
import com.kalimat.app.ui.common.KLink
import com.kalimat.app.ui.common.TermsDialog
import com.kalimat.app.ui.theme.LocalFonts
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AuthScreen(vm: AuthViewModel = viewModel()) {
    val k = LocalK.current
    val st by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.reset() }
    var showTerms by rememberSaveable { mutableStateOf(false) }

    Box(
        Modifier.fillMaxSize().drawBehind {
            // linear-gradient(160deg, var(--bg), var(--soft))
            val rad = Math.toRadians(160.0)
            val dx = sin(rad).toFloat(); val dy = -cos(rad).toFloat()
            val len = abs(size.width * dx) + abs(size.height * dy)
            val c = Offset(size.width / 2, size.height / 2)
            drawRect(Brush.linearGradient(listOf(k.bg, k.soft), c - Offset(dx, dy) * (len / 2), c + Offset(dx, dy) * (len / 2)))
            // radial-gradient(900px 500px at 85% -10%, rgba(60,141,230,.28), transparent)
            drawRect(
                Brush.radialGradient(
                    listOf(Color(60 / 255f, 141 / 255f, 230 / 255f, .28f), Color.Transparent),
                    center = Offset(size.width * .85f, -size.height * .10f), radius = 500.dp.toPx(),
                ),
            )
        },
    ) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val shape = RoundedCornerShape(20.dp)
            Column(
                Modifier.widthIn(max = 440.dp).fillMaxWidth()
                    .shadow(8.dp, shape, ambientColor = Color(0x1416407C), spotColor = Color(0x2016407C))
                    .background(k.card, shape).border(1.dp, k.line, shape)
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Hero()
                when (st.screen) {
                    AuthScr.LOGIN -> LoginForm(vm, st)
                    AuthScr.REGISTER -> RegisterForm(vm, st) { showTerms = true }
                    AuthScr.VERIFY -> VerifyForm(vm, st)
                    AuthScr.FORGOT -> ForgotForm(vm, st)
                    AuthScr.RESET -> ResetForm(vm, st)
                }
            }
        }
    }
    if (showTerms) TermsDialog { showTerms = false }
}

@Composable
private fun Hero() {
    val k = LocalK.current
    Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Image(
            painterResource(if (k.isDark) R.drawable.ic_wordmark_white else R.drawable.ic_wordmark), "كلمات",
            Modifier.height(76.dp), contentScale = ContentScale.Fit,
        )
        Text(
            "KALIMAT",
            style = baseText().copy(
                fontFamily = LocalFonts.current.manrope, fontWeight = FontWeight.ExtraBold,
                letterSpacing = (12.8f * .4f).sp, color = k.blue, fontSize = 12.8.sp, lineHeight = 20.sp,
            ),
        )
        Text(
            "مساحة للجميع للمشاركة والحوار والاستماع والمشاهدة",
            Modifier.padding(top = 4.dp),
            style = baseText().copy(color = k.muted, fontSize = 12.8.sp, lineHeight = 20.sp, textAlign = TextAlign.Center),
        )
    }
}

@Composable private fun H2(t: String) =
    Text(t, style = baseText().copy(color = LocalK.current.blueD, fontSize = 18.4.sp, fontWeight = FontWeight.Bold, lineHeight = 29.sp))

@Composable
private fun DimText(before: String, email: String, after: String) {
    val k = LocalK.current
    val ann = androidx.compose.ui.text.buildAnnotatedString {
        append(before)
        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold))
        append("\u2066$email\u2069") // dir="ltr" للبريد داخل النص العربي
        pop()
        append(after)
    }
    Text(ann, style = baseText().copy(color = k.muted, fontSize = 13.44.sp, lineHeight = 24.2.sp))
}

@Composable
private fun Links(left: Pair<String, () -> Unit>, right: Pair<String, () -> Unit>? = null) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        KLink(left.first, left.second)
        if (right != null) KLink(right.first, right.second)
    }
}

@Composable
private fun LoginForm(vm: AuthViewModel, st: AuthState) {
    var email by rememberSaveable(st.email) { mutableStateOf(st.email) }
    var pw by rememberSaveable { mutableStateOf("") }
    var remember by rememberSaveable { mutableStateOf(true) }
    val submit = { vm.login(email, pw, remember) }
    H2("تسجيل الدخول")
    KField("البريد الإلكتروني", email, { email = it }, error = st.errors["email"], keyboardType = KeyboardType.Email)
    KField("كلمة المرور", pw, { pw = it }, error = st.errors["password"], password = true, imeAction = ImeAction.Done, onImeAction = { submit() })
    CheckRow("تذكّرني على هذا الجهاز", remember) { remember = it }
    KButton("دخول", submit, Modifier.fillMaxWidth(), enabled = !st.busy)
    Links("نسيت كلمة المرور؟" to { vm.go(AuthScr.FORGOT, email) }, "إنشاء حساب جديد" to { vm.go(AuthScr.REGISTER, email) })
}

@Composable
private fun RegisterForm(vm: AuthViewModel, st: AuthState, openTerms: () -> Unit) {
    val k = LocalK.current
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable(st.email) { mutableStateOf(st.email) }
    var pw by rememberSaveable { mutableStateOf("") }
    var pw2 by rememberSaveable { mutableStateOf("") }
    var terms by rememberSaveable { mutableStateOf(false) }
    H2("إنشاء حساب جديد")
    KField("الاسم الكامل", name, { name = it }, error = st.errors["name"], ltr = false, maxLength = 40)
    KField("البريد الإلكتروني", email, { email = it }, error = st.errors["email"], keyboardType = KeyboardType.Email)
    KField("كلمة المرور", pw, { pw = it }, error = st.errors["password"], password = true, meter = true)
    KField("تأكيد كلمة المرور", pw2, { pw2 = it }, error = st.errors["password2"], password = true, imeAction = ImeAction.Done, onImeAction = { vm.register(name, email, pw, pw2, terms) })
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(terms, { terms = it }, colors = checkColors())
            Text("أوافق على ", style = baseText().copy(fontSize = 16.sp))
            KLink("الشروط والخصوصية", openTerms)
        }
        st.errors["terms"]?.let { Text(it, style = baseText().copy(color = k.danger, fontSize = 12.16.sp, lineHeight = 19.sp)) }
    }
    KButton("إنشاء الحساب", { vm.register(name, email, pw, pw2, terms) }, Modifier.fillMaxWidth(), enabled = !st.busy)
    Links("لديّ حساب بالفعل" to { vm.go(AuthScr.LOGIN, email) })
}

@Composable
private fun VerifyForm(vm: AuthViewModel, st: AuthState) {
    var code by rememberSaveable { mutableStateOf("") }
    H2("تأكيد البريد الإلكتروني")
    DimText("أرسلنا رمزاً من ٦ أرقام إلى ", st.email, ". صلاحيته ٣٠ دقيقة.")
    KField("رمز التأكيد", code, { code = it }, error = st.errors["code"], keyboardType = KeyboardType.Number, imeAction = ImeAction.Done, onImeAction = { vm.verify(code) }, maxLength = 6, codeStyle = true)
    KButton("تأكيد", { vm.verify(code) }, Modifier.fillMaxWidth(), enabled = !st.busy)
    Links("إعادة إرسال الرمز" to { vm.resend("verify") }, "رجوع" to { vm.go(AuthScr.LOGIN, null) })
}

@Composable
private fun ForgotForm(vm: AuthViewModel, st: AuthState) {
    var email by rememberSaveable(st.email) { mutableStateOf(st.email) }
    H2("نسيت كلمة المرور؟")
    androidx.compose.material3.Text("اكتب بريدك الإلكتروني وسنرسل إليك رمزاً لإعادة تعيين كلمة المرور.",
        style = baseText().copy(color = LocalK.current.muted, fontSize = 13.44.sp, lineHeight = 24.2.sp))
    KField("البريد الإلكتروني", email, { email = it }, error = st.errors["email"], keyboardType = KeyboardType.Email, imeAction = ImeAction.Done, onImeAction = { vm.forgot(email) })
    KButton("إرسال الرمز", { vm.forgot(email) }, Modifier.fillMaxWidth(), enabled = !st.busy)
    Links("رجوع لتسجيل الدخول" to { vm.go(AuthScr.LOGIN, email) })
}

@Composable
private fun ResetForm(vm: AuthViewModel, st: AuthState) {
    var code by rememberSaveable { mutableStateOf("") }
    var pw by rememberSaveable { mutableStateOf("") }
    var pw2 by rememberSaveable { mutableStateOf("") }
    H2("إعادة تعيين كلمة المرور")
    DimText("أدخل الرمز المرسل إلى ", st.email, " ثم اختر كلمة مرور جديدة.")
    KField("الرمز", code, { code = it }, error = st.errors["code"], keyboardType = KeyboardType.Number, maxLength = 6, codeStyle = true)
    KField("كلمة المرور الجديدة", pw, { pw = it }, error = st.errors["password"], password = true, meter = true)
    KField("تأكيد كلمة المرور", pw2, { pw2 = it }, error = st.errors["password2"], password = true, imeAction = ImeAction.Done, onImeAction = { vm.reset(code, pw, pw2) })
    KButton("حفظ كلمة المرور", { vm.reset(code, pw, pw2) }, Modifier.fillMaxWidth(), enabled = !st.busy)
    Links("إعادة إرسال الرمز" to { vm.resend("reset") }, "رجوع" to { vm.go(AuthScr.LOGIN, null) })
}

@Composable
private fun checkColors() = CheckboxDefaults.colors(
    checkedColor = LocalK.current.btn, uncheckedColor = LocalK.current.muted, checkmarkColor = Color.White,
)

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(interactionSource = remember2(), indication = null) { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, onChange, colors = checkColors())
        Text(label, style = baseText().copy(fontSize = 16.sp))
    }
}

@Composable private fun remember2() = androidx.compose.runtime.remember { MutableInteractionSource() }
