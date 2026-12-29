package com.kalimat.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.User
import com.kalimat.app.ui.post.ConfirmDialog
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import kotlinx.coroutines.launch

/** .card.side: h2 + محتوى */
@Composable
fun SideCard(title: String?, content: @Composable () -> Unit) {
    val k = LocalK.current
    Column(Modifier.kcard().padding(15.dp)) {
        if (title != null) Text(title, Modifier.padding(bottom = 8.dp), style = baseText().copy(color = k.blueD, fontSize = 15.2.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp))
        content()
    }
}

/** friendBtn(u) / followBtn(u) */
@Composable
fun FriendButton(u: User, small: Boolean = true, modifier: Modifier = Modifier) {
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val fr by repo.fr.collectAsStateWithLifecycle()
    val followed by repo.followed.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    fun act(a: String) { scope.launch { try { repo.friendAction(u, a) } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }
    val st = fr[u.id].orEmpty()
    if (u.verified && u.id != repo.meId) {
        val f = u.id in followed
        KButton(if (f) "تتابعه" else "تابع", {
            scope.launch { try { repo.follow(u.handle, u.id, f) } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } }
        }, modifier, kind = if (f) KBtn.Out else KBtn.Primary, small = small)
        return
    }
    when (st) {
        "friends" -> KButton("✓ أصدقاء", { confirm = true }, modifier, kind = KBtn.Out, small = small)
        "out" -> KButton("إلغاء الطلب", { act("fr-cancel") }, modifier, kind = KBtn.Out, small = small)
        "in" -> Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            KButton("قبول", { act("fr-accept") }, small = small)
            KButton("رفض", { act("fr-decline") }, kind = KBtn.Out, small = small)
        }
        else -> KButton("+ إضافة صديق", { act("fr-add") }, modifier, small = small)
    }
    if (confirm) ConfirmDialog("إزالة ${u.name} من أصدقائك؟", "إزالة", { confirm = false; act("fr-remove") }, { confirm = false })
}

/** personRow(u) */
@Composable
fun PersonRow(u: User, first: Boolean, onOpen: (String) -> Unit, extra: (@Composable () -> Unit)? = null) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val stats by repo.stats.collectAsStateWithLifecycle()
    Column {
        if (!first) Spacer(Modifier.fillMaxWidth().height(1.dp).background(k.line))
        Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.weight(1f).clickable { onOpen(u.id) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KAvatar(u, AvSize.Sm)
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(u.name, style = baseText().copy(fontSize = 14.4.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (u.verified) { Spacer(Modifier.width(4.dp)); VerifiedBadge() }
                    }
                    Text(
                        "@${u.handle} · " + count(stats[u.id]?.followers ?: 0, listOf("متابع واحد", "متابعان", "متابعين", "متابعًا"), "بلا متابعين"),
                        style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 16.sp),
                    )
                }
            }
            if (extra != null) extra() else if (u.id != repo.meId) FriendButton(u)
        }
    }
}
