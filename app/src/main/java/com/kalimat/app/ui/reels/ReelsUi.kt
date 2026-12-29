package com.kalimat.app.ui.reels

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.ApiException
import com.kalimat.app.data.Comment
import com.kalimat.app.data.MediaCache
import com.kalimat.app.data.Post
import com.kalimat.app.data.User
import com.kalimat.app.data.WEB_BASE
import com.kalimat.app.ui.common.AudioPlayer
import com.kalimat.app.ui.common.AvSize
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KAvatar
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KChip
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.KModal
import com.kalimat.app.ui.common.MediaThumb
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.ago
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.common.sessionExpired
import com.kalimat.app.ui.post.KTextArea
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import com.kalimat.app.util.ReelEncoder
import com.kalimat.app.util.ReelTooBig
import com.kalimat.app.util.ReelUnreadable
import com.kalimat.app.util.VoiceRecorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private fun rtime(n: Int) = "${n / 60}:${(n % 60).toString().padStart(2, '0')}".map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")

/** reelTile(p, kind): غلاف + زر تشغيل + المدة (+ الإعجابات خارج الرئيسية) */
@Composable
fun ReelTile(p: Post, kind: String, nav: NavState, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFF0B1B3A)).clickable { nav.openReel(p.id) }) {
        MediaThumb("post", p.id, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0x73000000)), contentAlignment = Alignment.Center) { KIcon(KIcons.play, tint = Color.White, size = 22.dp) }
        }
        Text(rtime(p.vdur), Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(50)).background(Color(0x80000000)).padding(horizontal = 7.dp, vertical = 2.dp), style = baseText().copy(color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp))
        if (kind != "feed") Row(Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(RoundedCornerShape(50)).background(Color(0x80000000)).padding(horizontal = 7.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            KIcon(KIcons.heart, tint = Color.White, size = 12.dp)
            Text(fmt(p.rxTotal), style = baseText().copy(color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp))
        }
    }
}

/** reelsStrip() في الرئيسية */
@Composable
fun ReelsStrip(nav: NavState) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val posts by repo.posts.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    var dNew by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { repo.syncReels(false) } }
    val rl = remember(posts, blocked) { repo.reelsAll().take(8) }
    Column(Modifier.kcard().padding(15.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("ريلز", style = baseText().copy(color = k.blueD, fontSize = 15.2.sp, fontWeight = FontWeight.Bold))
            KChip("عرض الكل", false) { nav.go(Route.Reels) }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.width(108.dp).height(176.dp).clip(RoundedCornerShape(14.dp)).background(k.soft).clickable { dNew = true }, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(k.btn), contentAlignment = Alignment.Center) { KIcon(KIcons.plus, tint = Color.White, size = 22.dp) }
                Text("ريل جديد", Modifier.padding(top = 8.dp), style = baseText().copy(color = k.blueD, fontSize = 12.5.sp, fontWeight = FontWeight.Bold))
            }
            rl.forEach { ReelTile(it, "strip", nav, Modifier.width(108.dp).height(176.dp)) }
        }
    }
    if (dNew) NewReelDialog(nav) { dNew = false }
}

/** viewReels() */
@Composable
fun ReelsScreen(nav: NavState) {
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val posts by repo.posts.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    val more by repo.reelsMore.collectAsStateWithLifecycle()
    var dNew by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { try { repo.syncReels(false) } catch (x: ApiException) { if (x.status == 401) sessionExpired() } catch (_: Exception) {} }
    val rl = remember(posts, blocked) { repo.reelsAll() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { HeadCard("ريلز", "مقاطع قصيرة من أصدقائك والمجتمع") { KButton("ريل جديد", { dNew = true }, small = true, icon = KIcons.video) } }
        if (rl.isEmpty()) item { EmptyBox("لا ريلز بعد", "كن أول من ينشر مقطعاً قصيراً.") { Box(Modifier.padding(top = 12.dp)) { KButton("ريل جديد", { dNew = true }, icon = KIcons.video) } } }
        else item {
            Column(Modifier.kcard().padding(15.dp)) {
                rl.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { ReelTile(it, "grid", nav, Modifier.weight(1f).aspectRatio(9f / 14f)) }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                if (more) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    KButton("عرض المزيد", { scope.launch { try { repo.syncReels(true) } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }, kind = KBtn.Out, small = true)
                }
            }
        }
    }
    if (dNew) NewReelDialog(nav) { dNew = false }
}

/** reelNewModal() + reelPublish() */
@Composable
fun NewReelDialog(nav: NavState, onClose: () -> Unit) {
    val k = LocalK.current
    val ctx = LocalContext.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    var uri by remember { mutableStateOf<Uri?>(null) }
    var cap by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var prog by remember { mutableStateOf(-1f) }
    var label by remember { mutableStateOf("") }
    fun pick(u: Uri?) {
        if (u == null) return
        val len = runCatching { ctx.contentResolver.openAssetFileDescriptor(u, "r")?.use { it.length } }.getOrNull() ?: -1L
        if (len > 250L * 1024 * 1024) { ToastBus.show("الملف كبير جداً، اختر مقطعاً أقصر."); return }
        uri = u
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { pick(it) }
    var camUri by remember { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { ok -> if (ok) pick(camUri) }

    KModal("ريل جديد", { if (!busy) onClose() }) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("مقطع قصير حتى ${fmt(ReelEncoder.REEL_SEC)} ثانية. يُضغط على هاتفك قبل الرفع ليكون خفيفاً. ابقَ في هذه الشاشة أثناء المعالجة.", style = baseText().copy(color = k.muted, fontSize = 13.4.sp, lineHeight = 24.sp))
            Box(Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(14.dp)).background(k.card2), contentAlignment = Alignment.Center) {
                Text(if (uri == null) "لم يُختر مقطع بعد" else "✓ تم اختيار المقطع", style = baseText().copy(color = k.muted))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KButton("من المعرض", { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }, kind = KBtn.Out, icon = KIcons.video, enabled = !busy)
                KButton("تصوير", {
                    val f = File(File(ctx.cacheDir, "camera").apply { mkdirs() }, "reel_${System.currentTimeMillis()}.mp4")
                    val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f); camUri = u; camera.launch(u)
                }, kind = KBtn.Out, icon = KIcons.camera, enabled = !busy)
            }
            KTextArea(cap, { cap = it }, 300, placeholder = "اكتب وصفاً (اختياري)...", minHeight = 48)
            if (prog >= 0f) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(k.line)) { Box(Modifier.fillMaxHeight().fillMaxWidth(prog.coerceIn(0f, 1f)).background(k.btn)) }
                Text(label, style = baseText().copy(color = k.muted, fontSize = 12.5.sp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            KButton("إلغاء", onClose, kind = KBtn.Out, enabled = !busy)
            KButton("نشر الريل", {
                val u = uri ?: return@KButton
                if (busy) return@KButton
                busy = true; prog = 0f; label = "جارٍ ضغط المقطع… ٠٪"
                scope.launch {
                    try {
                        val out = ReelEncoder.encode(ctx, u) { f -> prog = f * 0.7f; label = "جارٍ ضغط المقطع… " + fmt(Math.round(f * 100)) + "٪" }
                        label = "جارٍ التجهيز للرفع…"; prog = 0.72f
                        repo.uploadReel(out.file, out.dur, out.mime, out.poster, cap.trim()) { f -> prog = 0.72f + 0.26f * f; label = "جارٍ الرفع… " + fmt(Math.round(f * 100)) + "٪" }
                        out.file.delete()
                        onClose(); ToastBus.show("تم نشر الريل"); nav.root(Route.Reels)
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        prog = -1f
                        ToastBus.show(when {
                            e is ReelTooBig -> "المقطع ثقيل بعد الضغط، اختر مقطعاً أقصر أو أبسط."
                            e is ReelUnreadable -> "تعذّرت قراءة هذا المقطع."
                            e is ApiException && e.net -> "لا يوجد اتصال. حاول لاحقاً."
                            e is ApiException && e.status == 401 -> { sessionExpired(); "" }
                            e is ApiException -> e.msg.ifBlank { "تعذّر رفع المقطع." }
                            else -> "تعذّر رفع المقطع."
                        }.ifEmpty { "تعذّر رفع المقطع." })
                    } finally { busy = false }
                }
            }, enabled = uri != null && !busy)
        }
    }
}

@Composable
private fun Poster(id: String) {
    val bmp by produceState<ImageBitmap?>(MediaCache.peek("post:$id"), id) { if (value == null) value = runCatching { MediaCache.fetch("post", id) }.getOrNull() }
    bmp?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
}

/** openReels(startId): عارض ملء الشاشة بتمرير عمودي */
@OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun ReelViewer(startId: String, nav: NavState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val users by repo.users.collectAsStateWithLifecycle()
    val posts by repo.posts.collectAsStateWithLifecycle()
    val list = remember(startId) { repo.reelsAll().map { it.id }.let { if (startId in it) it else listOf(startId) + it } }
    val pager = rememberPagerState(initialPage = list.indexOf(startId).coerceAtLeast(0)) { list.size }
    val player = remember { ExoPlayer.Builder(ctx).build().apply { repeatMode = Player.REPEAT_MODE_ONE } }
    var muted by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("loading") }   // loading / ready / err
    var progress by remember { mutableStateOf(0f) }
    var comments by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { player.release() } }
    LaunchedEffect(muted) { player.volume = if (muted) 0f else 1f }

    val cur = list.getOrNull(pager.settledPage) ?: startId
    LaunchedEffect(cur) {
        status = "loading"; paused = false; progress = 0f
        player.pause()
        try {
            val f = repo.reelFile(cur)
            if (list.getOrNull(pager.settledPage) != cur) return@LaunchedEffect
            player.setMediaItem(MediaItem.fromUri(Uri.fromFile(f))); player.prepare(); player.playWhenReady = true
            status = "ready"
            list.getOrNull(list.indexOf(cur) + 1)?.let { n -> scope.launch { runCatching { repo.reelFile(n) } } }
        } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; status = "err" }
    }
    LaunchedEffect(cur, status) { while (status == "ready") { val d = player.duration; if (d > 0) progress = player.currentPosition.toFloat() / d; delay(100) } }

    Dialog(onDismissRequest = { if (comments != null) comments = null else onClose() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            VerticalPager(pager, Modifier.fillMaxSize()) { page ->
                val id = list[page]
                val p = posts.firstOrNull { it.id == id }
                val u = p?.let { users[it.authorId] } ?: User(p?.authorId ?: "", "عضو", "")
                val isCur = page == pager.settledPage
                Box(Modifier.fillMaxSize()) {
                    Poster(id)
                    if (isCur) AndroidView(
                        factory = { c -> PlayerView(c).apply { useController = false; resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT; setShutterBackgroundColor(android.graphics.Color.TRANSPARENT) } },
                        update = { it.player = player }, modifier = Modifier.fillMaxSize(),
                    )
                    Box(Modifier.fillMaxSize().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) {
                        if (status == "ready") { if (player.isPlaying) { player.pause(); paused = true } else { player.play(); paused = false } }
                    })
                    if (isCur && paused) Box(Modifier.align(Alignment.Center).size(64.dp).clip(CircleShape).background(Color(0x66000000)), contentAlignment = Alignment.Center) { KIcon(KIcons.play, tint = Color.White, size = 30.dp) }
                    if (isCur && status == "loading") androidx.compose.material3.CircularProgressIndicator(Modifier.align(Alignment.Center).size(34.dp), color = Color.White, strokeWidth = 3.dp)
                    if (isCur && status == "err") Text("تعذّر تحميل المقطع. مرّر لمقطع آخر.", Modifier.align(Alignment.Center).padding(24.dp), style = baseText().copy(color = Color.White, textAlign = TextAlign.Center))
                    // المعلومات (أسفل اليمين) والأزرار (يسار)
                    Column(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 14.dp, end = 80.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.clickable { onClose(); p?.let { nav.go(Route.User(it.authorId)) } }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KAvatar(u, AvSize.Sm); Text(u.name, style = baseText().copy(color = Color.White, fontWeight = FontWeight.Bold))
                        }
                        if (!p?.text.isNullOrEmpty()) Text(p!!.text, style = baseText().copy(color = Color.White, fontSize = 14.sp, lineHeight = 22.sp), maxLines = 4)
                    }
                    if (p != null) Column(Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 12.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        RAct(KIcons.heart, fmt(p.rxTotal), p.myReaction != null) { scope.launch { try { repo.react(id, p.myReaction ?: "love") } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }
                        RAct(KIcons.chat, fmt(maxOf(p.cc, 0)), false) { comments = id }
                        RAct(KIcons.share, "", false) {
                            val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, "ريل على كلمات").putExtra(Intent.EXTRA_TEXT, WEB_BASE + "#/post/" + Uri.encode(id))
                            ctx.startActivity(Intent.createChooser(i, "ريل على كلمات"))
                        }
                        RAct(if (muted) KIcons.mute else KIcons.volume, "", false) { muted = !muted }
                    }
                    if (isCur) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(Color(0x40FFFFFF))) { Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(Color.White)) }
                }
            }
            Box(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp).size(40.dp).clip(CircleShape).background(Color(0x66000000)).clickable(onClick = onClose), contentAlignment = Alignment.Center) { KIcon(KIcons.close, tint = Color.White) }
            comments?.let { pid -> ReelComments(pid) { comments = null } }
        }
    }
}

@Composable
private fun RAct(icon: Int, count: String, on: Boolean, onClick: () -> Unit) {
    Column(Modifier.clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(Color(0x66000000)), contentAlignment = Alignment.Center) { KIcon(icon, tint = if (on) Color(0xFFFF6B6B) else Color.White, size = 24.dp) }
        if (count.isNotEmpty()) Text(count, style = baseText().copy(color = Color.White, fontSize = 11.5.sp, lineHeight = 16.sp))
    }
}

/** reelCmtOpen(): ورقة التعليقات داخل العارض */
@Composable
private fun BoxScope.ReelComments(pid: String, onClose: () -> Unit) {
    val k = LocalK.current
    val ctx = LocalContext.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val cmap by repo.comments.collectAsStateWithLifecycle()
    val users by repo.users.collectAsStateWithLifecycle()
    val posts by repo.posts.collectAsStateWithLifecycle()
    val list = (cmap[pid] ?: emptyList()).sortedBy { it.at }
    val off = posts.firstOrNull { it.id == pid }?.commentsOff == true
    var text by remember { mutableStateOf("") }
    var loadErr by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }
    val recorder = remember { VoiceRecorder(ctx) }
    var rec by remember { mutableStateOf(-1) }
    LaunchedEffect(pid) { try { repo.loadComments(pid) } catch (x: Exception) { loadErr = true }; loaded = true }
    LaunchedEffect(rec >= 0) { while (rec >= 0) { delay(250); rec = recorder.seconds(); if (rec >= 60) { recorder.stop(false)?.let { r -> scope.launch { runCatching { repo.addVoiceComment(pid, r.first, r.second, null) } } }; rec = -1 } } }
    DisposableEffect(Unit) { onDispose { recorder.stop(true) } }
    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok && recorder.start()) rec = 0 else ToastBus.show("تعذّر الوصول إلى الميكروفون. امنح الإذن من الإعدادات.") }

    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.62f).clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).background(k.card).imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("التعليقات", style = baseText().copy(fontWeight = FontWeight.Bold))
            Box(Modifier.size(34.dp).clip(CircleShape).background(k.card2).clickable(onClick = onClose), contentAlignment = Alignment.Center) { KIcon(KIcons.close, tint = k.ink, size = 18.dp) }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (!loaded) Text("جارٍ التحميل…", Modifier.align(Alignment.Center), style = baseText().copy(color = k.muted))
            else if (loadErr && list.isEmpty()) Text("تعذّر تحميل التعليقات.", Modifier.align(Alignment.Center), style = baseText().copy(color = k.muted))
            else if (list.isEmpty()) Text("لا تعليقات بعد.", Modifier.align(Alignment.Center), style = baseText().copy(color = k.muted))
            else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                list.forEach { c ->
                    val u = users[c.authorId] ?: User(c.authorId, "عضو", c.authorId)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KAvatar(u, AvSize.Sm)
                        Column {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(u.name, style = baseText().copy(fontWeight = FontWeight.Bold, fontSize = 13.6.sp))
                                Text(ago(c.at), style = baseText().copy(color = k.muted, fontSize = 11.5.sp))
                            }
                            if (c.hasAudio) AudioPlayer("cmt", c.id, c.dur, k.ink, k.line, Modifier.width(220.dp))
                            if (c.text.isNotEmpty()) Text(c.text, style = baseText().copy(fontSize = 14.sp, lineHeight = 22.sp))
                        }
                    }
                }
            }
        }
        if (off) Text("التعليقات مغلقة على هذا المقطع.", Modifier.fillMaxWidth().padding(12.dp), style = baseText().copy(color = k.muted, textAlign = TextAlign.Center))
        else if (rec >= 0) Row(Modifier.fillMaxWidth().background(k.soft).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFE0392B)))
            Text("جارٍ التسجيل ${rec}s", Modifier.weight(1f), style = baseText())
            KButton("إلغاء", { recorder.stop(true); rec = -1 }, kind = KBtn.Out, small = true)
            KButton("إرسال", { val r = recorder.stop(false); rec = -1; if (r != null) scope.launch { try { repo.addVoiceComment(pid, r.first, r.second, null) } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }, small = true, icon = KIcons.send)
        } else Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val shape = RoundedCornerShape(13.dp)
            val send = { val t = text.trim(); if (t.isNotEmpty()) { text = ""; scope.launch { try { repo.addComment(pid, t, null) } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; text = t; cfail(x) } } } }
            Box(Modifier.weight(1f).clip(shape).background(k.card).border(1.dp, k.line, shape).padding(horizontal = 13.dp, vertical = 10.dp)) {
                if (text.isEmpty()) Text("اكتب تعليقاً...", style = baseText().copy(color = k.muted))
                BasicTextField(text, { if (it.length <= 300) text = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = baseText(), cursorBrush = SolidColor(k.blue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() }))
            }
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(k.card2).clickable {
                if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) { if (recorder.start()) rec = 0 } else micPerm.launch(android.Manifest.permission.RECORD_AUDIO)
            }, contentAlignment = Alignment.Center) { KIcon(KIcons.mic, tint = k.muted) }
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(k.btn).clickable { send() }, contentAlignment = Alignment.Center) { KIcon(KIcons.send, tint = Color.White) }
        }
    }
}
