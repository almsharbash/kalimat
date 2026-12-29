package com.kalimat.app.ui.messages

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.ApiException
import com.kalimat.app.data.EMOJIS
import com.kalimat.app.data.MediaCache
import com.kalimat.app.data.Msg
import com.kalimat.app.data.User
import com.kalimat.app.ui.common.AudioPlayer
import com.kalimat.app.ui.common.AvSize
import com.kalimat.app.ui.common.Badge
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KAvatar
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.KModal
import com.kalimat.app.ui.common.MediaImage
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.VerifiedBadge
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.common.richText
import com.kalimat.app.ui.common.sessionExpired
import com.kalimat.app.ui.post.ConfirmDialog
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import com.kalimat.app.util.ImageUtil
import com.kalimat.app.util.VoiceRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun clock(t: Long) = SimpleDateFormat("hh:mm a", Locale("ar")).format(Date(t)).map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")
private fun msgPreview(m: Msg) = if (m.text.isNotEmpty()) m.text else if (m.hasImg) "📷 صورة" else if (m.hasAudio) "🎤 رسالة صوتية" else ""
private fun mmss(s: Int) = "${s / 60}:${(s % 60).toString().padStart(2, '0')}".map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")

/** viewMessages() — قائمة المحادثات أو المحادثة المفتوحة (على الجوال تُخفى القائمة عند فتح محادثة) */
@Composable
fun MessagesScreen(nav: NavState, chatId: String?) {
    val repo = KalimatApp.instance.repo
    val users by repo.users.collectAsStateWithLifecycle()
    val chats by repo.chats.collectAsStateWithLifecycle()
    val chatRead by repo.chatRead.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    var newChat by remember { mutableStateOf(false) }
    // مزامنة سريعة (٣٫٥ ثانية) أثناء فتح الشاشة، كما في الأصل
    LaunchedEffect(chatId) {
        while (true) {
            try { repo.syncMessages() } catch (x: ApiException) { if (x.status == 401 && x.code == "unauthorized") sessionExpired() } catch (_: Exception) {}
            if (chatId != null) { repo.markChatOpen(chatId); runCatching { repo.markReadSrv(chatId) } }
            delay(3500)
        }
    }
    val me = repo.meId
    if (chatId != null && users.containsKey(chatId) && chatId != me) {
        ThreadView(users[chatId]!!, nav)
        return
    }
    val k = LocalK.current
    val ids = chats.keys.filter { it !in blocked && !chats[it].isNullOrEmpty() }.sortedByDescending { chats[it]!!.last().at }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { HeadCard("الرسائل", "تواصل مباشر مع الأعضاء") }
        item {
            Column(Modifier.kcard()) {
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("المحادثات", style = baseText().copy(color = k.blueD, fontSize = 17.6.sp, fontWeight = FontWeight.Bold))
                    KButton("جديدة", { newChat = true }, small = true, icon = KIcons.plus)
                }
                if (ids.isEmpty()) Text("لا توجد محادثات بعد.", Modifier.padding(14.dp), style = baseText().copy(color = k.muted))
                ids.forEachIndexed { i, id ->
                    val u = users[id] ?: User(id, "عضو", id)
                    val ms = chats[id]!!; val last = ms.last()
                    val un = ms.count { it.from != me && it.at > (chatRead[id] ?: 0L) }
                    if (i >= 0) Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
                    Row(Modifier.fillMaxWidth().clickable { nav.go(Route.Chat(id)) }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KAvatar(u, AvSize.Sm)
                        Column(Modifier.weight(1f)) {
                            Text(u.name, style = baseText().copy(fontWeight = FontWeight.Bold), maxLines = 1)
                            Text((if (last.from == me) "أنت: " else "") + msgPreview(last), maxLines = 1, overflow = TextOverflow.Ellipsis, style = baseText().copy(color = k.muted, fontSize = 12.16.sp, lineHeight = 18.sp))
                        }
                        Badge(un)
                    }
                }
            }
        }
    }
    if (newChat) NewChatDialog(nav) { newChat = false }
}

@Composable
private fun NewChatDialog(nav: NavState, onClose: () -> Unit) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val users by repo.users.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    val people = users.values.filter { it.id != repo.meId && it.id !in blocked }
    KModal("محادثة جديدة", onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
            people.forEach { u ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KAvatar(u, AvSize.Sm)
                    Column(Modifier.weight(1f)) {
                        Text(u.name, style = baseText().copy(fontWeight = FontWeight.Bold, fontSize = 14.4.sp), maxLines = 1)
                        Text("@${u.handle}", style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 16.sp))
                    }
                    KButton("مراسلة", { onClose(); nav.go(Route.Chat(u.id)) }, small = true)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThreadView(u: User, nav: NavState) {
    val k = LocalK.current
    val ctx = LocalContext.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val chats by repo.chats.collectAsStateWithLifecycle()
    val readUp by repo.readUp.collectAsStateWithLifecycle()
    val ms = chats[u.id] ?: emptyList()
    val me = repo.meId
    var text by rememberSaveable(u.id) { mutableStateOf("") }
    var emoji by remember { mutableStateOf(false) }
    var reply by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var viewImg by remember { mutableStateOf<String?>(null) }
    var clear by remember { mutableStateOf(false) }
    val recorder = remember { VoiceRecorder(ctx) }
    var recSec by remember { mutableStateOf(-1) }       // -1 = لا تسجيل
    val listState = rememberLazyListState()

    fun send(t: String, img: String? = null, audio: String? = null, dur: Int = 0) {
        if (busy) return
        val tt = t.trim()
        if (tt.isEmpty() && img == null && audio == null) return
        busy = true
        scope.launch {
            try {
                val im = if (img != null) withContext(Dispatchers.Default) { ImageUtil.shrink(img) } else null
                if (img != null && im == null) { ToastBus.show("الصورة كبيرة جدًا، اختر صورة أصغر."); return@launch }
                if (audio != null && audio.length > 440000) { ToastBus.show("المقطع الصوتي طويل جدًا."); return@launch }
                if (repo.sendMessage(u.id, tt, im, audio, dur)) { if (audio == null && img == null) text = ""; reply = null }
            } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } finally { busy = false }
        }
    }
    fun stopRec(cancel: Boolean) {
        val r = recorder.stop(cancel); recSec = -1
        if (r != null) send("", null, r.first, r.second)
    }
    // مؤقت التسجيل (أقصى ٦٠ ثانية)
    LaunchedEffect(recSec >= 0) {
        while (recSec >= 0) { delay(250); recSec = recorder.seconds(); if (recSec >= 60) stopRec(false) }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { recorder.stop(true) } }

    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok) ToastBus.show("تعذّر الوصول إلى الميكروفون. امنح الإذن من الإعدادات.")
        else if (recorder.start()) recSec = 0 else ToastBus.show("تعذّر الوصول إلى الميكروفون. امنح الإذن من الإعدادات.")
    }
    fun startRec() {
        if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            if (recorder.start()) recSec = 0 else ToastBus.show("تعذّر الوصول إلى الميكروفون. امنح الإذن من الإعدادات.")
        } else micPerm.launch(Manifest.permission.RECORD_AUDIO)
    }
    fun loadUri(uri: Uri?) { if (uri != null) scope.launch { val d = withContext(Dispatchers.IO) { runCatching { ImageUtil.uriToDataUri(ctx, uri) }.getOrNull() }; if (d == null) ToastBus.show("تعذّر قراءة الصورة.") else send("", d) } }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { loadUri(it) }
    var camUri by remember { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) loadUri(camUri) }

    LaunchedEffect(ms.size) { if (ms.isNotEmpty()) listState.animateScrollToItem(ms.size) }

    Column(Modifier.fillMaxSize().padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 10.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        HeadCard("الرسائل", "تواصل مباشر مع الأعضاء")
        Column(Modifier.kcard().weight(1f)) {
            // thead
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(k.card2).clickable { if (!nav.back()) nav.root(Route.Messages) }, contentAlignment = Alignment.Center) { KIcon(KIcons.back, tint = k.ink) }
                KAvatar(u, AvSize.Sm)
                Column(Modifier.weight(1f).clickable { nav.go(Route.User(u.id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(u.name, style = baseText().copy(fontWeight = FontWeight.Bold), maxLines = 1)
                        if (u.verified) { androidx.compose.foundation.layout.Spacer(Modifier.width(4.dp)); VerifiedBadge() }
                    }
                    Text("@${u.handle}", style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 16.sp))
                }
                if (ms.isNotEmpty()) KButton("مسح", { clear = true }, kind = KBtn.Ghost, small = true)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
            // tbody
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (ms.isEmpty()) Text("ابدأ المحادثة بأول رسالة.", Modifier.align(Alignment.Center), style = baseText().copy(color = k.muted))
                else LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ms, key = { it.id }) { m ->
                        Bubble(m, m.from == me, u,
                            onReply = { reply = msgPreview(m).take(80) to (m.from == me) },
                            onCopy = {
                                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("msg", m.text)); ToastBus.show("نُسخ")
                            },
                            onDelete = { scope.launch { repo.deleteMessage(u.id, m.id) } },
                            onImage = { viewImg = m.id },
                            nav = nav,
                        )
                    }
                    item(key = "rcpt") {
                        val last = ms.lastOrNull()
                        if (last != null && last.from == me) Text(if ((readUp[u.id] ?: 0L) >= last.at) "تمت القراءة" else "أُرسلت", Modifier.padding(horizontal = 6.dp), style = baseText().copy(color = k.muted, fontSize = 11.52.sp))
                    }
                }
            }
            reply?.let { (t, _) ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(10.dp)).background(k.soft).padding(horizontal = 10.dp, vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("رد على: $t", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = baseText().copy(color = k.blueD, fontSize = 12.16.sp))
                    Box(Modifier.clickable { reply = null }) { KIcon(KIcons.close, tint = k.blueD, size = 16.dp) }
                }
            }
            if (emoji) FlowRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(14.dp)).background(k.card2).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                EMOJIS.forEach { e -> Box(Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).clickable { text += e }, contentAlignment = Alignment.Center) { Text(e, style = baseText().copy(fontSize = 19.2.sp)) } }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
            if (recSec >= 0) {
                Row(Modifier.fillMaxWidth().background(k.soft).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFE0392B)))
                    Text("جارٍ التسجيل", style = baseText())
                    Text(mmss(recSec), style = baseText().copy(fontWeight = FontWeight.Bold))
                    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                    KButton("إلغاء", { stopRec(true) }, kind = KBtn.Out, small = true)
                    KButton("إرسال", { stopRec(false) }, small = true, icon = KIcons.send)
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconB(KIcons.smile, emoji) { emoji = !emoji }
                    IconB(KIcons.camera, false) {
                        val f = File(File(ctx.cacheDir, "camera").apply { mkdirs() }, "chat_${System.currentTimeMillis()}.jpg")
                        val uu = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f); camUri = uu; camera.launch(uu)
                    }
                    IconB(KIcons.image, false) { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    val shape = RoundedCornerShape(13.dp)
                    Box(Modifier.weight(1f).clip(shape).background(k.card).border(1.dp, k.line, shape).padding(horizontal = 13.dp, vertical = 10.dp)) {
                        if (text.isEmpty()) Text("اكتب رسالة...", style = baseText().copy(color = k.muted))
                        BasicTextField(
                            text, { if (it.length <= 1000) text = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = baseText(), cursorBrush = SolidColor(k.blue),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(text) }),
                        )
                    }
                    IconB(KIcons.mic, false) { startRec() }
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(k.btn).clickable { send(text) }, contentAlignment = Alignment.Center) { KIcon(KIcons.send, tint = Color.White) }
                }
            }
        }
    }
    if (clear) ConfirmDialog("مسح كل رسائل هذه المحادثة من جهازك؟", "مسح", { clear = false; repo.clearChat(u.id) }, { clear = false })
    viewImg?.let { id ->
        Dialog(onDismissRequest = { viewImg = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color(0xE6000000)).clickable { viewImg = null }, contentAlignment = Alignment.Center) {
                val bm = MediaCache.peek("msg:$id")
                if (bm != null) Image(bm, null, Modifier.fillMaxWidth().padding(8.dp), contentScale = ContentScale.Fit)
            }
        }
    }
}

@Composable
private fun IconB(icon: Int, on: Boolean, onClick: () -> Unit) {
    val k = LocalK.current
    Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(if (on) k.soft else k.card2).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        KIcon(icon, tint = if (on) k.blueD else k.muted)
    }
}

@Composable
private fun Bubble(m: Msg, mine: Boolean, u: User, onReply: () -> Unit, onCopy: () -> Unit, onDelete: () -> Unit, onImage: () -> Unit, nav: NavState) {
    val k = LocalK.current
    val fg = if (mine) Color.White else k.ink
    val shape = RoundedCornerShape(16.dp)
    // .bub: max-width 78%؛ رسائل الطرف الآخر تتمدد حتى الحد الأعلى كما في السلوك الأصلي، وتنكمش رسائلي لمحتواها
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        val maxW = maxWidth * 0.78f
        Column(
            Modifier.then(if (mine) Modifier.androidx_widthIn(maxW) else Modifier.width(maxW))
                .clip(shape).background(if (mine) k.btn else k.card2).padding(horizontal = 13.dp, vertical = 9.dp),
        ) {
            if (m.hasImg) MediaImage("msg", m.id, Modifier.padding(bottom = 4.dp).clickable(onClick = onImage), maxHeight = 260.dp)
            if (m.hasAudio) AudioPlayer("msg", m.id, m.dur, fg, fg.copy(alpha = .3f), Modifier.width(220.dp))
            if (m.text.isNotEmpty()) Text(richText(m.text, if (mine) Color.White else k.blue) { nav.go(Route.Tag(it)) }, style = baseText().copy(color = fg, fontSize = 14.4.sp, lineHeight = 23.sp))
            Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val st = baseText().copy(color = fg.copy(alpha = .75f), fontSize = 10.56.sp, lineHeight = 15.sp)
                Text(clock(m.at), style = st)
                Text("رد", Modifier.clickable(onClick = onReply), style = st.copy(textDecoration = TextDecoration.Underline))
                if (m.text.isNotEmpty()) Text("نسخ", Modifier.clickable(onClick = onCopy), style = st.copy(textDecoration = TextDecoration.Underline))
                if (mine) Text("حذف", Modifier.clickable(onClick = onDelete), style = st.copy(textDecoration = TextDecoration.Underline))
            }
        }
    }
}

private fun Modifier.androidx_widthIn(max: androidx.compose.ui.unit.Dp) = this.widthIn(max = max)
