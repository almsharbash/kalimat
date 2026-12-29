package com.kalimat.app.ui.common

import android.media.MediaPlayer
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalimat.app.data.MediaCache
import com.kalimat.app.ui.theme.baseText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private fun mmss(s: Int) = (s / 60).toString().map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("") + ":" +
    (s % 60).toString().padStart(2, '0').map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")

/** مشغّل صوت بسيط (زر تشغيل + شريط تقدّم + المدة) للرسائل والتعليقات الصوتية */
@Composable
fun AudioPlayer(kind: String, id: String, dur: Int, fg: Color, track: Color, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var mp by remember { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var loading by remember { mutableStateOf(false) }

    DisposableEffect(Unit) { onDispose { runCatching { mp?.release() }; mp = null } }
    LaunchedEffect(playing) {
        while (playing) {
            val p = mp
            if (p != null && p.duration > 0) progress = p.currentPosition.toFloat() / p.duration
            delay(200)
        }
    }

    fun toggle() {
        val cur = mp
        if (cur != null) {
            if (playing) { cur.pause(); playing = false } else { cur.start(); playing = true }
            return
        }
        if (loading) return
        loading = true
        scope.launch {
            try {
                val data = MediaCache.fetchRaw(kind, id) ?: run { ToastBus.show("تعذّر تحميل المقطع."); return@launch }
                val f = withContext(Dispatchers.IO) {
                    val ext = Regex("^data:audio/([a-z0-9]+)").find(data)?.groupValues?.get(1)?.let { if (it == "mp4") "m4a" else it } ?: "m4a"
                    File(ctx.cacheDir, "play_${kind}_${id.hashCode()}.$ext").also { it.writeBytes(Base64.decode(data.substring(data.indexOf(',') + 1), Base64.DEFAULT)) }
                }
                val p = MediaPlayer()
                p.setDataSource(f.absolutePath); p.prepare()
                p.setOnCompletionListener { playing = false; progress = 0f; it.seekTo(0) }
                mp = p; p.start(); playing = true
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                ToastBus.show("تعذّر تشغيل المقطع.")
            } finally { loading = false }
        }
    }

    Row(modifier.height(36.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(fg.copy(alpha = .18f)).clickable { toggle() }, contentAlignment = Alignment.Center) {
            if (playing) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(2) { Box(Modifier.width(3.dp).height(11.dp).background(fg)) } }
            else KIcon(KIcons.play, tint = fg, size = 16.dp)
        }
        Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(track)) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(fg))
        }
        Text(mmss(if (dur > 0) dur else 0), style = baseText().copy(color = fg, fontSize = 11.sp))
    }
}
