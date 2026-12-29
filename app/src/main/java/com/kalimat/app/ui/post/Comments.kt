package com.kalimat.app.ui.post

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.Comment
import com.kalimat.app.data.Post
import com.kalimat.app.data.User
import com.kalimat.app.ui.common.AvSize
import com.kalimat.app.ui.common.KAvatar
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.ago
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.common.richText
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import kotlinx.coroutines.launch

private data class ReplyTo(val rootId: String, val name: String, val handle: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommentsSection(p: Post, nav: NavState) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val cmap by repo.comments.collectAsStateWithLifecycle()
    val users by repo.users.collectAsStateWithLifecycle()
    val list = cmap[p.id] ?: emptyList()
    var showAll by remember(p.id) { mutableStateOf(false) }
    val rpOpen = remember(p.id) { mutableStateListOf<String>() }
    var reply by remember(p.id) { mutableStateOf<ReplyTo?>(null) }
    var text by remember(p.id) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Comment?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val recorder = remember { com.kalimat.app.util.VoiceRecorder(ctx) }
    var rec by remember { mutableStateOf(-1) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { recorder.stop(true) } }
    fun sendVoice() {
        val r = recorder.stop(false); rec = -1
        if (r == null) return
        if (r.first.length > 440000) { ToastBus.show("المقطع الصوتي طويل جدًا."); return }
        scope.launch { try { repo.addVoiceComment(p.id, r.first, r.second, reply?.rootId); reply = null } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } }
    }
    LaunchedEffect(rec >= 0) { while (rec >= 0) { kotlinx.coroutines.delay(250); rec = recorder.seconds(); if (rec >= 60) sendVoice() } }
    val micPerm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok ->
        if (ok && recorder.start()) rec = 0 else ToastBus.show("تعذّر الوصول إلى الميكروفون. امنح الإذن من الإعدادات.")
    }
    var deleting by remember { mutableStateOf<Comment?>(null) }

    LaunchedEffect(p.id) { runCatching { repo.loadComments(p.id) } }

    fun user(id: String) = users[id] ?: User(id, "عضو", id)
    val tops = list.filter { it.parentId == null }.sortedBy { it.at }
    val LIM = 4
    val hid = if (showAll) 0 else maxOf(0, tops.size - LIM)

    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
        Column(Modifier.fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (tops.isEmpty()) Text("لا توجد تعليقات بعد.", Modifier.fillMaxWidth(), style = baseText().copy(color = k.muted, fontSize = 12.8.sp, textAlign = TextAlign.Center))
            if (hid > 0) TextLink("عرض التعليقات السابقة (${fmt(hid)})") { showAll = true }
            tops.drop(hid).forEach { c ->
                CommentRow(p, c, false, ::user, nav,
                    onLike = { scope.launch { try { repo.likeComment(p.id, c) } catch (x: Exception) { cfail(x) } } },
                    onReply = { u -> reply = ReplyTo(c.id, u.name, u.handle); if (text.isEmpty()) text = "@${u.handle} " },
                    onEdit = { editing = c }, onDelete = { deleting = c })
                val rs = list.filter { it.parentId == c.id }.sortedBy { it.at }
                val open = c.id in rpOpen || rs.size <= 1
                (if (open) rs else rs.take(1)).forEach { r ->
                    CommentRow(p, r, true, ::user, nav,
                        onLike = { scope.launch { try { repo.likeComment(p.id, r) } catch (x: Exception) { cfail(x) } } },
                        onReply = { u -> reply = ReplyTo(c.id, u.name, u.handle); if (text.isEmpty()) text = "@${u.handle} " },
                        onEdit = { editing = r }, onDelete = { deleting = r })
                }
                if (!open) TextLink("عرض ${fmt(rs.size - 1)} " + (if (rs.size - 1 == 1) "رد آخر" else "ردود أخرى"), Modifier.padding(start = 44.dp)) { rpOpen.add(c.id) }
            }
            if (p.commentsOff) {
                Text("التعليقات مغلقة على هذا المنشور.", Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(k.soft).padding(horizontal = 14.dp, vertical = 10.dp),
                    style = baseText().copy(color = k.blueD, fontSize = 12.16.sp))
            } else {
                reply?.let { r ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(k.soft).padding(horizontal = 10.dp, vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("الرد على ${r.name}", style = baseText().copy(color = k.blueD, fontSize = 12.16.sp))
                        Box(Modifier.clickable { reply = null }) { KIcon(KIcons.close, tint = k.blueD, size = 16.dp) }
                    }
                }
                if (rec >= 0) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(k.soft).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Color(0xFFE0392B)))
                    Text("جارٍ التسجيل " + fmt(rec) + "s", Modifier.weight(1f), style = baseText().copy(fontSize = 13.sp))
                    com.kalimat.app.ui.common.KButton("إلغاء", { recorder.stop(true); rec = -1 }, kind = com.kalimat.app.ui.common.KBtn.Out, small = true)
                    com.kalimat.app.ui.common.KButton("إرسال", { sendVoice() }, small = true, icon = KIcons.send)
                } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val shape = RoundedCornerShape(13.dp)
                    val send = {
                        val t = text.trim()
                        if (t.isNotEmpty() && !busy) {
                            busy = true
                            scope.launch {
                                try {
                                    repo.addComment(p.id, t, reply?.rootId)
                                    text = ""; reply = null
                                } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) }
                                finally { busy = false }
                            }
                        }
                    }
                    Box(Modifier.weight(1f).clip(shape).background(k.card).border(1.dp, k.line, shape).padding(horizontal = 13.dp, vertical = 10.dp)) {
                        if (text.isEmpty()) Text("اكتب تعليقاً...", style = baseText().copy(color = k.muted))
                        BasicTextField(
                            text, { if (it.length <= 300) text = it }, Modifier.fillMaxWidth(), singleLine = true,
                            textStyle = baseText(), cursorBrush = SolidColor(k.blue),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() }),
                        )
                    }
                    Box(Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp).clip(RoundedCornerShape(11.dp)).background(k.card2).clickable {
                        if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) { if (recorder.start()) rec = 0 }
                        else micPerm.launch(android.Manifest.permission.RECORD_AUDIO)
                    }, contentAlignment = Alignment.Center) { KIcon(KIcons.mic, tint = k.muted) }
                    Box(
                        Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 44.dp).clip(RoundedCornerShape(11.dp)).background(k.btn).clickable { send() },
                        contentAlignment = Alignment.Center,
                    ) { KIcon(KIcons.send, tint = androidx.compose.ui.graphics.Color.White) }
                }
            }
        }
    }

    editing?.let { c ->
        TextEditDialog("تعديل التعليق", c.text, 300, { t ->
            editing = null
            if (t.trim().isNotEmpty()) scope.launch { try { repo.editComment(p.id, c.id, t.trim()) } catch (x: Exception) { cfail(x) } }
        }, { editing = null })
    }
    deleting?.let { c ->
        ConfirmDialog("حذف هذا التعليق؟", "حذف", {
            deleting = null
            scope.launch { try { repo.deleteComment(p.id, c.id); ToastBus.show("حُذف التعليق") } catch (x: Exception) { cfail(x) } }
        }, { deleting = null })
    }
}

@Composable
private fun TextLink(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        text, modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick).padding(horizontal = 4.dp, vertical = 6.dp),
        style = baseText().copy(color = LocalK.current.blue, fontWeight = FontWeight.SemiBold, fontSize = 13.12.sp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommentRow(
    p: Post, c: Comment, reply: Boolean, user: (String) -> User, nav: NavState,
    onLike: () -> Unit, onReply: (User) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit,
) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val a = user(c.authorId)
    val me = repo.meId
    val canDel = c.authorId == me || p.authorId == me
    Row(Modifier.fillMaxWidth().padding(start = if (reply) 34.dp else 0.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { nav.go(Route.User(a.id)) }) { KAvatar(a, AvSize.Sm) }
        Column(Modifier.weight(1f)) {
            Column(Modifier.widthIn(max = 600.dp).clip(RoundedCornerShape(14.dp)).background(k.card2).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(a.name, style = baseText().copy(fontSize = 12.8.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp))
                if (c.hasAudio) com.kalimat.app.ui.common.AudioPlayer("cmt", c.id, c.dur, k.ink, k.line, Modifier.androidx_w220())
                if (c.text.isNotEmpty()) Text(richText(c.text, k.blue) { nav.go(Route.Tag(it)) }, style = baseText().copy(fontSize = 13.6.sp, lineHeight = 23.sp))
            }
            FlowRow(Modifier.padding(horizontal = 6.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val st = baseText().copy(color = k.muted, fontSize = 11.52.sp, lineHeight = 18.sp)
                Text(ago(c.at) + if (c.edited) " · عُدّل" else "", style = st)
                Text(
                    (if (c.liked) "أعجبك" else "إعجاب") + if (c.likes > 0) " · " + fmt(c.likes) else "",
                    Modifier.clickable(onClick = onLike),
                    style = if (c.liked) st.copy(color = k.danger, fontWeight = FontWeight.Bold) else st,
                )
                if (!p.commentsOff) Text("رد", Modifier.clickable { onReply(a) }, style = st)
                if (c.authorId == me && !c.hasAudio) Text("تعديل", Modifier.clickable(onClick = onEdit), style = st)
                if (canDel) Text("حذف", Modifier.clickable(onClick = onDelete), style = st)
            }
        }
    }
}

private fun Modifier.androidx_w220() = this.then(Modifier.width(220.dp))
