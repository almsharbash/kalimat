package com.kalimat.app.ui.friends

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.User
import com.kalimat.app.ui.common.AvSize
import com.kalimat.app.ui.common.Chips
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.FriendButton
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KAvatar
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KChip
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.SideCard
import com.kalimat.app.ui.common.VerifiedBadge
import com.kalimat.app.ui.common.count
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText

@Composable
private fun FRow(u: User, first: Boolean, nav: NavState, extra: @Composable () -> Unit) {
    val k = LocalK.current
    Column {
        if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
        Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.weight(1f).clickable { nav.go(Route.User(u.id)) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KAvatar(u, AvSize.Sm)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(u.name, style = baseText().copy(fontSize = 14.4.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp), maxLines = 1)
                        if (u.verified) { Spacer(Modifier.width(4.dp)); VerifiedBadge() }
                    }
                    Text("@${u.handle}", style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 16.sp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { extra() }
        }
    }
}

/** viewFriends() */
@Composable
fun FriendsScreen(nav: NavState) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val users by repo.users.collectAsStateWithLifecycle()
    val fr by repo.fr.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf("sug") }
    var gone by remember { mutableStateOf(repo.pykGone()) }
    LaunchedEffect(Unit) { runCatching { repo.syncFriends() } }

    val me = repo.meId
    val inc = users.values.filter { fr[it.id] == "in" && it.id !in blocked }
    val out = users.values.filter { fr[it.id] == "out" && it.id !in blocked }
    val fl = users.values.filter { fr[it.id] == "friends" && it.id !in blocked }.sortedBy { it.name }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item(key = "head") {
            HeadCard("الأصدقاء", if (inc.isNotEmpty()) count(inc.size, listOf("طلب صداقة جديد", "طلبان جديدان", "طلبات جديدة", "طلباً جديداً"), "") else "تواصل مع من تعرفهم") {
                Chips { KChip("الاقتراحات", tab == "sug") { tab = "sug" }; KChip("أصدقاؤك (${fmt(fl.size)})", tab == "all") { tab = "all" } }
            }
        }
        item(key = "groups") {
            Row(Modifier.kcard().clickable { nav.go(Route.Groups) }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(k.blue, Color(0xFF3B82D6)))), contentAlignment = Alignment.Center) { KIcon(KIcons.flag, tint = Color.White, size = 22.dp) }
                Column {
                    Text("المجموعات", style = baseText().copy(fontWeight = FontWeight.Bold))
                    Text("انضم إلى مجتمعات صغيرة أو أنشئ مجموعتك", style = baseText().copy(color = k.muted, fontSize = 12.sp, lineHeight = 18.sp))
                }
            }
        }
        if (inc.isNotEmpty()) item(key = "inc") { SideCard("طلبات الصداقة") { inc.forEachIndexed { i, u -> FRow(u, i == 0, nav) { FriendButton(u) } } } }
        if (tab == "all") item(key = "all") {
            SideCard("أصدقاؤك") {
                if (fl.isEmpty()) Text("لا أصدقاء بعد. ابدأ من «الاقتراحات».", style = baseText().copy(color = k.muted))
                fl.forEachIndexed { i, u -> FRow(u, i == 0, nav) { KButton("رسالة", { nav.go(Route.Chat(u.id)) }, kind = KBtn.Ghost, small = true, icon = KIcons.chat) } }
            }
        } else {
            val sug = users.values.filter { it.id != me && it.id !in fr && it.id !in blocked && it.id !in gone }
            item(key = "sug") {
                SideCard("أشخاص قد تعرفهم") {
                    if (sug.isEmpty()) Text("لا اقتراحات الآن. شارك رابط كلمات مع أصدقائك لينضموا.", style = baseText().copy(color = k.muted))
                    sug.forEachIndexed { i, u -> FRow(u, i == 0, nav) { FriendButton(u); if (!u.verified) KButton("إزالة", { repo.pykDel(u.id); gone = repo.pykGone() }, kind = KBtn.Out, small = true) } }
                }
            }
            if (out.isNotEmpty()) item(key = "out") { SideCard("طلبات أرسلتها") { out.forEachIndexed { i, u -> FRow(u, i == 0, nav) { FriendButton(u) } } } }
        }
    }
}
