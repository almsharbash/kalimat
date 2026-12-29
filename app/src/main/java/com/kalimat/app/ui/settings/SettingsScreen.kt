package com.kalimat.app.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.R
import com.kalimat.app.data.ApiException
import com.kalimat.app.data.User
import com.kalimat.app.data.VIS
import com.kalimat.app.ui.common.Chips
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KChip
import com.kalimat.app.ui.common.KField
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.KModal
import com.kalimat.app.ui.common.TermsDialog
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.post.ConfirmDialog
import com.kalimat.app.ui.profile.EditProfileDialog
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalFonts
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import com.kalimat.app.util.Validators
import kotlinx.coroutines.launch
import java.io.File

@Composable
private fun SetCard(title: String, content: @Composable () -> Unit) {
    val k = LocalK.current
    Column(Modifier.kcard().padding(vertical = 8.dp)) {
        Text(title, Modifier.padding(horizontal = 18.dp, vertical = 8.dp), style = baseText().copy(color = k.blueD, fontSize = 15.2.sp, fontWeight = FontWeight.Bold))
        content()
    }
}

/** .srow2 */
@Composable
private fun SRow(first: Boolean = false, desc: String? = null, title: @Composable () -> Unit, trailing: @Composable () -> Unit = {}) {
    val k = LocalK.current
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                title()
                if (desc != null) Text(desc, style = baseText().copy(color = k.muted, fontSize = 12.16.sp, lineHeight = 19.sp))
            }
            trailing()
        }
    }
}

@Composable private fun T(t: String) = Text(t, style = baseText())

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Seg(cur: String, opts: List<Pair<String, String>>, onPick: (String) -> Unit) {
    Chips { opts.forEach { (v, l) -> KChip(l, cur == v) { onPick(v) } } }
}

@Composable
private fun Tg(on: Boolean, onChange: (Boolean) -> Unit) {
    val k = LocalK.current
    Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = k.btn, checkedThumbColor = androidx.compose.ui.graphics.Color.White, uncheckedTrackColor = k.line, uncheckedThumbColor = k.muted, uncheckedBorderColor = k.line))
}

/** viewSettings() */
@Composable
fun SettingsScreen(nav: NavState, onLogout: () -> Unit) {
    val k = LocalK.current
    val ctx = LocalContext.current
    val app = KalimatApp.instance
    val repo = app.repo
    val prefs = app.prefs
    val scope = rememberCoroutineScope()
    val account by app.session.account.collectAsStateWithLifecycle()
    val users by repo.users.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    val muted by repo.muted.collectAsStateWithLifecycle()
    val theme by prefs.theme.collectAsStateWithLifecycle()
    val fs by prefs.fs.collectAsStateWithLifecycle()
    val defVis by prefs.defVisFlow.collectAsStateWithLifecycle()
    val defComments by prefs.defCommentsFlow.collectAsStateWithLifecycle()
    val hideLists by prefs.hideLists.collectAsStateWithLifecycle()
    val notify by prefs.notify.collectAsStateWithLifecycle()
    val acc = account ?: return
    val me = users[acc.id] ?: User(acc.id, acc.name, acc.handle)
    var dEdit by remember { mutableStateOf(false) }
    var dPw by remember { mutableStateOf(false) }
    var dEmail by remember { mutableStateOf(false) }
    var dDel by remember { mutableStateOf(false) }
    var dLogout by remember { mutableStateOf(false) }
    var dTerms by remember { mutableStateOf(false) }
    var links by rememberSaveable { mutableStateOf(false) }
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0.0" }

    fun run(b: suspend () -> Unit) { scope.launch { try { b() } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { HeadCard("الإعدادات", "خصّص تجربتك في كلمات") }
        item {
            Row(Modifier.kcard().clickable { nav.go(Route.Help) }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(k.blue, androidx.compose.ui.graphics.Color(0xFF3B82D6)))), contentAlignment = Alignment.Center) { KIcon(KIcons.help, tint = androidx.compose.ui.graphics.Color.White, size = 22.dp) }
                Column {
                    Text("المساعدة والأسئلة الشائعة", style = baseText().copy(fontWeight = FontWeight.Bold))
                    Text("إجابات سريعة عن استخدام كلمات", style = baseText().copy(color = k.muted, fontSize = 12.sp, lineHeight = 18.sp))
                }
            }
        }
        item {
            SetCard("الحساب والأمان") {
                SRow(desc = "@${me.handle}", title = { T(me.name) }) { KButton("تعديل", { dEdit = true }, small = true, icon = KIcons.edit) }
                SRow(desc = "البريد الإلكتروني — مؤكَّد ✓", title = { Text(acc.email, style = baseText().copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Right)) }) { KButton("تغيير", { dEmail = true }, kind = KBtn.Ghost, small = true, icon = KIcons.mail) }
                SRow(desc = "يُنصح بتغييرها بشكل دوري.", title = { T("كلمة المرور") }) { KButton("تغيير", { dPw = true }, kind = KBtn.Ghost, small = true, icon = KIcons.key) }
                SRow(desc = "اخرج من حسابك، ويمكنك الدخول مجدداً متى شئت.", title = { T("تسجيل الخروج") }) { KButton("خروج", { dLogout = true }, kind = KBtn.Out, small = true, icon = KIcons.logout) }
                SRow(desc = "يحذف حسابك وبياناتك نهائياً ولا يمكن التراجع.", title = { T("حذف الحساب") }) { KButton("حذف", { dDel = true }, kind = KBtn.Danger, small = true) }
            }
        }
        item {
            SetCard("المظهر") {
                SRow(title = { T("السمة") }) { Seg(theme, listOf("auto" to "تلقائي", "light" to "فاتح", "dark" to "داكن")) { prefs.setTheme(it) } }
                SRow(title = { T("حجم الخط") }) { Seg(fs, listOf("s" to "صغير", "m" to "متوسط", "l" to "كبير")) { prefs.setFs(it) } }
            }
        }
        item {
            SetCard("الخصوصية والنشر") {
                SRow(title = { T("الخصوصية الافتراضية للمنشورات") }) { Seg(defVis, VIS.map { it.key to it.value.first }) { prefs.defVis = it } }
                SRow(desc = "يمكنك تغييرها لكل منشور على حدة.", title = { T("السماح بالتعليقات افتراضياً") }) { Tg(defComments) { prefs.defComments = it } }
                SRow(desc = "لن يتمكن الآخرون من رؤية قوائمك.", title = { T("إخفاء قائمة متابعيك") }) { Tg(hideLists) { prefs.setHideLists(it) } }
                SRow(desc = "إظهار الإشعارات وشارتها في التطبيق.", title = { T("تفعيل الإشعارات") }) { Tg(notify) { prefs.setNotify(it) } }
            }
        }
        item {
            SetCard("أنواع الإشعارات") {
                listOf(
                    Triple("likes", "الإعجابات والتفاعلات", "تفاعل أو إعادة نشر لمنشوراتك."),
                    Triple("comments", "التعليقات والردود", "تعليق على منشورك أو ردّ على تعليقك."),
                    Triple("friends", "المتابعة والصداقة", "متابعون جدد وطلبات الصداقة."),
                    Triple("mentions", "الإشارات", "حين يذكرك أحد بـ @."),
                ).forEach { (g, l, d) -> SRow(desc = d, title = { T(l) }) { Tg(g !in acc.notifOff) { run { repo.toggleNotifGroup(g) } } } }
            }
        }
        item {
            SetCard("الحسابات المحظورة (${fmt(blocked.size)})") {
                val bl = blocked.mapNotNull { users[it] }
                if (bl.isEmpty()) SRow(title = { Text("لا توجد حسابات محظورة.", style = baseText().copy(color = k.muted, fontSize = 12.16.sp)) })
                bl.forEach { u -> SRow(desc = "@${u.handle}", title = { T(u.name) }) { KButton("إلغاء الحظر", { run { repo.unblock(u.id); ToastBus.show("أُلغي الحظر") } }, kind = KBtn.Out, small = true) } }
                Text("الحسابات المكتومة (${fmt(muted.size)})", Modifier.padding(horizontal = 18.dp, vertical = 10.dp), style = baseText().copy(color = k.blueD, fontSize = 15.2.sp, fontWeight = FontWeight.Bold))
                val mu = muted.mapNotNull { users[it] }
                if (mu.isEmpty()) SRow(title = { Text("لا توجد حسابات مكتومة.", style = baseText().copy(color = k.muted, fontSize = 12.16.sp)) })
                mu.forEach { u -> SRow(desc = "@${u.handle}", title = { T(u.name) }) { KButton("إلغاء الكتم", { repo.toggleMute(u.id); ToastBus.show("أُلغي الكتم") }, kind = KBtn.Out, small = true) } }
            }
        }
        item {
            SetCard("شارك كلمات") {
                SRow(desc = "تُرسل دعوة برابط واحد؛ يفتحه صديقك ويثبّت التطبيق بضغطة زر.", title = { T("ادعُ أصدقاءك إلى كلمات") }) {
                    KButton("مشاركة كلمات", {
                        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, "كلمات")
                            .putExtra(Intent.EXTRA_TEXT, "انضم إليّ في كلمات — مساحة عربية للمشاركة والحوار. افتح الرابط وثبّت التطبيق بضغطة واحدة:\nhttps://almsharbash.github.io/gogo1982/")
                        ctx.startActivity(Intent.createChooser(i, "كلمات"))
                    }, small = true, icon = KIcons.share)
                }
            }
        }
        item { Text("Kalimat v$version · app", Modifier.fillMaxWidth().padding(top = 6.dp), style = baseText().copy(color = k.muted, fontSize = 12.16.sp, textAlign = TextAlign.Center, textDirection = TextDirection.Ltr)) }
        item {
            SetCard("بياناتك") {
                SRow(desc = "ملف JSON بمنشوراتك المحمّلة على هذا الجهاز.", title = { T("تصدير نسخة من بياناتك") }) {
                    KButton("تصدير", {
                        runCatching {
                            val f = File(File(ctx.cacheDir, "exports").apply { mkdirs() }, "kalimat-backup-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date()) + ".json")
                            f.writeText(repo.exportJson())
                            val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
                            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "تصدير"))
                            ToastBus.show("تم تصدير النسخة")
                        }.onFailure { ToastBus.show("تعذّر التصدير.") }
                    }, kind = KBtn.Ghost, small = true, icon = KIcons.download)
                }
            }
        }
        item {
            SetCard("حول") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(painterResource(if (k.isDark) R.drawable.ic_wordmark_white else R.drawable.ic_wordmark), null, Modifier.height(54.dp))
                    Column {
                        Text("KALIMAT", style = baseText().copy(fontFamily = LocalFonts.current.manrope, fontWeight = FontWeight.ExtraBold, color = k.blue, fontSize = 15.2.sp, letterSpacing = 4.sp))
                        Text("الإصدار $version — حسابك ومنشوراتك ورسائلك محفوظة على خادم كلمات", style = baseText().copy(color = k.muted, fontSize = 12.16.sp, lineHeight = 19.sp))
                    }
                }
                SRow(title = { T("الشروط والخصوصية") }) { KButton("اقرأ", { dTerms = true }, kind = KBtn.Ghost, small = true) }
                SRow(desc = null, title = {
                    T("تطوير: ياسر الحسين")
                    Text("kalimat2026go@gmail.com", Modifier.clickable { runCatching { ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:kalimat2026go@gmail.com"))) } }, style = baseText().copy(color = k.blue, fontSize = 12.16.sp, textDirection = TextDirection.Ltr))
                })
                SRow(title = {
                    Row(Modifier.clickable { links = !links }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KIcon(KIcons.link, tint = k.blue, size = 18.dp); Text("روابط", style = baseText().copy(color = k.blue))
                    }
                    if (links) Column(Modifier.padding(top = 6.dp)) {
                        listOf("ريميل" to "https://hassan2026go.github.io/Rimail/", "words" to "https://almsharbash.github.io/words/", "LMLM" to "https://almsharbash.github.io/lmlm2005/", "ريم" to "https://hassan2026go.github.io/Rimbook/").forEach { (n, u) ->
                            Text(n, Modifier.padding(vertical = 5.dp).clickable { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u))) } }, style = baseText().copy(color = k.blue, fontSize = 14.sp))
                        }
                    }
                })
            }
        }
    }

    if (dEdit) EditProfileDialog { dEdit = false }
    if (dTerms) TermsDialog { dTerms = false }
    if (dLogout) ConfirmDialog("هل تريد تسجيل الخروج من حسابك؟", "خروج", { dLogout = false; onLogout(); ToastBus.show("تم تسجيل الخروج") }, { dLogout = false }, danger = false)
    if (dPw) ChangePasswordDialog { dPw = false }
    if (dEmail) ChangeEmailDialog { dEmail = false }
    if (dDel) DeleteAccountDialog(onLogout) { dDel = false }
}

@Composable
private fun Acts(onCancel: () -> Unit, okLabel: String, danger: Boolean = false, enabled: Boolean = true, onOk: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
        KButton("إلغاء", onCancel, kind = KBtn.Out)
        KButton(okLabel, onOk, kind = if (danger) KBtn.Danger else KBtn.Primary, enabled = enabled)
    }
}

@Composable
private fun ChangePasswordDialog(onClose: () -> Unit) {
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    var cur by remember { mutableStateOf("") }; var np by remember { mutableStateOf("") }; var np2 by remember { mutableStateOf("") }
    var eCur by remember { mutableStateOf<String?>(null) }; var eNp by remember { mutableStateOf<String?>(null) }; var eNp2 by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    KModal("تغيير كلمة المرور", onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KField("كلمة المرور الحالية", cur, { cur = it }, error = eCur, password = true)
            KField("كلمة المرور الجديدة", np, { np = it }, error = eNp, password = true, meter = true)
            KField("تأكيد كلمة المرور", np2, { np2 = it }, error = eNp2, password = true)
        }
        Acts(onClose, "حفظ", enabled = !busy) {
            eCur = null; eNp = null; eNp2 = null
            if (!Validators.pwOk(np)) { eNp = "٨ أحرف على الأقل وتشمل حرفاً ورقماً."; return@Acts }
            if (np == cur) { eNp = "اختر كلمة مرور مختلفة عن الحالية."; return@Acts }
            if (np != np2) { eNp2 = "كلمتا المرور غير متطابقتين."; return@Acts }
            busy = true
            scope.launch {
                try { withDerive { repo.changePassword(cur, np) }; onClose(); ToastBus.show("تم تغيير كلمة المرور") }
                catch (x: ApiException) { if (x.code == "bad_credentials") eCur = "كلمة المرور الحالية غير صحيحة." else if (x.net || x.status == 401 || x.status >= 429) cfail(x) else eCur = x.msg }
                catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) }
                finally { busy = false }
            }
        }
    }
}

private suspend fun withDerive(b: suspend () -> Unit) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { b() }

@Composable
private fun ChangeEmailDialog(onClose: () -> Unit) {
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(1) }
    var email by remember { mutableStateOf("") }; var cur by remember { mutableStateOf("") }; var code by remember { mutableStateOf("") }
    var eEmail by remember { mutableStateOf<String?>(null) }; var eCur by remember { mutableStateOf<String?>(null) }; var eCode by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val k = LocalK.current
    KModal(if (step == 1) "تغيير البريد الإلكتروني" else "تأكيد البريد الجديد", onClose) {
        if (step == 1) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                KField("البريد الجديد", email, { email = it }, error = eEmail, keyboardType = androidx.compose.ui.text.input.KeyboardType.Email)
                KField("كلمة المرور الحالية", cur, { cur = it }, error = eCur, password = true)
                Text("سنرسل رمز تأكيد إلى البريد الجديد.", style = baseText().copy(color = k.muted, fontSize = 13.44.sp))
            }
            Acts(onClose, "إرسال الرمز", enabled = !busy) {
                eEmail = null; eCur = null
                val ne = Validators.normEmail(email)
                if (!Validators.emailOk(ne)) { eEmail = "اكتب بريداً إلكترونياً صحيحاً."; return@Acts }
                busy = true
                scope.launch {
                    try { withDerive { repo.requestEmailChange(ne, cur) }; email = ne; step = 2 }
                    catch (x: ApiException) { when { x.code == "bad_credentials" -> eCur = "كلمة المرور غير صحيحة."; x.code == "exists" -> eEmail = "هذا البريد مستخدم بالفعل."; x.net || x.status == 401 || x.status >= 429 -> cfail(x); else -> eEmail = x.msg } }
                    catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) }
                    finally { busy = false }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("أدخل الرمز المرسل إلى $email.", style = baseText().copy(color = k.muted, fontSize = 13.44.sp))
                KField("رمز التأكيد", code, { code = it }, error = eCode, keyboardType = androidx.compose.ui.text.input.KeyboardType.Number, maxLength = 6, codeStyle = true)
            }
            Acts(onClose, "تأكيد", enabled = !busy) {
                eCode = null
                val c = Validators.latin(code).filter { it.isDigit() }
                busy = true
                scope.launch {
                    try { withDerive { repo.verifyEmailChange(email, c, cur) }; onClose(); ToastBus.show("تم تغيير البريد الإلكتروني") }
                    catch (x: ApiException) { when { x.code == "bad_credentials" -> eCode = "كلمة المرور غير صحيحة."; x.code == "forbidden" -> eCode = x.msg; x.net || x.status == 401 || x.status >= 429 -> cfail(x); else -> eCode = x.msg } }
                    catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) }
                    finally { busy = false }
                }
            }
        }
    }
}

@Composable
private fun DeleteAccountDialog(onLogout: () -> Unit, onClose: () -> Unit) {
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    var pw by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf(false) }
    val k = LocalK.current
    if (!confirm) {
        KModal("حذف الحساب", onClose) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("أدخل كلمة المرور لتأكيد حذف الحساب وكل بياناتك.", style = baseText().copy(color = k.muted, fontSize = 13.44.sp))
                KField("كلمة المرور", pw, { pw = it }, error = err, password = true)
            }
            Acts(onClose, "متابعة", danger = true) { if (pw.isEmpty()) err = "اكتب كلمة المرور." else confirm = true }
        }
    } else {
        ConfirmDialog("سيُحذف حسابك وكل منشوراتك ورسائلك وقصصك من الخادم نهائياً ولا يمكن التراجع. متابعة؟", "حذف نهائي", {
            scope.launch {
                try { withDerive { repo.deleteAccount(pw) }; onClose(); onLogout(); ToastBus.show("تم حذف الحساب") }
                catch (x: ApiException) { onClose(); if (x.code == "bad_credentials") ToastBus.show("كلمة المرور غير صحيحة.") else cfail(x) }
                catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; onClose(); cfail(x) }
            }
        }, { onClose() })
    }
}
