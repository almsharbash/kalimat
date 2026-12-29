package com.kalimat.app.ui.groups

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.ApiException
import com.kalimat.app.data.Group
import com.kalimat.app.data.User
import com.kalimat.app.data.WEB_BASE
import com.kalimat.app.ui.common.AvSize
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KAvatar
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KField
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.KModal
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.common.sessionExpired
import com.kalimat.app.ui.post.ConfirmDialog
import com.kalimat.app.ui.post.KTextArea
import com.kalimat.app.ui.post.PostCard
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import kotlinx.coroutines.launch

private fun membersText(n: Int) = fmt(n) + " " + if (n == 1) "عضو" else "أعضاء"

@Composable
private fun GIco(name: String, size: Int = 46) {
    val k = LocalK.current
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape((size * 0.3f).dp)).background(Brush.linearGradient(listOf(k.blue, Color(0xFF3B82D6)))),
        contentAlignment = Alignment.Center,
    ) { Text(name.trim().take(1).ifEmpty { "؟" }, style = baseText().copy(color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size * 0.44f).sp)) }
}

@Composable
private fun GCard(g: Group, nav: NavState, onJoin: () -> Unit) {
    val k = LocalK.current
    Row(Modifier.kcard().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.weight(1f).clickable { nav.go(Route.Group(g.id)) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GIco(g.name)
            Column {
                Text(g.name, style = baseText().copy(fontWeight = FontWeight.Bold), maxLines = 1)
                Text(membersText(g.members) + if (g.about.isNotEmpty()) " · " + g.about.take(50) else "", style = baseText().copy(color = k.muted, fontSize = 12.sp, lineHeight = 18.sp), maxLines = 2)
            }
        }
        if (!g.joined) KButton("انضمام", onJoin, small = true)
    }
}

/** viewGroups() */
@Composable
fun GroupsScreen(nav: NavState) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val groups by repo.groups.collectAsStateWithLifecycle()
    val mine by repo.groupsMine.collectAsStateWithLifecycle()
    val more by repo.groupsMore.collectAsStateWithLifecycle()
    val loaded by repo.groupsLoaded.collectAsStateWithLifecycle()
    var dNew by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { try { repo.syncGroups() } catch (x: ApiException) { if (x.status == 401) sessionExpired() } catch (_: Exception) {} }
    fun join(id: String) = scope.launch { try { repo.joinGroup(id); repo.syncGroups(); ToastBus.show("انضممت إلى المجموعة") } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { HeadCard("المجموعات", "مجتمعات صغيرة حول ما تحبه") { KButton("مجموعة جديدة", { dNew = true }, small = true, icon = KIcons.plus) } }
        if (!loaded) item { EmptyBox("جارٍ التحميل…", "") }
        else {
            item { Text("مجموعاتي", Modifier.padding(start = 4.dp, top = 4.dp), style = baseText().copy(color = k.blueD, fontSize = 16.sp, fontWeight = FontWeight.Bold)) }
            if (mine.isEmpty()) item { Text("لم تنضم إلى مجموعة بعد.", Modifier.padding(horizontal = 6.dp), style = baseText().copy(color = k.muted, fontSize = 13.sp)) }
            items(mine.mapNotNull { groups[it] }, key = { "m" + it.id }) { g -> GCard(g, nav) { join(g.id) } }
            item { Text("اكتشف مجموعات", Modifier.padding(start = 4.dp, top = 4.dp), style = baseText().copy(color = k.blueD, fontSize = 16.sp, fontWeight = FontWeight.Bold)) }
            if (more.isEmpty()) item { Text("لا توجد مجموعات أخرى الآن. أنشئ أول مجموعة!", Modifier.padding(horizontal = 6.dp), style = baseText().copy(color = k.muted, fontSize = 13.sp)) }
            items(more.mapNotNull { groups[it] }, key = { "x" + it.id }) { g -> GCard(g, nav) { join(g.id) } }
        }
    }
    if (dNew) NewGroupDialog({ dNew = false }) { id -> dNew = false; ToastBus.show("أُنشئت المجموعة"); nav.go(Route.Group(id)) }
}

@Composable
private fun NewGroupDialog(onClose: () -> Unit, onCreated: (String) -> Unit) {
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var about by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val k = LocalK.current
    KModal("مجموعة جديدة", onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KField("اسم المجموعة", name, { name = it }, error = err, ltr = false, maxLength = 40)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("وصف قصير (اختياري)", style = baseText().copy(color = k.muted, fontSize = 12.8.sp, lineHeight = 20.sp))
                KTextArea(about, { about = it }, 200)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            KButton("إلغاء", onClose, kind = KBtn.Out)
            KButton("إنشاء", {
                err = null
                val n = name.trim()
                if (n.length < 3) { err = "اسم المجموعة ٣ أحرف على الأقل."; return@KButton }
                if (busy) return@KButton
                busy = true
                scope.launch {
                    try { repo.createGroup(n, about.trim())?.let(onCreated) }
                    catch (x: ApiException) { if (x.msg.isNotBlank() && x.status < 500 && !x.net) err = x.msg else cfail(x) }
                    catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) }
                    finally { busy = false }
                }
            }, enabled = !busy)
        }
    }
}

/** viewGroup() */
@Composable
fun GroupScreen(id: String, nav: NavState) {
    val k = LocalK.current
    val ctx = LocalContext.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val groups by repo.groups.collectAsStateWithLifecycle()
    val posts by repo.posts.collectAsStateWithLifecycle()
    val users by repo.users.collectAsStateWithLifecycle()
    val hidden by repo.hidden.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    val missing by repo.groupMissing.collectAsStateWithLifecycle()
    var shown by rememberSaveable(id) { mutableStateOf(10) }
    var text by rememberSaveable(id) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var dLeave by remember { mutableStateOf(false) }
    var dDel by remember { mutableStateOf(false) }
    LaunchedEffect(id) { try { repo.loadGroup(id) } catch (x: ApiException) { if (x.status == 401) sessionExpired() } catch (_: Exception) {} }

    val g = groups[id]
    fun run(b: suspend () -> Unit) { scope.launch { try { b() } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        if (g == null) {
            item { HeadCard("مجموعة", "") }
            item { if (missing == id) EmptyBox("المجموعة غير متاحة", "ربما حُذفت أو أن الرابط غير صحيح.") else EmptyBox("جارٍ التحميل…", "") }
            item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { KButton("كل المجموعات", { nav.root(Route.Groups) }, kind = KBtn.Ghost) } }
        } else {
            val owner = g.owner?.let { users[it] }
            item {
                Column(Modifier.kcard().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GIco(g.name, 64)
                        Column {
                            Text(g.name, style = baseText().copy(color = k.blueD, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp))
                            Text(membersText(g.members) + (owner?.let { " · المالك: " + it.name } ?: ""), style = baseText().copy(color = k.muted, fontSize = 12.sp, lineHeight = 18.sp))
                        }
                    }
                    if (g.about.isNotEmpty()) Text(g.about, Modifier.padding(top = 10.dp), style = baseText())
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (g.joined) {
                            if (g.role == "owner") KButton("حذف المجموعة", { dDel = true }, kind = KBtn.Danger, small = true)
                            else KButton("مغادرة", { dLeave = true }, kind = KBtn.Out, small = true)
                        } else KButton("انضمام", { run { repo.joinGroup(id); repo.loadGroup(id); ToastBus.show("انضممت إلى المجموعة") } }, small = true)
                        KButton("مشاركة", {
                            val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, "مجموعة في كلمات").putExtra(Intent.EXTRA_TEXT, WEB_BASE + "#/group/" + id)
                            ctx.startActivity(Intent.createChooser(i, "مجموعة في كلمات"))
                        }, kind = KBtn.Ghost, small = true, icon = KIcons.share)
                    }
                }
            }
            item {
                if (g.joined) {
                    val me = users[repo.meId] ?: User(repo.meId, "", "")
                    Column(Modifier.kcard().padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KAvatar(me, AvSize.Md)
                            Box(Modifier.weight(1f)) { KTextArea(text, { text = it }, 500, placeholder = "اكتب شيئًا للمجموعة…", minHeight = 56) }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                            KButton("نشر", {
                                val t = text.trim()
                                if (t.isNotEmpty() && !busy) {
                                    busy = true
                                    scope.launch {
                                        try { repo.postToGroup(id, t); text = ""; repo.loadGroup(id); ToastBus.show("تم النشر") }
                                        catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } finally { busy = false }
                                    }
                                }
                            }, small = true, enabled = !busy)
                        }
                    }
                } else Text("انضم إلى المجموعة لتتمكن من النشر.", Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(k.soft).padding(horizontal = 14.dp, vertical = 10.dp), style = baseText().copy(color = k.blueD, fontSize = 12.16.sp))
            }
            val list = posts.filter { it.groupId == id && repo.canSee(it) }.sortedByDescending { it.createdAt }
            if (list.isEmpty()) item { EmptyBox("لا منشورات بعد", "كن أول من يكتب في هذه المجموعة.") }
            else {
                items(list.take(shown), key = { "g" + it.id }) { PostCard(it, nav) }
                if (list.size > shown) item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { KButton("عرض المزيد (${fmt(list.size - shown)})", { shown += 10 }, kind = KBtn.Ghost) } }
            }
        }
    }
    if (dLeave) ConfirmDialog("مغادرة هذه المجموعة؟", "مغادرة", { dLeave = false; run { repo.leaveGroup(id); repo.loadGroup(id); ToastBus.show("غادرت المجموعة") } }, { dLeave = false })
    if (dDel) ConfirmDialog("حذف المجموعة نهائيًا مع كل منشوراتها؟", "حذف", { dDel = false; run { repo.deleteGroup(id); nav.root(Route.Groups); ToastBus.show("حُذفت المجموعة") } }, { dDel = false })
}
