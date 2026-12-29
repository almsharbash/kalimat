package com.kalimat.app.ui.settings

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalimat.app.KalimatApp
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import kotlinx.coroutines.launch

/** viewHelp() */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HelpScreen(nav: NavState) {
    val k = LocalK.current
    val ctx = LocalContext.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    var hq by rememberSaveable { mutableStateOf("") }
    val q = hq.trim()
    fun match(t: String) = q.isEmpty() || t.contains(q)
    val secs = HELP_SECTIONS.map { (t, items) -> t to items.filter { (a, b) -> match(a) || match(b) } }.filter { it.second.isNotEmpty() }
    val open = remember { androidx.compose.runtime.mutableStateListOf<String>() }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { HeadCard("المساعدة", "إجابات سريعة عن استخدام كلمات") }
        item {
            val shape = RoundedCornerShape(14.dp)
            Row(Modifier.fillMaxWidth().clip(shape).background(k.card).border(1.dp, k.line, shape).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KIcon(KIcons.search, tint = k.muted)
                Box(Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.CenterStart) {
                    if (hq.isEmpty()) Text("ابحث في المساعدة…", style = baseText().copy(color = k.muted))
                    BasicTextField(hq, { hq = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = baseText(), cursorBrush = SolidColor(k.blue))
                }
            }
        }
        if (secs.isEmpty()) item { EmptyBox("لا نتائج", "جرّب كلمة أخرى، أو راسل فريق كلمات.") }
        secs.forEach { (title, items) ->
            item(key = "s$title") {
                Column(Modifier.kcard().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(title, Modifier.padding(bottom = 6.dp), style = baseText().copy(color = k.blueD, fontSize = 15.2.sp, fontWeight = FontWeight.Bold))
                    items.forEachIndexed { i, (a, b) ->
                        val key = title + a
                        val isOpen = q.isNotEmpty() || key in open
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
                        Column(Modifier.fillMaxWidth().clickable { if (key in open) open.remove(key) else open.add(key) }.padding(vertical = 10.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(a, Modifier.weight(1f), style = baseText().copy(fontWeight = FontWeight.SemiBold))
                                Text(if (isOpen) "▴" else "▾", style = baseText().copy(color = k.muted))
                            }
                            if (isOpen) Text(b, Modifier.padding(top = 6.dp), style = baseText().copy(color = k.muted, fontSize = 14.sp, lineHeight = 25.sp))
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.kcard().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("لم تجد ما تبحث عنه؟", style = baseText().copy(color = k.blueD, fontSize = 15.2.sp, fontWeight = FontWeight.Bold))
                Text("راسل «فريق كلمات» وسنرد عليك بما نستطيع.", Modifier.padding(top = 6.dp, bottom = 10.dp), style = baseText().copy(color = k.muted))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KButton("مراسلة فريق كلمات", {
                        scope.launch {
                            try { repo.openOfficial()?.let { nav.go(Route.User(it)) } ?: ToastBus.show("تعذّر الوصول إلى الحساب الرسمي، تحقق من الاتصال") }
                            catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; ToastBus.show("تعذّر الوصول إلى الحساب الرسمي، تحقق من الاتصال") }
                        }
                    })
                    KButton("راسلنا بالبريد", { runCatching { ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:kalimat2026go@gmail.com"))) } }, kind = KBtn.Out)
                }
                Text("أو عبر البريد: kalimat2026go@gmail.com", Modifier.padding(top = 10.dp), style = baseText().copy(color = k.blue, fontSize = 12.16.sp, textDirection = TextDirection.Ltr))
            }
        }
    }
}
