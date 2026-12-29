package com.kalimat.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalimat.app.ui.theme.baseText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow

/** يعادل toast(msg) في النسخة الأصلية (٢٫٦ ثانية). */
object ToastBus {
    val events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    fun show(msg: String) { events.tryEmit(msg) }
}

@Composable
fun ToastHost(modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    var msg by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { ToastBus.events.collect { msg = it; tick++ } }
    LaunchedEffect(tick) { if (msg != null) { delay(2600); msg = null } }
    Box(modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
        msg?.let {
            Text(
                it,
                modifier = Modifier_toast(),
                style = baseText().copy(color = Color.White, fontSize = 13.6.sp, lineHeight = 21.sp, textAlign = TextAlign.Center),
            )
        }
    }
}

@Composable
private fun Modifier_toast() = androidx.compose.ui.Modifier
    .padding(bottom = 84.dp)
    .widthIn(max = 340.dp)
    .shadow(6.dp, RoundedCornerShape(13.dp))
    .background(Color(0xFF0F2D5C), RoundedCornerShape(13.dp))
    .padding(horizontal = 18.dp, vertical = 11.dp)
