package com.kalimat.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText

/** .card: border 1px line، radius 20، ظل 0 6px 22px rgba(22,64,124,.08) */
@Composable
fun Modifier.kcard(): Modifier {
    val k = LocalK.current
    val shape = RoundedCornerShape(20.dp)
    return this.fillMaxWidth()
        .shadow(4.dp, shape, ambientColor = Color(0x1416407C), spotColor = Color(0x1416407C))
        .clip(shape).background(k.card).border(1.dp, k.line, shape)
}

/** .head: عنوان الصفحة + وصف + محتوى إضافي (مثل شرائح الترتيب) */
@Composable
fun HeadCard(title: String, sub: String? = null, extra: (@Composable () -> Unit)? = null) {
    val k = LocalK.current
    Row(Modifier.kcard().padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f, fill = false)) {
            Text(title, style = baseText().copy(color = k.blueD, fontSize = 19.2.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp))
            if (!sub.isNullOrEmpty()) Text(sub, Modifier.padding(top = 3.dp), style = baseText().copy(color = k.muted, fontSize = 13.12.sp, lineHeight = 20.sp))
        }
        if (extra != null) extra()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Chips(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
}

/** .chip */
@Composable
fun KChip(text: String, on: Boolean, onClick: () -> Unit) {
    val k = LocalK.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.clip(shape).background(if (on) k.btn else k.card)
            .then(if (on) Modifier else Modifier.border(1.dp, k.line, shape))
            .clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 7.dp),
    ) {
        Text(text, style = baseText().copy(color = if (on) Color.White else k.muted, fontSize = 12.8.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal))
    }
}

/** .tabs / .tab */
@Composable
fun KTabs(items: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val k = LocalK.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { (key, label) ->
            val on = key == selected
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier.clip(shape).then(if (on) Modifier.background(k.card).border(1.dp, k.line, shape) else Modifier)
                    .clickable { onSelect(key) }.padding(horizontal = 15.dp, vertical = 9.dp),
            ) {
                Text(label, style = baseText().copy(color = if (on) k.blueD else k.muted, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal))
            }
        }
    }
}

/** .empty */
@Composable
fun EmptyBox(title: String, sub: String, extra: (@Composable () -> Unit)? = null) {
    val k = LocalK.current
    Column(Modifier.kcard().padding(horizontal = 18.dp, vertical = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = baseText().copy(color = k.blueD, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
        if (sub.isNotEmpty()) Text(sub, Modifier.padding(top = 6.dp), style = baseText().copy(color = k.muted, fontSize = 13.6.sp, lineHeight = 24.5.sp, textAlign = TextAlign.Center))
        if (extra != null) extra()
    }
}

/** .badge (ذهبية) */
@Composable
fun Badge(n: Int, modifier: Modifier = Modifier) {
    if (n <= 0) return
    Box(modifier.defaultMin().clip(RoundedCornerShape(9.dp)).background(LocalK.current.gold).padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
        Text(if (n > 99) "99+" else fmt(n), style = baseText().copy(color = Color(0xFF102A52), fontSize = 10.4.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp))
    }
}

private fun Modifier.defaultMin() = this.defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)

/** linear-gradient(<deg>, ...) كما في CSS */
fun Modifier.angleGradient(colors: List<Long>, deg: Int): Modifier = this.drawBehind {
    val rad = Math.toRadians(deg.toDouble())
    val dx = Math.sin(rad).toFloat(); val dy = (-Math.cos(rad)).toFloat()
    val len = Math.abs(size.width * dx) + Math.abs(size.height * dy)
    val c = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
    val d = androidx.compose.ui.geometry.Offset(dx, dy) * (len / 2)
    drawRect(androidx.compose.ui.graphics.Brush.linearGradient(colors.map { Color(it) }, c - d, c + d))
}
