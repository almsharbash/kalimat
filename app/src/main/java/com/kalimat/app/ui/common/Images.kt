package com.kalimat.app.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalimat.app.data.MediaCache
import com.kalimat.app.data.TONES
import com.kalimat.app.data.User
import com.kalimat.app.data.toneOf
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun rememberDataImage(key: String, data: String?): ImageBitmap? {
    val st = produceState<ImageBitmap?>(MediaCache.peek(key), key, data) {
        value = if (data == null) null else MediaCache.peek(key) ?: withContext(Dispatchers.Default) { MediaCache.decode(key, data) }
    }
    return st.value
}

enum class AvSize(val dp: Dp, val radius: Dp, val font: Float) {
    Md(42.dp, 14.dp, 16f), Sm(34.dp, 11.dp, 13.6f), Lg(78.dp, 24.dp, 25.6f), Xl(112.dp, 34.dp, 38.4f)
}

/** .avatar: صورة المستخدم أو لون tone مع الحرف الأول */
@Composable
fun KAvatar(u: User, size: AvSize = AvSize.Md, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size.radius)
    val repo = com.kalimat.app.KalimatApp.instance.repo
    val myTone by repo.myTone.collectAsStateWithLifecycle()
    val tone = if (u.id == repo.meId && myTone != null) myTone!! else toneOf(u.id)
    val img = rememberDataImage("av:${u.id}:${u.avatar?.length}:${u.avatar?.hashCode()}", u.avatar)
    Box(modifier.size(size.dp).clip(shape).background(Color(TONES[tone % TONES.size])), contentAlignment = Alignment.Center) {
        if (img != null) Image(img, u.name, Modifier.size(size.dp), contentScale = ContentScale.Crop)
        else Text(
            u.name.codePoints().findFirst().let { if (it.isPresent) String(Character.toChars(it.asInt)) else "؟" },
            style = baseText().copy(color = Color.White, fontWeight = FontWeight.Bold, fontSize = size.font.sp),
        )
    }
}

/** .vf: شارة الحساب الرسمي */
@Composable
fun VerifiedBadge() {
    Box(Modifier.size(15.dp).clip(RoundedCornerShape(50)).background(LocalK.current.gold), contentAlignment = Alignment.Center) {
        KIcon(KIcons.check, tint = Color(0xFF102A52), size = 10.dp)
    }
}

/** صورة وسائط من الخادم مع مكان محجوز 180dp قبل التحميل (.pimg[data-media]:not(.ld)) */
@Composable
fun MediaImage(kind: String, id: String, modifier: Modifier = Modifier, maxHeight: Dp = 430.dp) {
    val k = LocalK.current
    val bmp by produceState<ImageBitmap?>(MediaCache.peek("$kind:$id"), kind, id) {
        if (value == null) value = runCatching { MediaCache.fetch(kind, id) }.getOrNull()
    }
    val shape = RoundedCornerShape(14.dp)
    val b = bmp
    if (b != null) {
        Image(b, null, modifier.fillMaxWidth().heightIn(max = maxHeight).clip(shape).background(k.card2), contentScale = ContentScale.Crop)
    } else {
        Box(modifier.fillMaxWidth().heightIn(min = 180.dp).clip(shape).background(Color(0x26808080)))
    }
}

/** صورة مربعة مقصوصة (.pgrid img) */
@Composable
fun MediaThumb(kind: String, id: String, modifier: Modifier = Modifier) {
    val bmp by produceState<ImageBitmap?>(MediaCache.peek("$kind:$id"), kind, id) {
        if (value == null) value = runCatching { MediaCache.fetch(kind, id) }.getOrNull()
    }
    val b = bmp
    if (b != null) Image(b, null, modifier, contentScale = ContentScale.Crop) else Box(modifier.background(Color(0x26808080)))
}
