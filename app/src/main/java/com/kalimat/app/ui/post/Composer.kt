package com.kalimat.app.ui.post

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.EMOJIS
import com.kalimat.app.data.FEELINGS
import com.kalimat.app.data.STORY_BG
import com.kalimat.app.data.User
import com.kalimat.app.data.VIS
import com.kalimat.app.ui.common.AvSize
import com.kalimat.app.ui.common.KAvatar
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.angleGradient
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import com.kalimat.app.util.ImageUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Composer(focusSignal: Int, onPublished: () -> Unit) {
    val k = LocalK.current
    val ctx = LocalContext.current
    val app = KalimatApp.instance
    val repo = app.repo
    val scope = rememberCoroutineScope()
    val users by repo.users.collectAsStateWithLifecycle()
    val meU = users[repo.meId] ?: User(repo.meId, app.session.account.value?.name ?: "", app.session.account.value?.handle ?: "")

    var tf by remember { mutableStateOf(TextFieldValue("")) }
    var img by remember { mutableStateOf<String?>(null) }
    var pollN by remember { mutableStateOf(0) }          // 0 = بلا استطلاع
    val pollOpts = remember { mutableStateListOf("", "", "", "") }
    var bg by remember { mutableStateOf<Int?>(null) }
    var bgOpen by remember { mutableStateOf(false) }
    var emoji by remember { mutableStateOf(false) }
    var feel by remember { mutableStateOf("") }
    var vis by remember { mutableStateOf(app.prefs.defVis) }
    var off by remember { mutableStateOf(!app.prefs.defComments) }
    var focused by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val fr = remember { FocusRequester() }

    LaunchedEffect(focusSignal) { if (focusSignal > 0) runCatching { fr.requestFocus() } }

    val text = tf.text
    val poll = pollN > 0
    val bgOn = bg != null && img == null && !poll
    val has = text.isNotEmpty() || img != null || poll || bg != null || bgOpen || emoji || feel.isNotEmpty()
    val compact = !has && !focused
    val opts = if (poll) pollOpts.take(pollN).map { it.trim().take(60) }.filter { it.isNotEmpty() } else emptyList()
    val canPublish = if (poll) text.trim().isNotEmpty() && opts.size >= 2 else (text.trim().isNotEmpty() || img != null)

    fun loadUri(u: Uri?) {
        if (u == null) return
        scope.launch {
            val d = withContext(Dispatchers.IO) { runCatching { ImageUtil.uriToDataUri(ctx, u) }.getOrNull() }
            if (d == null) ToastBus.show("تعذّر قراءة الصورة.") else img = d
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { loadUri(it) }
    var camUri by remember { mutableStateOf<Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) loadUri(camUri) }
    fun pickImage() { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    fun takePhoto() {
        val f = File(File(ctx.cacheDir, "camera").apply { mkdirs() }, "post_${System.currentTimeMillis()}.jpg")
        val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
        camUri = u; camera.launch(u)
    }

    fun publish() {
        if (!canPublish || busy) return
        busy = true
        scope.launch {
            try {
                var shrunk: String? = null
                if (img != null) {
                    shrunk = withContext(Dispatchers.Default) { ImageUtil.shrink(img!!) }
                    if (shrunk == null) { ToastBus.show("الصورة كبيرة جدًا، اختر صورة أصغر."); return@launch }
                }
                val body = buildJsonObject {
                    put("text", JsonPrimitive(text.trim())); put("visibility", JsonPrimitive(vis))
                    put("commentsOff", JsonPrimitive(off)); put("feeling", JsonPrimitive(if (feel in FEELINGS) feel else ""))
                    if (shrunk != null) put("img", JsonPrimitive(shrunk))
                    if (poll) put("poll", buildJsonObject { put("options", JsonArray(opts.map { JsonPrimitive(it) })) })
                    else if (bg != null && shrunk == null) put("bg", JsonPrimitive(bg!!))
                }
                val p = repo.publish(body)
                if (p != null && shrunk != null) com.kalimat.app.data.MediaCache.putUri("post:${p.id}", shrunk)
                tf = TextFieldValue(""); img = null; pollN = 0; pollOpts.indices.forEach { pollOpts[it] = "" }
                bg = null; bgOpen = false; emoji = false; feel = ""; vis = app.prefs.defVis; off = !app.prefs.defComments
                ToastBus.show("تم نشر لحظتك")
                onPublished()
            } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } finally { busy = false }
        }
    }

    Column(Modifier.kcard().padding(start = 18.dp, end = 18.dp, top = if (compact) 12.dp else 16.dp, bottom = if (compact) 12.dp else 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = if (compact) Alignment.CenterVertically else Alignment.Top) {
            KAvatar(meU, AvSize.Md)
            val shape = if (compact) RoundedCornerShape(50) else if (bgOn) RoundedCornerShape(14.dp) else RoundedCornerShape(0.dp)
            Box(
                Modifier.weight(1f)
                    .then(if (bgOn) Modifier.clip(shape).angleGradient(STORY_BG[bg!!], 160)
                    else if (compact) Modifier.clip(shape).border(1.dp, k.line, shape) else Modifier)
                    .defaultMinSize(minHeight = if (compact) 44.dp else if (bgOn) 150.dp else 78.dp)
                    .padding(horizontal = if (compact) 16.dp else if (bgOn) 16.dp else 2.dp, vertical = if (compact) 10.dp else if (bgOn) 16.dp else 4.dp),
                contentAlignment = if (bgOn) Alignment.Center else Alignment.TopStart,
            ) {
                if (text.isEmpty()) Text("بم تفكر؟", style = baseText().copy(color = if (bgOn) Color(0xBFFFFFFF) else k.muted, fontSize = if (bgOn) 20.sp else 16.sp, textAlign = if (bgOn) TextAlign.Center else TextAlign.Start, lineHeight = 28.8.sp))
                BasicTextField(
                    tf, { if (it.text.length <= 500) tf = it }, Modifier.fillMaxWidth().focusRequester(fr).onFocusChanged { focused = it.isFocused },
                    textStyle = baseText().copy(
                        color = if (bgOn) Color.White else k.ink, fontSize = if (bgOn) 20.sp else 16.sp, lineHeight = 28.8.sp,
                        fontWeight = if (bgOn) FontWeight.Bold else FontWeight.Normal, textAlign = if (bgOn) TextAlign.Center else TextAlign.Start,
                    ),
                    cursorBrush = SolidColor(if (bgOn) Color.White else k.blue),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
            if (compact) Box(Modifier.clickable { pickImage() }.padding(6.dp)) { KIcon(KIcons.image, tint = k.blue, size = 26.dp) }
        }

        if (poll) {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(k.card2).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("خيارات الاستطلاع", style = baseText().copy(color = k.blueD, fontSize = 13.6.sp, fontWeight = FontWeight.Bold))
                for (i in 0 until pollN) {
                    val shape = RoundedCornerShape(13.dp)
                    Box(Modifier.fillMaxWidth().clip(shape).background(k.card).border(1.dp, k.line, shape).padding(horizontal = 13.dp, vertical = 10.dp)) {
                        if (pollOpts[i].isEmpty()) Text("الخيار ${fmt(i + 1)}", style = baseText().copy(color = k.muted))
                        BasicTextField(pollOpts[i], { if (it.length <= 60) pollOpts[i] = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = baseText(), cursorBrush = SolidColor(k.blue))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (pollN < 4) KButton("+ إضافة خيار", { pollN++ }, kind = KBtn.Ghost, small = true)
                    KButton("إلغاء الاستطلاع", { pollN = 0 }, kind = KBtn.Out, small = true)
                }
            }
        }
        img?.let { d ->
            Box(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                val bmp = com.kalimat.app.ui.common.rememberDataImage("prev:" + d.length + ":" + d.hashCode(), d)
                if (bmp != null) Image(bmp, "معاينة الصورة", Modifier.fillMaxWidth().heightIn(max = 430.dp).clip(RoundedCornerShape(14.dp)).background(k.card2), contentScale = ContentScale.Crop)
                Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(32.dp).clip(CircleShape).background(Color(0x8C000000)).clickable { img = null }, contentAlignment = Alignment.Center) {
                    KIcon(KIcons.close, tint = Color.White, size = 18.dp)
                }
            }
        }
        if (bgOpen && img == null && !poll) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                STORY_BG.forEachIndexed { i, g ->
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).angleGradient(g, 160)
                            .then(if (bg == i) Modifier.border(3.dp, k.card, CircleShape).border(1.dp, k.btn, CircleShape) else Modifier.border(1.dp, k.line, CircleShape))
                            .clickable { bg = if (bg == i) null else i },
                    )
                }
            }
        }
        if (emoji) {
            FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(k.card2).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                EMOJIS.forEach { e ->
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).clickable {
                        val s = tf.selection.min; val en = tf.selection.max
                        val nt = (text.substring(0, s) + e + text.substring(en)).take(500)
                        tf = TextFieldValue(nt, TextRange(minOf(nt.length, s + e.length)))
                    }, contentAlignment = Alignment.Center) { Text(e, style = baseText().copy(fontSize = 19.2.sp)) }
                }
            }
        }

        if (!compact) {
            FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                Tool(KIcons.image, "صورة") { pickImage() }
                Tool(KIcons.camera, "كاميرا") { takePhoto() }
                Tool(KIcons.poll, "استطلاع") { if (poll) pollN = 0 else { pollN = 2; bg = null } }
                Tool(KIcons.palette, "خلفية") { bgOpen = !bgOpen }
                Tool(KIcons.smile, "رموز") { emoji = !emoji }
                Select(if (feel.isEmpty()) "الشعور" else feel, listOf("" to "الشعور") + FEELINGS.map { it to it }) { feel = it }
                Select(VIS[vis]!!.first, VIS.map { it.key to it.value.first }) { vis = it }
                Row(Modifier.clip(RoundedCornerShape(11.dp)).background(k.card2).clickable { off = !off }.padding(end = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(off, { off = it }, colors = CheckboxDefaults.colors(checkedColor = k.btn, uncheckedColor = k.muted, checkmarkColor = Color.White))
                    Text("إغلاق التعليقات", style = baseText().copy(color = k.muted, fontSize = 12.48.sp))
                }
                Spacer(Modifier.width(8.dp))
                Text("${text.length} / 500", style = baseText().copy(color = k.muted, fontSize = 12.16.sp))
                Row(
                    Modifier.defaultMinSize(minHeight = 42.dp).clip(RoundedCornerShape(13.dp)).background(k.btn.copy(alpha = if (canPublish && !busy) 1f else .5f))
                        .clickable(enabled = canPublish && !busy) { publish() }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    KIcon(KIcons.plus, tint = Color.White)
                    Text("شارك لحظتك", style = baseText().copy(color = Color.White, fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}

@Composable
private fun Tool(icon: Int, label: String, onClick: () -> Unit) {
    val k = LocalK.current
    Row(
        Modifier.clip(RoundedCornerShape(11.dp)).background(k.card2).clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KIcon(icon, tint = k.muted, size = 17.dp)
        Text(label, style = baseText().copy(color = k.muted, fontSize = 12.48.sp, lineHeight = 18.sp))
    }
}

@Composable
private fun Select(current: String, items: List<Pair<String, String>>, onPick: (String) -> Unit) {
    val k = LocalK.current
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(11.dp)
    Box {
        Row(Modifier.clip(shape).background(k.card).border(1.dp, k.line, shape).clickable { open = true }.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(current, style = baseText().copy(fontSize = 12.48.sp, lineHeight = 18.sp))
            Text("▾", style = baseText().copy(color = k.muted, fontSize = 10.sp))
        }
        DropdownMenu(open, { open = false }, containerColor = k.card, shape = RoundedCornerShape(14.dp)) {
            items.forEach { (v, label) -> DropdownMenuItem(text = { Text(label, style = baseText().copy(fontSize = 13.6.sp)) }, onClick = { open = false; onPick(v) }) }
        }
    }
}
