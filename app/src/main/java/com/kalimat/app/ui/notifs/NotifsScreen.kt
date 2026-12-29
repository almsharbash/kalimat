package com.kalimat.app.ui.notifs

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.Ann
import com.kalimat.app.data.Notif
import com.kalimat.app.data.User
import com.kalimat.app.ui.common.AvSize
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KAvatar
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.KModal
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.ago
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.count
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.post.ConfirmDialog
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import kotlinx.coroutines.launch

val NOTIF_TXT = mapOf(
    "clike" to "أعجبه تعليقك", "follow" to "بدأ بمتابعتك", "react" to "تفاعل مع منشورك", "comment" to "علّق على منشورك",
    "reply" to "ردّ على تعليقك", "repost" to "أعاد نشر منشورك", "mention" to "أشار إليك", "friend_req" to "أرسل لك طلب صداقة", "friend_ok" to "قبل طلب صداقتك",
)
val NGROUP = mapOf("react" to "likes", "clike" to "likes", "repost" to "likes", "comment" to "comments", "reply" to "comments", "follow" to "friends", "friend_req" to "friends", "friend_ok" to "friends", "mention" to "mentions")
private val GROUP_LABEL = mapOf("likes" to "الإعجابات والتفاعلات", "comments" to "التعليقات والردود", "friends" to "المتابعة والصداقة", "mentions" to "الإشارات")

fun openLink(ctx: android.content.Context, nav: NavState, link: String) {
    val l = link.trim()
    when {
        l.startsWith("#/post/") -> nav.go(Route.Post(Uri.decode(l.removePrefix("#/post/"))))
        l.startsWith("#/user/") -> nav.go(Route.User(Uri.decode(l.removePrefix("#/user/"))))
        l.startsWith("#/friends") -> nav.root(Route.Friends)
        l.startsWith("#/explore") -> nav.go(Route.Explore)
        l.startsWith("#/notifications") -> nav.root(Route.Notifications)
        l.startsWith("#/") -> nav.root(Route.Home)
        l.startsWith("http") -> runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(l))) }
    }
}

/** annCard(a, closable) */
@Composable
fun AnnCard(a: Ann, closable: Boolean, nav: NavState, onClose: () -> Unit = {}) {
    val k = LocalK.current
    val ctx = LocalContext.current
    Column(Modifier.kcard().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(k.card2), contentAlignment = Alignment.Center) { KIcon(KIcons.bell, tint = k.blue, size = 18.dp) }
            Text(a.title, style = baseText().copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f, fill = false))
            Text("فريق كلمات", style = baseText().copy(color = k.muted, fontSize = 12.sp))
        }
        Text(a.text, style = baseText().copy(fontSize = 14.4.sp, lineHeight = 26.sp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!a.link.isNullOrBlank()) KButton("افتح", { openLink(ctx, nav, a.link) }, small = true)
            if (closable) KButton("حسنًا", onClose, kind = KBtn.Ghost, small = true)
        }
    }
}

/** viewNotifs() */
@Composable
fun NotifsScreen(nav: NavState) {
    val k = LocalK.current
    val app = KalimatApp.instance
    val repo = app.repo
    val scope = rememberCoroutineScope()
    val notifs by repo.notifs.collectAsStateWithLifecycle()
    val users by repo.users.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    val anns by repo.announce.collectAsStateWithLifecycle()
    val account by app.session.account.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf<Notif?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    val ctx = LocalContext.current

    LaunchedEffect(Unit) { runCatching { repo.syncNotifs() } }

    val list = notifs.filter { it.userId !in blocked }.sortedByDescending { it.at }
    val unread = notifs.count { !it.read }
    fun run(b: suspend () -> Unit) { scope.launch { try { b() } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item(key = "head") {
            HeadCard(
                "الإشعارات",
                if (unread > 0) count(unread, listOf("إشعار جديد", "إشعاران جديدان", "إشعارات جديدة", "إشعارًا جديدًا"), "") else "لا جديد حالياً",
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    KButton("تحديد الكل كمقروء", { run { repo.markRead(null) } }, kind = KBtn.Ghost, small = true, enabled = unread > 0, icon = KIcons.check)
                    if (notifs.isNotEmpty()) KButton("حذف الكل", { confirmClear = true }, kind = KBtn.Ghost, small = true, icon = KIcons.trash)
                }
            }
        }
        anns.forEachIndexed { i, a -> item(key = "ann$i") { AnnCard(a, false, nav) } }
        if (list.isEmpty()) item(key = "empty") { EmptyBox("لا توجد إشعارات", "ستظهر هنا المتابعات والتفاعلات.") }
        else item(key = "list") {
            Column(Modifier.kcard()) {
                list.forEachIndexed { i, n ->
                    val u = users[n.userId] ?: User(n.userId, "عضو", n.userId)
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
                    Box(Modifier.fillMaxWidth().background(if (n.read) androidx.compose.ui.graphics.Color.Transparent else k.soft)) {
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                if (!n.read) scope.launch { repo.markRead(listOf(n.id)) }
                                when {
                                    n.postId != null -> nav.go(Route.Post(n.postId))
                                    n.type == "friend_req" -> nav.root(Route.Friends)
                                    else -> nav.go(Route.User(n.userId))
                                }
                            }.padding(start = 16.dp, end = 52.dp, top = 13.dp, bottom = 13.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            KAvatar(u, AvSize.Sm)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(u.name) }; append(" " + (NOTIF_TXT[n.type] ?: "تفاعل معك")) },
                                    style = baseText().copy(fontSize = 14.08.sp, lineHeight = 22.sp),
                                )
                                Text(ago(n.at), style = baseText().copy(color = k.muted, fontSize = 11.52.sp, lineHeight = 17.sp))
                            }
                            if (!n.read) Box(Modifier.size(9.dp).clip(CircleShape).background(k.gold))
                        }
                        Box(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(36.dp).clip(RoundedCornerShape(11.dp)).clickable { menu = n }, contentAlignment = Alignment.Center) {
                            KIcon(KIcons.dots, tint = k.muted, size = 18.dp)
                        }
                    }
                }
            }
        }
    }

    menu?.let { n ->
        val u = users[n.userId] ?: User(n.userId, "عضو", n.userId)
        val grp = NGROUP[n.type]
        val off = grp != null && account?.notifOff?.contains(grp) == true
        KModal("خيارات الإشعار", { menu = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(u.name) }; append(" " + (NOTIF_TXT[n.type] ?: "")) }, Modifier.padding(start = 4.dp, bottom = 8.dp), style = baseText().copy(color = k.muted, fontSize = 13.sp))
                if (!n.read) NOpt(KIcons.check, "تحديد كمقروء", null) { menu = null; run { repo.markRead(listOf(n.id)) } }
                NOpt(KIcons.trash, "حذف هذا الإشعار", null) { menu = null; run { repo.deleteNotif(n.id); ToastBus.show("حُذف الإشعار") } }
                if (grp != null) NOpt(
                    KIcons.mute, (if (off) "تشغيل" else "إيقاف") + " إشعارات " + GROUP_LABEL[grp],
                    if (off) "ستصلك هذه الإشعارات من جديد." else "لن تصلك إشعارات جديدة من هذا النوع.",
                ) {
                    menu = null
                    run { val nowOff = repo.toggleNotifGroup(grp); ToastBus.show(if (nowOff) "أُوقفت إشعارات هذا النوع" else "عادت إشعارات هذا النوع") }
                }
            }
        }
    }
    if (confirmClear) ConfirmDialog("حذف كل الإشعارات؟", "حذف الكل", { confirmClear = false; run { repo.clearNotifs() } }, { confirmClear = false })
}

@Composable
private fun NOpt(icon: Int, label: String, small: String?, onClick: () -> Unit) {
    val k = LocalK.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        KIcon(icon, tint = k.ink, size = 22.dp)
        Column {
            Text(label, style = baseText())
            if (small != null) Text(small, style = baseText().copy(color = k.muted, fontSize = 12.sp, lineHeight = 18.sp))
        }
    }
}
