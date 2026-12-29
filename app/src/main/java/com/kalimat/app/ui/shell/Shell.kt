package com.kalimat.app.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.R
import com.kalimat.app.data.ApiException
import com.kalimat.app.ui.common.Badge
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.data.NET_MSG
import com.kalimat.app.ui.home.HomeScreen
import com.kalimat.app.ui.post.PostScreen
import com.kalimat.app.ui.theme.LocalFonts
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import kotlinx.coroutines.delay

@Composable
fun Shell(onLogout: () -> Unit) {
    val k = LocalK.current
    val app = KalimatApp.instance
    val nav = remember { NavState() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    BackHandler(enabled = nav.stack.size > 1) { nav.back() }

    // syncAll(): عند الدخول، ثم كل ٦٠ ثانية والتطبيق ظاهر (الأصل: setInterval 60000 + visibilitychange)
    LaunchedEffect(Unit) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var first = true
            while (true) {
                try { app.repo.syncAll(quiet = !first) }
                catch (x: ApiException) { if (first) ToastBus.show(if (x.net) NET_MSG else x.msg) }
                first = false
                delay(60_000)
            }
        }
    }

    Column(Modifier.fillMaxSize().background(k.bg)) {
        TopBar(nav)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (val r = nav.current) {
                Route.Home -> HomeScreen(nav)
                is Route.Post -> PostScreen(r.id, nav)
                Route.Notifications -> com.kalimat.app.ui.notifs.NotifsScreen(nav)
                Route.Friends -> com.kalimat.app.ui.friends.FriendsScreen(nav)
                Route.Saved -> com.kalimat.app.ui.home.SavedScreen(nav)
                Route.Help -> com.kalimat.app.ui.settings.HelpScreen(nav)
                Route.Settings -> com.kalimat.app.ui.settings.SettingsScreen(nav, onLogout)
                Route.Messages -> com.kalimat.app.ui.messages.MessagesScreen(nav, null)
                is Route.Chat -> androidx.compose.runtime.key(r.id) { com.kalimat.app.ui.messages.MessagesScreen(nav, r.id) }
                Route.Groups -> com.kalimat.app.ui.groups.GroupsScreen(nav)
                is Route.Group -> androidx.compose.runtime.key(r.id) { com.kalimat.app.ui.groups.GroupScreen(r.id, nav) }
                Route.Reels -> com.kalimat.app.ui.reels.ReelsScreen(nav)
                Route.Mod -> com.kalimat.app.ui.mod.ModScreen(nav)
                Route.Explore -> com.kalimat.app.ui.explore.ExploreScreen(nav)
                is Route.Tag -> androidx.compose.runtime.key(r.tag) { com.kalimat.app.ui.explore.ExploreScreen(nav, "#" + r.tag) }
                Route.Profile -> androidx.compose.runtime.key(app.repo.meId) { com.kalimat.app.ui.profile.ProfileScreen(app.repo.meId, nav) }
                is Route.User -> androidx.compose.runtime.key(r.id) { com.kalimat.app.ui.profile.ProfileScreen(r.id, nav) }
                else -> ComingSoon(r, nav, onLogout)
            }
        }
        BottomNav(nav)
    }
    nav.reelStart?.let { id -> com.kalimat.app.ui.reels.ReelViewer(id, nav) { nav.reelStart = null } }
}

@Composable
private fun TopBar(nav: NavState) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val chats by repo.chats.collectAsStateWithLifecycle()
    val chatRead by repo.chatRead.collectAsStateWithLifecycle()
    val blockedT by repo.blocked.collectAsStateWithLifecycle()
    val notifyT by KalimatApp.instance.prefs.notify.collectAsStateWithLifecycle()
    val accT by KalimatApp.instance.session.account.collectAsStateWithLifecycle()
    val modReps by repo.modReports.collectAsStateWithLifecycle()
    val modOpenN = modReps.count { it.status == "open" }
    val unreadChatsN = if (notifyT) chats.entries.filter { it.key !in blockedT }.sumOf { (id, l) -> l.count { it.from != repo.meId && it.at > (chatRead[id] ?: 0L) } } else 0
    Row(
        Modifier.fillMaxWidth()
            .shadow(6.dp)
            .background(Brush.linearGradient(listOf(k.top1, k.top2)))
            .statusBarsPadding()
            .defaultMinSize(minHeight = 58.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { nav.root(Route.Home) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(painterResource(R.drawable.ic_wordmark_white), "كلمات — الرئيسية", Modifier.height(30.dp))
            Text(
                "KALIMAT", Modifier.padding(top = 6.dp),
                style = baseText().copy(fontFamily = LocalFonts.current.manrope, fontWeight = FontWeight.ExtraBold, color = k.gold, fontSize = 9.6.sp, letterSpacing = (9.6f * .24f).sp, lineHeight = 10.sp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconBtn(KIcons.video, "ريلز") { nav.go(Route.Reels) }
            IconBtn(KIcons.search, "بحث") { nav.go(Route.Explore) }
            IconBtn(KIcons.chat, "الرسائل", unreadChatsN) { nav.go(Route.Messages) }
            IconBtn(KIcons.sliders, "الإعدادات") { nav.go(Route.Settings) }
            if (accT?.isMod == true) IconBtn(KIcons.shield, "الإشراف", modOpenN) { nav.go(Route.Mod) }
        }
    }
}

@Composable
private fun IconBtn(icon: Int, desc: String, badge: Int = 0, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0x1FFFFFFF)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        KIcon(icon, tint = Color.White, size = 20.dp)
        if (badge > 0) Badge(badge, Modifier.align(Alignment.TopEnd).offset(x = (-4).dp, y = (-4).dp))
    }
}

@Composable
private fun BottomNav(nav: NavState) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val notifs by repo.notifs.collectAsStateWithLifecycle()
    val fr by repo.fr.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    val notify by KalimatApp.instance.prefs.notify.collectAsStateWithLifecycle()
    val unread = if (notify) notifs.count { !it.read && it.userId !in blocked } else 0
    val reqs = if (notify) fr.entries.count { it.value == "in" && it.key !in blocked } else 0
    val cur = nav.current
    Column(Modifier.fillMaxWidth().background(k.card)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem("الرئيسية", KIcons.home, cur == Route.Home) { nav.root(Route.Home) }
            NavItem("الأصدقاء", KIcons.users, cur == Route.Friends, reqs) { nav.root(Route.Friends) }
            Box(
                Modifier.offset(y = (-22).dp).size(52.dp)
                    .shadow(8.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x7316407C), spotColor = Color(0x7316407C))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(k.blueD, Color(0xFF3C8DE6))))
                    .clickable { nav.fab() },
                contentAlignment = Alignment.Center,
            ) { KIcon(KIcons.plus, tint = Color.White, size = 24.dp) }
            NavItem("الإشعارات", KIcons.bell, cur == Route.Notifications, unread) { nav.root(Route.Notifications) }
            NavItem("ملفي", KIcons.user, cur == Route.Profile) { nav.root(Route.Profile) }
        }
    }
}

@Composable
private fun NavItem(label: String, icon: Int, active: Boolean, badge: Int = 0, onClick: () -> Unit) {
    val k = LocalK.current
    val col = if (active) k.blue else k.muted
    Box(Modifier.widthIn(min = 62.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 4.dp), contentAlignment = Alignment.TopCenter) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
            KIcon(icon, tint = col, size = 20.dp)
            Text(label, style = baseText().copy(color = col, fontSize = 10.56.sp, lineHeight = 16.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal))
        }
        if (badge > 0) Badge(badge, Modifier.align(Alignment.TopEnd).offset(y = (-2).dp))
    }
}

/** شاشات لم تُحوَّل بعد (المراحل القادمة) */
@Composable
private fun ComingSoon(r: Route, nav: NavState, onLogout: () -> Unit) {
    val title = when (r) {
        Route.Explore -> "استكشاف"; Route.Friends -> "الأصدقاء"; Route.Notifications -> "الإشعارات"
        Route.Messages -> "الرسائل"; Route.Saved -> "المحفوظات"; Route.Help -> "المساعدة"
        Route.Profile -> "ملفي"; Route.Settings -> "الإعدادات"; Route.Reels -> "ريلز"; Route.Groups -> "المجموعات"
        is Route.User -> "الملف الشخصي"; is Route.Tag -> "#" + r.tag; else -> ""
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { HeadCard(title) }
        item {
            EmptyBox("قريباً", "هذه الشاشة تُحوَّل في المرحلة القادمة.") {
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KButton("العودة للرئيسية", { nav.root(Route.Home) }, kind = KBtn.Ghost, small = true)
                    if (r == Route.Profile || r == Route.Settings) KButton("تسجيل الخروج", onLogout, kind = KBtn.Out, small = true)
                }
            }
        }
    }
}
