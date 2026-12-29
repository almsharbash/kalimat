package com.kalimat.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText

/** مودال عام: .backdrop + .modal (radius 22) + .mh + .mx */
@Composable
fun KModal(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    val k = LocalK.current
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.padding(16.dp).widthIn(max = 480.dp).fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(k.card)
                    .border(1.dp, k.line, RoundedCornerShape(22.dp)),
            ) {
                Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(title, style = baseText().copy(color = k.blueD, fontSize = 16.8.sp, fontWeight = FontWeight.Bold))
                    Box(Modifier.size(34.dp).clip(CircleShape).background(k.card2).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                        KIcon(KIcons.close, tint = k.ink, size = 18.dp)
                    }
                }
                Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 16.dp)) { content() }
            }
        }
    }
}

@Composable
fun TermsDialog(onClose: () -> Unit) {
    val k = LocalK.current
    val maxH = (LocalConfiguration.current.screenHeightDp * 0.62f).dp
    KModal("الشروط والخصوصية", onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = maxH).verticalScroll(rememberScrollState()).padding(end = 4.dp)) {
            TERMS_TEXT.forEachIndexed { i, (kind, text) ->
                when (kind) {
                    TermsKind.H3 -> Text(text, Modifier.padding(top = if (i == 0) 0.dp else 22.dp, bottom = 4.dp),
                        style = baseText().copy(color = k.blueD, fontSize = 18.7.sp, fontWeight = FontWeight.Bold))
                    TermsKind.H4 -> Text(text, Modifier.padding(top = 16.dp, bottom = 4.dp),
                        style = baseText().copy(color = k.blueD, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                    TermsKind.P -> Text(text, Modifier.padding(vertical = 6.dp),
                        style = baseText().copy(color = k.muted, fontSize = 13.4.sp, lineHeight = 26.8.sp,
                            textDirection = if (text.any { it in 'a'..'z' } && !text.any { it in '\u0600'..'\u06FF' }) TextDirection.Ltr else TextDirection.Content))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
            KButton("فهمت", onClose)
        }
    }
}
