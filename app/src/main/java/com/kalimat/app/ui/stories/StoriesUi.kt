package com.kalimat.app.ui.stories

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.MediaCache
import com.kalimat.app.data.STORY_BG
import com.kalimat.app.data.Story
import com.kalimat.app.data.User
import com.kalimat.app.ui.common.AvSize
import com.kalimat.app.ui.common.KAvatar
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.KModal
import com.kalimat.app.ui.common.MediaThumb
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.ago
import com.kalimat.app.ui.common.angleGradient
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.common.rememberDataImage
import com.kalimat.app.ui.common.rememberImagePicker
import com.kalimat.app.ui.post.KTextArea
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import com.kalimat.app.util.ImageUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SGroup(val id: String, val items: List<Story>)

private fun groups(list: List<Story>, me: String): List<SGroup> {
    val m = LinkedHashMap<String, MutableList<Story>>()
    list.forEach { m.getOrPut(it.authorId) { mutableListOf() }.add(it) }
    val ids = m.keys.sortedWith { a, b -> if (a == me) -1 else if (b == me) 1 else m[b]!!.last().createdAt.compareTo(m[a]!!.last().createdAt) }
    return ids.map { SGroup(it, m[it]!!) }
}

/** storiesHtml(): شريط القصص */
@Composable
fun StoriesStrip() {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val stories by repo.stories.collectAsStateWithLifecycle()
    val users by repo.users.collectAsStateWithLifecycle()
    val viewed by repo.viewedStories.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    val muted by repo.muted.collectAsStateWithLifecycle()
    val followed by repo.followed.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf<String?>(null) }
    var dNew by remember { mutableStateOf(false) }
    val me = repo.meId
    val gs = remember(stories, blocked, muted, followed) { groups(repo.activeStories(), me) }
    val meU = users[me] ?: User(me, "", "")

    Column(Modifier.kcard().padding(14.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // إنشاء قصة
            val shape = RoundedCornerShape(16.dp)
            Box(Modifier.width(92.dp).height(158.dp).clip(shape).background(k.card).border(1.dp, k.line, shape).clickable { dNew = true }) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth().background(k.soft), contentAlignment = Alignment.Center) {
                        val img = rememberDataImage("sa:$me:${meU.avatar?.hashCode()}", meU.avatar)
                        if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else KAvatar(meU, AvSize.Lg)
                    }
                    Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.BottomCenter) {
                        Text("إنشاء قصة", Modifier.padding(bottom = 8.dp), style = baseText().copy(fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }
                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 34.dp).size(34.dp).clip(CircleShape).background(k.btn).border(3.dp, k.card, CircleShape), contentAlignment = Alignment.Center) { KIcon(KIcons.plus, tint = Color.White, size = 18.dp) }
            }
            gs.forEach { g ->
                val u = users[g.id] ?: User(g.id, "عضو", g.id)
                val last = g.items.last()
                val seen = g.items.all { it.id in viewed }
                Box(Modifier.width(92.dp).height(158.dp).clip(shape).then(if (last.hasImg) Modifier.background(Color(0xFF0B1B3A)) else Modifier.angleGradient(STORY_BG[last.bg], 160)).clickable { open = g.id }) {
                    if (last.hasImg) MediaThumb("story", last.id, Modifier.fillMaxSize())
                    Box(Modifier.align(Alignment.TopStart).padding(9.dp).clip(RoundedCornerShape(14.dp)).border(3.dp, if (seen) Color(0x8CFFFFFF) else k.gold, RoundedCornerShape(14.dp))) { KAvatar(u, AvSize.Sm) }
                    Text(if (g.id == me) "قصتك" else u.name, Modifier.align(Alignment.BottomStart).padding(horizontal = 9.dp, vertical = 9.dp), maxLines = 1,
                        style = baseText().copy(color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
    open?.let { who -> StoryViewer(groups(repo.activeStories(), me), who) { open = null } }
    if (dNew) NewStoryDialog { dNew = false }
}

@Composable
private fun StoryViewer(all: List<SGroup>, start: String, onClose: () -> Unit) {
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val users by repo.users.collectAsStateWithLifecycle()
    var gi by remember { mutableStateOf(all.indexOfFirst { it.id == start }.coerceAtLeast(0)) }
    var idx by remember { mutableStateOf(0) }
    val prog = remember { Animatable(0f) }
    val g = all.getOrNull(gi)
    val s = g?.items?.getOrNull(idx)
    if (g == null || s == null) { LaunchedEffect(Unit) { onClose() }; return }
    val u = users[g.id] ?: User(g.id, "عضو", g.id)

    fun next() { if (idx < g.items.size - 1) idx++ else if (gi < all.size - 1) { gi++; idx = 0 } else onClose() }
    fun prev() { if (idx > 0) idx-- else if (gi > 0) { gi--; idx = all[gi].items.size - 1 } }
    // ٦ ثوانٍ لكل قصة ثم الانتقال التلقائي (.bars i.cur::after animation fill 6s)
    LaunchedEffect(s.id) {
        repo.markStoryViewed(s.id)
        prog.snapTo(0f)
        prog.animateTo(1f, tween(6000, easing = LinearEasing))
        next()
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xE0040C1C)), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxHeight().widthIn(max = 460.dp).fillMaxWidth().then(if (s.hasImg) Modifier.background(Color.Black) else Modifier.angleGradient(STORY_BG[s.bg], 160))) {
                if (s.hasImg) {
                    val bm = remember(s.id) { MediaCache.peek("story:${s.id}") }
                    MediaStoryImage(s.id)
                }
                // مناطق اللمس: اليسار = التالي، اليمين = السابق (اتجاه RTL)
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { next() })
                    Box(Modifier.width(110.dp).fillMaxHeight().clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { prev() })
                }
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp, start = 14.dp, end = 14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        g.items.forEachIndexed { i, _ ->
                            Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (i < idx) Color.White else Color(0x59FFFFFF))) {
                                if (i == idx) Box(Modifier.fillMaxHeight().fillMaxWidth(prog.value).background(Color.White))
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KAvatar(u, AvSize.Sm)
                        Column(Modifier.weight(1f)) {
                            Text(u.name, style = baseText().copy(color = Color.White, fontWeight = FontWeight.Bold, lineHeight = 20.sp))
                            Text(ago(s.createdAt), style = baseText().copy(color = Color(0xBFFFFFFF), fontSize = 11.84.sp, lineHeight = 16.sp))
                        }
                        if (g.id == repo.meId) CircleBtn(KIcons.trash) {
                            scope.launch { repo.deleteStory(s.id); ToastBus.show("حُذفت القصة"); onClose() }
                        }
                        CircleBtn(KIcons.close, onClose)
                    }
                }
                if (s.text.isNotEmpty()) {
                    if (s.hasImg) Text(s.text, Modifier.align(Alignment.BottomCenter).padding(start = 18.dp, end = 18.dp, bottom = 34.dp).clip(RoundedCornerShape(14.dp)).background(Color(0x73000000)).padding(horizontal = 14.dp, vertical = 10.dp),
                        style = baseText().copy(color = Color.White, fontSize = 17.6.sp, lineHeight = 33.sp, textAlign = TextAlign.Center))
                    else Text(s.text, Modifier.align(Alignment.Center).padding(horizontal = 24.dp), style = baseText().copy(color = Color.White, fontSize = 21.6.sp, lineHeight = 41.sp, textAlign = TextAlign.Center))
                }
            }
        }
    }
}

@Composable
private fun MediaStoryImage(id: String) {
    val bmp by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(MediaCache.peek("story:$id"), id) {
        if (value == null) value = runCatching { MediaCache.fetch("story", id) }.getOrNull()
    }
    bmp?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
}

@Composable
private fun CircleBtn(icon: Int, onClick: () -> Unit) {
    Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0x4D000000)).clickable(onClick = onClick), contentAlignment = Alignment.Center) { KIcon(icon, tint = Color.White, size = 20.dp) }
}

/** storyModal() */
@Composable
private fun NewStoryDialog(onClose: () -> Unit) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var bg by remember { mutableStateOf(0) }
    var img by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val pick = rememberImagePicker("صورة القصة", 1080) { img = it }
    KModal("قصة جديدة", onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val bm = rememberDataImage("sprev:${img?.hashCode()}", img)
            Box(Modifier.fillMaxWidth().heightIn(min = 180.dp).clip(RoundedCornerShape(16.dp)).angleGradient(STORY_BG[bg], 160), contentAlignment = Alignment.Center) {
                if (bm != null) Image(bm, null, Modifier.fillMaxWidth().heightIn(max = 300.dp), contentScale = ContentScale.Crop)
                Text(text.ifEmpty { if (bm == null) "معاينة قصتك" else "" }, Modifier.padding(16.dp), style = baseText().copy(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, textAlign = TextAlign.Center))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KButton("صورة / كاميرا", pick, kind = KBtn.Ghost, small = true, icon = KIcons.camera)
                KButton("إزالة الصورة", { img = null }, kind = KBtn.Out, small = true)
            }
            KTextArea(text, { text = it }, 160, placeholder = "اكتب شيئاً قصيراً...")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                STORY_BG.forEachIndexed { i, g ->
                    Box(Modifier.size(34.dp).clip(CircleShape).angleGradient(g, 160).border(if (bg == i) 3.dp else 1.dp, if (bg == i) k.btn else k.line, CircleShape).clickable { bg = i })
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            KButton("إلغاء", onClose, kind = KBtn.Out)
            KButton("انشر القصة", {
                val t = text.trim().take(160)
                if (t.isEmpty() && img == null) return@KButton
                if (busy) return@KButton
                busy = true
                scope.launch {
                    try {
                        val im = if (img != null) withContext(Dispatchers.Default) { ImageUtil.shrink(img!!) } else null
                        if (img != null && im == null) { ToastBus.show("الصورة كبيرة جدًا، اختر صورة أصغر."); return@launch }
                        repo.postStory(t, bg, im); onClose(); ToastBus.show("تم نشر قصتك")
                    } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } finally { busy = false }
                }
            }, enabled = !busy)
        }
    }
}
