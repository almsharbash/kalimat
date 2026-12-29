package com.kalimat.app.ui.mod

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.ApiException
import com.kalimat.app.data.ModReport
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KChip
import com.kalimat.app.ui.common.KField
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.KModal
import com.kalimat.app.ui.common.KTabs
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.ago
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.common.sessionExpired
import com.kalimat.app.ui.common.unit
import com.kalimat.app.ui.post.ConfirmDialog
import com.kalimat.app.ui.post.KTextArea
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import com.kalimat.app.util.Validators
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ADMIN_EMAIL = "kalimat2026go@gmail.com"

/** modNoteModal(pid) */
@Composable
fun ModNoteDialog(pid: String, onClose: () -> Unit) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    var t by remember { mutableStateOf("") }
    KModal("ملاحظة الإشراف", onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("تظهر الملاحظة للجميع تحت المنشور بوصفها من فريق الإشراف، ولا يُغيَّر نص صاحب المنشور. اتركها فارغة لحذفها.", style = baseText().copy(color = k.muted, fontSize = 13.6.sp, lineHeight = 22.sp))
            KTextArea(t, { t = it }, 280, placeholder = "مثال: تم التحقق من المعلومة، المصدر...")
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            KButton("إلغاء", onClose, kind = KBtn.Out)
            KButton("حفظ", { scope.launch { try { repo.modAct(pid, "note", t.trim()); onClose(); ToastBus.show("حُفظت الملاحظة") } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModScreen(nav: NavState) {
    val k = LocalK.current
    val ctx = LocalContext.current
    val app = KalimatApp.instance
    val repo = app.repo
    val scope = rememberCoroutineScope()
    val account by app.session.account.collectAsStateWithLifecycle()
    val reports by repo.modReports.collectAsStateWithLifecycle()
    val log by repo.modLog.collectAsStateWithLifecycle()
    val srv by repo.modStats.collectAsStateWithLifecycle()
    val team by repo.modTeam.collectAsStateWithLifecycle()
    val ov by repo.modOv.collectAsStateWithLifecycle()
    val anns by repo.announce.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf("open") }
    var noteFor by remember { mutableStateOf<String?>(null) }
    var removeFor by remember { mutableStateOf<String?>(null) }
    val acc = account
    if (acc == null || !acc.isMod) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(10.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            item { HeadCard("الإشراف", "") }
            item { EmptyBox("غير متاح", "هذا القسم مخصّص لفريق الإشراف فقط.") }
        }
        return
    }
    LaunchedEffect(Unit) {
        try { repo.syncMod(true); if (acc.isAdmin) { repo.modOverview(); repo.syncAnnounce() } }
        catch (x: ApiException) { if (x.status == 401) sessionExpired() } catch (_: Exception) {}
    }
    fun run(b: suspend () -> Unit) { scope.launch { try { b() } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }

    val open = reports.filter { it.status == "open" }
    val done = reports.filter { it.status != "open" }
    val curTab = if (tab == "done" || (tab == "team" && acc.isAdmin)) tab else "open"
    val removedSet by repo.modRemoved.collectAsStateWithLifecycle()
    val STATUS = mapOf("dismissed" to "رُفض البلاغ", "removed" to "أُزيل المنشور", "restored" to "أُعيد المنشور")

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { HeadCard("لوحة الإشراف", "تلقّي البلاغات ومتابعة سير العمل") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(open.size to "بلاغات مفتوحة", done.size to "معالَجة", (srv["removed"] ?: 0) to "منشورات مُزالة", (srv["users"] ?: 0) to "حسابات مؤكَّدة").forEach { (n, l) ->
                    val shape = RoundedCornerShape(14.dp)
                    Column(Modifier.weight(1f).clip(shape).background(k.card).border(1.dp, k.line, shape).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(fmt(n), style = baseText().copy(color = k.blueD, fontSize = 19.2.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp))
                        Text(l, style = baseText().copy(color = k.muted, fontSize = 11.2.sp, lineHeight = 16.sp, textAlign = TextAlign.Center))
                    }
                }
            }
        }
        item { KTabs(listOf("open" to "بلاغات جديدة (${fmt(open.size)})", "done" to "المُعالَجة") + if (acc.isAdmin) listOf("team" to "الفريق والسجل") else emptyList(), curTab) { tab = it } }

        if (curTab == "team") {
            item { TeamCard(team) }
            item { OverviewCard(ov) }
            item { AnnouncementCard(anns) }
            item { BackupCard() }
            item {
                Column(Modifier.kcard().padding(vertical = 8.dp)) {
                    Text("سجل نشاط الإشراف", Modifier.padding(horizontal = 18.dp, vertical = 8.dp), style = baseText().copy(color = k.blueD, fontSize = 15.2.sp, fontWeight = FontWeight.Bold))
                    if (log.isEmpty()) Text("لا نشاط بعد.", Modifier.padding(horizontal = 18.dp, vertical = 12.dp), style = baseText().copy(color = k.muted, fontSize = 12.16.sp))
                    log.take(30).forEach { l ->
                        Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
                        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(l.text, Modifier.weight(1f), style = baseText())
                            Text(ago(l.at), style = baseText().copy(color = k.muted, fontSize = 12.16.sp))
                        }
                    }
                }
            }
        } else {
            val list: List<ModReport> = if (curTab == "open") open.sortedWith(compareByDescending<ModReport> { it.count }.thenByDescending { it.at }) else done.reversed().take(50)
            if (list.isEmpty()) item { EmptyBox(if (curTab == "open") "لا بلاغات جديدة" else "لا بلاغات معالَجة", if (curTab == "open") "كل شيء هادئ الآن." else "ستظهر هنا البلاغات بعد معالجتها.") }
            list.forEach { r ->
                item(key = "r${r.postId}${r.status}") {
                    Column(Modifier.kcard().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(buildHeader(r.authorName, r.authorHandle, k.muted), Modifier.weight(1f))
                            KChipStatic(unit(r.count, listOf("بلاغ", "بلاغان", "بلاغات", "بلاغًا")))
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { r.reasons.forEach { (kk, n) -> KChipStatic("$kk ×${fmt(n)}") } }
                        if (r.excerpt.isNotEmpty()) Text(r.excerpt, style = baseText().copy(fontSize = 14.4.sp, lineHeight = 26.sp)) else Text("منشور بلا نص", style = baseText().copy(color = k.muted))
                        if (r.status == "open") FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (repo.post(r.postId) != null) KButton("عرض المنشور", { nav.go(Route.Post(r.postId)) }, kind = KBtn.Ghost, small = true)
                            KButton("ملاحظة", { noteFor = r.postId }, kind = KBtn.Ghost, small = true, icon = KIcons.shield)
                            KButton("إزالة", { removeFor = r.postId }, kind = KBtn.Danger, small = true, icon = KIcons.trash)
                            KButton("رفض البلاغ", { run { repo.modAct(r.postId, "dismiss"); ToastBus.show("رُفض البلاغ") } }, kind = KBtn.Out, small = true)
                        } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(STATUS[r.status].orEmpty(), style = baseText().copy(color = k.muted, fontSize = 12.8.sp))
                            if (r.postId in removedSet) KButton("إعادة المنشور", { run { repo.modAct(r.postId, "restore"); ToastBus.show("أُعيد المنشور") } }, kind = KBtn.Out, small = true)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.kcard().padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("الخصوصية أولاً", style = baseText().copy(color = k.blueD, fontWeight = FontWeight.Bold))
                Text("لا يرى المشرف إلا المنشورات المُبلَّغ عنها وسبب البلاغ. لا وصول إلى الرسائل الخاصة ولا إلى البريد أو كلمات المرور، وهوية المُبلِّغ لا تُعرض. كل إجراء يُسجَّل.", style = baseText().copy(color = k.muted, fontSize = 13.6.sp, lineHeight = 24.sp))
            }
        }
    }
    noteFor?.let { ModNoteDialog(it) { noteFor = null } }
    removeFor?.let { pid -> ConfirmDialog("إزالة هذا المنشور؟ سيختفي عن الجميع، ويمكنك إعادته من لوحة الإشراف.", "إزالة", { removeFor = null; run { repo.modAct(pid, "remove"); ToastBus.show("أُزيل المنشور") } }, { removeFor = null }) }
}

private fun buildHeader(name: String, handle: String, muted: Color) = androidx.compose.ui.text.buildAnnotatedString {
    pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold)); append(name); pop()
    if (handle.isNotEmpty()) { pushStyle(androidx.compose.ui.text.SpanStyle(color = muted, fontSize = 12.sp)); append(" @$handle"); pop() }
}

@Composable
private fun KChipStatic(t: String) {
    val k = LocalK.current
    Box(Modifier.clip(RoundedCornerShape(50)).background(k.btn).padding(horizontal = 13.dp, vertical = 5.dp)) {
        Text(t, style = baseText().copy(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun SRow2(desc: String? = null, trailing: @Composable () -> Unit = {}, title: @Composable () -> Unit) {
    val k = LocalK.current
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { title(); if (desc != null) Text(desc, style = baseText().copy(color = k.muted, fontSize = 12.16.sp, lineHeight = 19.sp)) }
            trailing()
        }
    }
}

@Composable
private fun SecCard(title: String, content: @Composable () -> Unit) {
    val k = LocalK.current
    Column(Modifier.kcard().padding(vertical = 8.dp)) {
        Text(title, Modifier.padding(horizontal = 18.dp, vertical = 8.dp), style = baseText().copy(color = k.blueD, fontSize = 15.2.sp, fontWeight = FontWeight.Bold))
        content()
    }
}

@Composable
private fun TeamCard(team: List<String>) {
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    val ltr = baseText().copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Right)
    SecCard("المشرفون") {
        SRow2(desc = "المدير", title = { Text(ADMIN_EMAIL, style = ltr) })
        team.forEach { m -> SRow2(trailing = { KButton("إزالة", { scope.launch { try { repo.teamOp(m, "remove") } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }, kind = KBtn.Danger, small = true) }, title = { Text(m, style = ltr) }) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.weight(1f)) { KField("", email, { email = it }, error = err, keyboardType = androidx.compose.ui.text.input.KeyboardType.Email) }
            KButton("إضافة", {
                err = null
                val em = Validators.normEmail(email)
                if (!Validators.emailOk(em)) { err = "اكتب بريداً صحيحاً."; return@KButton }
                scope.launch {
                    try { repo.teamOp(em, "add"); email = ""; ToastBus.show("أُضيف المشرف") }
                    catch (x: ApiException) { if (x.status < 429 && !x.net && x.msg.isNotBlank()) err = x.msg else cfail(x) }
                    catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) }
                }
            }, small = true)
        }
    }
}

@Composable
private fun OverviewCard(ov: Map<String, Int>?) {
    val k = LocalK.current
    SecCard("إحصاءات الأسبوع") {
        if (ov == null) Text("جارٍ التحميل…", Modifier.padding(horizontal = 18.dp, vertical = 8.dp), style = baseText().copy(color = k.muted, fontSize = 12.16.sp))
        else Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("الأعضاء" to "users", "جدد هذا الأسبوع" to "newUsers", "نشطون" to "active", "منشورات" to "posts", "ريلز" to "reels", "تعليقات" to "comments", "رسائل" to "messages", "بلاغات" to "reports", "حجم الوسائط (ك.ب)" to "mediaKb")
                .chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { (l, key) ->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(k.card2).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(fmt(ov[key] ?: 0), style = baseText().copy(fontWeight = FontWeight.Bold, fontSize = 17.6.sp, lineHeight = 24.sp))
                                Text(l, style = baseText().copy(color = k.muted, fontSize = 11.2.sp, lineHeight = 16.sp, textAlign = TextAlign.Center))
                            }
                        }
                    }
                }
        }
    }
}

@Composable
private fun AnnouncementCard(anns: List<com.kalimat.app.data.Ann>) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }; var text by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }; var days by remember { mutableStateOf(7) }
    var eTitle by remember { mutableStateOf<String?>(null) }; var eText by remember { mutableStateOf<String?>(null) }
    SecCard("إعلان للجميع") {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            KField("", title, { title = it }, error = eTitle, ltr = false, maxLength = 60)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                KTextArea(text, { text = it }, 300, placeholder = "نص الإعلان (حتى 300 حرف)")
                if (eText != null) Text(eText!!, style = baseText().copy(color = k.danger, fontSize = 12.16.sp))
            }
            Text("العنوان (حتى 60 حرفًا) أعلاه", style = baseText().copy(color = k.muted, fontSize = 11.5.sp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("" to "بلا رابط", "#/reels" to "ريلز", "#/friends" to "الأصدقاء", "#/settings" to "الإعدادات").forEach { (v, l) -> KChip(l, link == v) { link = v } }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1 to "يوم", 3 to "3 أيام", 7 to "أسبوع", 30 to "30 يومًا").forEach { (v, l) -> KChip(l, days == v) { days = v } }
            }
            KButton("نشر", {
                eTitle = null; eText = null
                val t = title.trim(); val x = text.trim()
                if (t.isEmpty()) { eTitle = "اكتب عنوان الإعلان."; return@KButton }
                if (x.isEmpty()) { eText = "اكتب نص الإعلان."; return@KButton }
                scope.launch {
                    try { repo.annPost(t, x, link, days); title = ""; text = ""; ToastBus.show("نُشر الإعلان") }
                    catch (e: ApiException) { if (e.status < 429 && !e.net && e.msg.isNotBlank()) eText = e.msg else cfail(e) }
                    catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; cfail(e) }
                }
            }, small = true)
        }
        anns.forEach { a ->
            SRow2(desc = "ينتهي " + SimpleDateFormat("d MMM", Locale("ar")).format(Date(a.until)), trailing = {
                KButton("إيقاف", { scope.launch { try { repo.annStop(a.id); ToastBus.show("أُوقف الإعلان") } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; cfail(e) } } }, kind = KBtn.Danger, small = true)
            }, title = { Text(a.title, style = baseText().copy(fontWeight = FontWeight.Bold)) })
        }
    }
}

@Composable
private fun BackupCard() {
    val k = LocalK.current
    val ctx = LocalContext.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    var vid by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    SecCard("نسخة احتياطية") {
        SRow2(title = { Text("تنزيل نسخة كاملة من بيانات المنصة إلى هاتفك كملف واحد. تحتوي بيانات خاصة، فاحفظها في مكان آمن.", style = baseText().copy(color = k.muted, fontSize = 12.16.sp, lineHeight = 19.sp)) })
        SRow2(trailing = {
            KButton("تنزيل النسخة", {
                if (busy) return@KButton
                busy = true; status = ""
                scope.launch {
                    try {
                        val f = repo.backup(vid) { status = it }
                        status = "تم تجهيز النسخة (" + fmt(Math.round(f.length() / 1024f)) + " ك.ب). احتفظ بها في مكان آمن ولا تشاركها."
                        val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "حفظ النسخة"))
                    } catch (x: Exception) {
                        if (x is kotlinx.coroutines.CancellationException) throw x
                        status = "تعذّر إكمال النسخ، حاول مرة أخرى."
                        if (x is ApiException && x.status == 401) sessionExpired()
                    } finally { busy = false }
                }
            }, small = true, enabled = !busy)
        }, title = {
            Row(Modifier.clickable { vid = !vid }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(vid, { vid = it }, colors = CheckboxDefaults.colors(checkedColor = k.btn, uncheckedColor = k.muted, checkmarkColor = Color.White))
                Text("تضمين مقاطع الريلز (أكبر حجمًا)", style = baseText().copy(fontSize = 14.sp))
            }
        })
        if (status.isNotEmpty()) SRow2(title = { Text(status, style = baseText().copy(color = k.muted, fontSize = 12.16.sp)) })
    }
}
