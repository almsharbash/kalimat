package com.kalimat.app.ui.profile

import android.content.Intent
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.COVERS
import com.kalimat.app.data.MediaCache
import com.kalimat.app.data.User
import com.kalimat.app.data.VIS
import com.kalimat.app.data.WEB_BASE
import com.kalimat.app.data.toneOf
import com.kalimat.app.ui.common.AvSize
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.FriendButton
import com.kalimat.app.ui.common.KAvatar
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KChip
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.KTabs
import com.kalimat.app.ui.common.MediaThumb
import com.kalimat.app.ui.common.PersonRow
import com.kalimat.app.ui.common.SideCard
import com.kalimat.app.ui.common.VerifiedBadge
import com.kalimat.app.ui.common.angleGradient
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.common.rememberDataImage
import com.kalimat.app.ui.common.rememberImagePicker
import com.kalimat.app.ui.post.PostCard
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun Modifier.negTop(d: Dp) = this.layout { m, c ->
    val p = m.measure(c)
    val n = d.roundToPx()
    layout(p.width, maxOf(0, p.height - n)) { p.place(0, -n) }
}

private fun arDate(fmtStr: String, t: Long): String =
    SimpleDateFormat(fmtStr, Locale("ar")).format(Date(t)).map { if (it in '0'..'9') '\u0660' + (it - '0') else it }.joinToString("")

/** viewProfile(id) */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(id: String, nav: NavState) {
    val k = LocalK.current
    val ctx = LocalContext.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val users by repo.users.collectAsStateWithLifecycle()
    val posts by repo.posts.collectAsStateWithLifecycle()
    val stats by repo.stats.collectAsStateWithLifecycle()
    val fr by repo.fr.collectAsStateWithLifecycle()
    val followed by repo.followed.collectAsStateWithLifecycle()
    val hidden by repo.hidden.collectAsStateWithLifecycle()
    val about by repo.about.collectAsStateWithLifecycle()
    var ptab by rememberSaveable(id) { mutableStateOf("posts") }
    var shown by rememberSaveable(id) { mutableStateOf(10) }
    var pq by rememberSaveable(id) { mutableStateOf("") }
    var dEdit by remember { mutableStateOf(false) }
    var dDetails by remember { mutableStateOf(false) }
    var dBlock by remember { mutableStateOf(false) }
    val muted by repo.muted.collectAsStateWithLifecycle()
    var lightbox by remember { mutableStateOf<Pair<String, String>?>(null) } // (النوع، المفتاح)

    val u = users[id]
    val mine = id == repo.meId
    LaunchedEffect(id, u?.handle) { u?.handle?.let { runCatching { repo.syncProfile(it) } } }

    fun push(f: kotlinx.serialization.json.JsonObject) { scope.launch { try { repo.pushProfile(f); com.kalimat.app.ui.common.ToastBus.show("تم حفظ الملف الشخصي") } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }
    val quickAvatar = rememberImagePicker("الصورة الشخصية", 512) { d -> push(buildJsonObject { put("avatar", JsonPrimitive(d)) }) }
    val quickCover = rememberImagePicker("صورة الغلاف", 1280) { d -> push(buildJsonObject { put("cover", JsonPrimitive(d)) }) }

    if (u == null) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(10.dp, 12.dp)) { item { EmptyBox("الحساب غير موجود", "ربما حُذف أو أن الرابط غير صحيح.") } }
        return
    }
    val own = remember(posts, hidden, followed, id) { posts.filter { it.authorId == id && (mine || repo.canSee(it)) } }
    val st = stats[id]
    val first = u.name.split(" ").firstOrNull().orEmpty()
    val myAbout = if (mine) about else null

    // صفوف التفاصيل (aboutList)
    data class ARow(val icon: Int, val label: String, val value: String)
    val rows = buildList {
        if (u.work.isNotEmpty()) add(ARow(KIcons.briefcase, "العمل", u.work))
        if (myAbout != null && myAbout.education.isNotEmpty()) add(ARow(KIcons.cap, "الدراسة", myAbout.education))
        if (u.city.isNotEmpty()) add(ARow(KIcons.mappin, "يقيم في", u.city))
        if (myAbout != null && myAbout.hometown.isNotEmpty()) add(ARow(KIcons.home, "من", myAbout.hometown))
        if (myAbout != null && myAbout.relation.isNotEmpty()) add(ARow(KIcons.heart, "الحالة الاجتماعية", myAbout.relation))
        if (myAbout != null && myAbout.gender.isNotEmpty()) add(ARow(KIcons.user, "الجنس", myAbout.gender))
        if (myAbout != null && myAbout.birthday.isNotEmpty()) runCatching {
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(myAbout.birthday)!!
            add(ARow(KIcons.cake, "تاريخ الميلاد", arDate("d MMMM yyyy", d.time)))
        }
        if (myAbout != null && myAbout.website.isNotEmpty()) add(ARow(KIcons.link, "الموقع", myAbout.website))
        if (myAbout != null && myAbout.showEmail) add(ARow(KIcons.mail, "البريد", KalimatApp.instance.session.account.value?.email.orEmpty()))
        if (u.joined > 0) add(ARow(KIcons.clock, "انضم إلى كلمات", arDate("MMMM yyyy", u.joined)))
    }

    val tabs = buildList {
        add("posts" to "المنشورات"); add("about" to "نبذة"); add("photos" to "الصور"); add("reels" to "ريلز")
        if (!u.verified) add("people" to "الأصدقاء")
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        // ---------- بطاقة الملف ----------
        item(key = "pcard") {
            Column(Modifier.kcard().padding(bottom = 16.dp)) {
                val coverImg = rememberDataImage("cv:${u.id}:${u.cover?.hashCode()}", u.cover)
                Box(Modifier.fillMaxWidth().height(190.dp).angleGradient(COVERS[(u.coverI ?: (toneOf(u.id) % COVERS.size)) % COVERS.size], 120)) {
                    if (coverImg != null) Image(coverImg, null, Modifier.fillMaxSize().clickable { lightbox = "cover" to u.id }, contentScale = ContentScale.Crop)
                    if (mine) Row(
                        Modifier.align(Alignment.BottomEnd).padding(10.dp).clip(RoundedCornerShape(11.dp)).background(Color(0x8C000000)).clickable(onClick = quickCover).padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) { KIcon(KIcons.camera, tint = Color.White, size = 17.dp); Text("تعديل الغلاف", style = baseText().copy(color = Color.White, fontSize = 12.5.sp)) }
                }
                Row(Modifier.padding(horizontal = 18.dp).negTop(56.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(112.dp)) {
                        val sh = RoundedCornerShape(34.dp)
                        Box(Modifier.size(112.dp).clickable(enabled = u.avatar != null) { lightbox = "avatar" to u.id }) { KAvatar(u, AvSize.Xl) }
                        Box(Modifier.size(112.dp).border(5.dp, k.card, sh))
                        if (mine) Box(
                            Modifier.align(Alignment.BottomEnd).padding(4.dp).size(34.dp).clip(CircleShape).background(k.btn).border(3.dp, k.card, CircleShape).clickable(onClick = quickAvatar),
                            contentAlignment = Alignment.Center,
                        ) { KIcon(KIcons.camera, tint = Color.White, size = 16.dp) }
                    }
                    Text("@${u.handle}", Modifier.padding(bottom = 8.dp), style = baseText().copy(color = k.muted, fontSize = 11.84.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif))
                }
                Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(u.name, style = baseText().copy(color = k.blueD, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp))
                    if (u.verified) VerifiedBadge()
                }
                if (u.verified || u.founder) Row(
                    Modifier.padding(start = 18.dp, top = 2.dp, bottom = 4.dp).clip(RoundedCornerShape(50)).background(Color(0xFFF6E7BD)).padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    KIcon(KIcons.check, tint = Color(0xFF8A6410), size = 13.dp)
                    Text(if (u.verified) "الحساب الرسمي لكلمات" else "عضو مؤسس", style = baseText().copy(color = Color(0xFF8A6410), fontSize = 11.84.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp))
                }
                val bioText = if (u.bio.isNotEmpty()) u.bio else if (mine) "أضف نبذة عنك من «تعديل الملف»." else ""
                if (bioText.isNotEmpty()) Text(bioText, Modifier.padding(horizontal = 18.dp, vertical = 6.dp), style = baseText().copy(color = k.muted, fontSize = 14.4.sp, lineHeight = 26.sp))
                Row(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    Stat(fmt(maxOf(own.size, st?.posts ?: 0)), "منشور", null)
                    if (u.verified) Stat(fmt(st?.followers ?: 0), "متابع", null)
                    else Stat(fmt(if (mine) fr.values.count { it == "friends" } else st?.friends ?: 0), "صديق") { ptab = "people" }
                }
                FlowRow(Modifier.padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mine) {
                        KButton("تعديل الملف", { dEdit = true }, icon = KIcons.edit)
                        KButton("تعديل التفاصيل", { dDetails = true }, kind = KBtn.Ghost, icon = KIcons.briefcase)
                    } else {
                        FriendButton(u, small = false)
                        KButton("رسالة", { repo.markChatOpen(u.id); nav.go(Route.Chat(u.id)) }, kind = KBtn.Ghost, icon = KIcons.chat)
                        if (!u.verified) {
                            val isMuted = id in muted
                            KButton(if (isMuted) "إلغاء الكتم" else "كتم", { repo.toggleMute(id); com.kalimat.app.ui.common.ToastBus.show(if (isMuted) "أُلغي الكتم" else "تم الكتم") }, kind = KBtn.Out, icon = KIcons.mute)
                            KButton("حظر", { dBlock = true }, kind = KBtn.Out, icon = KIcons.ban)
                        }
                    }
                    KButton("مشاركة", {
                        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, WEB_BASE + "#/user/" + java.net.URLEncoder.encode(u.id, "UTF-8"))
                        ctx.startActivity(Intent.createChooser(i, u.name))
                    }, kind = KBtn.Out, icon = KIcons.share)
                }
            }
        }
        item(key = "tabs") { KTabs(tabs, ptab) { ptab = it; shown = 10 } }

        when (ptab) {
            "posts" -> {
                if (mine) {
                    val todo = buildList {
                        if (u.avatar == null) add("أضف صورة شخصية" to { quickAvatar() })
                        if (u.cover == null) add("أضف صورة غلاف" to { quickCover() })
                        if (u.bio.isEmpty()) add("اكتب نبذة عنك" to { dEdit = true })
                        if (u.work.isEmpty() && (myAbout?.education ?: "").isEmpty()) add("أضف عملك أو دراستك" to { dDetails = true })
                        if (u.city.isEmpty()) add("أضف مدينتك" to { dDetails = true })
                        if ((myAbout?.relation ?: "").isEmpty()) add("أضف حالتك الاجتماعية" to { dDetails = true })
                    }
                    val pct = Math.round((6 - todo.size) * 100f / 6)
                    if (pct < 100) item(key = "comp") {
                        Column(Modifier.kcard().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("اكتمال ملفك الشخصي", style = baseText().copy(color = k.blueD, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                                Text(fmt(pct) + "٪", style = baseText().copy(color = k.muted, fontSize = 12.sp))
                            }
                            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(k.line)) {
                                Box(Modifier.fillMaxWidth(pct / 100f).fillMaxHeight().angleGradient(listOf(0xFF3C8DE6, 0xFFF4B942), 90))
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { todo.forEach { (l, a) -> KChip(l, false, a) } }
                        }
                    }
                }
                item(key = "intro") {
                    SideCard("التفاصيل") {
                        if (u.bio.isNotEmpty()) Text(u.bio, Modifier.padding(bottom = 6.dp), style = baseText().copy(fontSize = 14.4.sp, lineHeight = 27.sp))
                        rows.take(4).forEachIndexed { i, r -> AboutRow(r.icon, r.label, r.value, i == 0) }
                        if (rows.isEmpty() && mine) Text("أضف تفاصيلك ليتعرّف عليك الآخرون.", style = baseText().copy(color = k.muted, fontSize = 13.4.sp))
                        Box(Modifier.padding(top = 8.dp)) {
                            if (mine) KButton("تعديل التفاصيل", { dDetails = true }, kind = KBtn.Ghost, small = true, icon = KIcons.edit)
                            else KButton("عرض كل التفاصيل", { ptab = "about" }, kind = KBtn.Ghost, small = true)
                        }
                    }
                }
                if (mine) item(key = "prompt") {
                    Row(Modifier.kcard().clickable { nav.fab() }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KAvatar(u, AvSize.Sm)
                        Text("شارك أفكارك يا $first...", style = baseText().copy(color = k.muted))
                    }
                }
                val list = own.sortedByDescending { it.createdAt }
                if (list.isEmpty()) item(key = "noposts") {
                    EmptyBox(if (mine) "لم تشارك لحظة بعد" else "لا توجد منشورات", if (mine) "اكتب أول حكاية لك من الصفحة الرئيسية." else "لم ينشر هذا العضو شيئاً بعد.")
                } else {
                    items(list.take(shown), key = { "pp" + it.id }) { PostCard(it, nav) }
                    if (list.size > shown) item(key = "pmore") { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { KButton("عرض المزيد (${fmt(list.size - shown)})", { shown += 10 }, kind = KBtn.Ghost) } }
                }
            }
            "about" -> item(key = "about") {
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    SideCard("نبذة") { Text(u.bio.ifEmpty { "لا توجد نبذة." }, style = baseText().copy(color = if (u.bio.isEmpty()) k.muted else k.ink, fontSize = 14.4.sp, lineHeight = 27.sp)) }
                    SideCard("التفاصيل") {
                        rows.forEachIndexed { i, r -> AboutRow(r.icon, r.label, r.value, i == 0) }
                        if (mine) {
                            Text("تظهر هذه التفاصيل لـ: " + VIS[about.detailsVis]!!.first, Modifier.padding(top = 6.dp), style = baseText().copy(color = k.muted, fontSize = 13.4.sp))
                            Box(Modifier.padding(top = 8.dp)) { KButton("تعديل التفاصيل", { dDetails = true }, kind = KBtn.Ghost, small = true, icon = KIcons.edit) }
                        }
                    }
                }
            }
            "photos" -> item(key = "photos") {
                val imgs = own.filter { it.hasImg && !it.vid }
                val cells = buildList<Triple<String, String, String?>> {
                    if (u.avatar != null) add(Triple("avatar", u.id, "الصورة الشخصية"))
                    if (u.cover != null) add(Triple("cover", u.id, "الغلاف"))
                    imgs.forEach { add(Triple("post", it.id, null)) }
                }
                SideCard("الصور (${fmt(cells.size)})") {
                    if (cells.isEmpty()) Text("لا توجد صور بعد.", style = baseText().copy(color = k.muted, fontSize = 13.4.sp))
                    cells.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { (kind, key, label) ->
                                Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(k.card2).clickable { lightbox = kind to key }) {
                                    when (kind) {
                                        "post" -> MediaThumb("post", key, Modifier.fillMaxSize())
                                        else -> {
                                            val d = if (kind == "avatar") u.avatar else u.cover
                                            val bm = rememberDataImage("th:$kind:$key:${d?.hashCode()}", d)
                                            if (bm != null) Image(bm, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                        }
                                    }
                                    if (label != null) Text(label, Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0x8C000000)).padding(horizontal = 6.dp, vertical = 3.dp), style = baseText().copy(color = Color.White, fontSize = 10.9.sp, lineHeight = 15.sp))
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            "reels" -> item(key = "reels") {
                val rl = own.filter { it.vid }.sortedByDescending { it.createdAt }
                SideCard("ريلز (${fmt(rl.size)})") {
                    if (rl.isEmpty()) Text(if (mine) "لم تنشر ريلز بعد." else "لا ريلز بعد.", style = baseText().copy(color = k.muted, fontSize = 13.4.sp))
                    rl.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { com.kalimat.app.ui.reels.ReelTile(it, "grid", nav, Modifier.weight(1f).aspectRatio(9f / 14f)) }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            else -> {
                if (mine) {
                    val friends = users.values.filter { fr[it.id] == "friends" && (pq.isBlank() || "${it.name} ${it.handle}".lowercase().contains(pq.trim().lowercase())) }
                    item(key = "pqs") {
                        val shape = RoundedCornerShape(14.dp)
                        Row(Modifier.fillMaxWidth().clip(shape).background(k.card).border(1.dp, k.line, shape).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KIcon(KIcons.search, tint = k.muted)
                            Box(Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.CenterStart) {
                                if (pq.isEmpty()) Text("ابحث في أصدقائك...", style = baseText().copy(color = k.muted))
                                BasicTextField(pq, { pq = it }, Modifier.fillMaxWidth(), singleLine = true, textStyle = baseText(), cursorBrush = SolidColor(k.blue))
                            }
                        }
                    }
                    item(key = "friends") {
                        SideCard("الأصدقاء (${fmt(friends.size)})") {
                            if (friends.isEmpty()) Text("لا أصدقاء بعد.", style = baseText().copy(color = k.muted, fontSize = 13.4.sp))
                            friends.forEachIndexed { i, x -> PersonRow(x, i == 0, { nav.go(Route.User(it)) }) { KButton("رسالة", { nav.go(Route.Chat(x.id)) }, kind = KBtn.Ghost, small = true, icon = KIcons.chat) } }
                        }
                    }
                } else item(key = "pp") { EmptyBox("${fmt(st?.friends ?: 0)} صديق", "قوائم أصدقاء الأعضاء الآخرين غير متاحة.") }
            }
        }
    }

    if (dBlock) com.kalimat.app.ui.post.ConfirmDialog("حظر ${u.name}؟ لن ترى منشوراته أو رسائله، وستُلغى متابعته.", "حظر", { dBlock = false; scope.launch { try { repo.block(u); com.kalimat.app.ui.common.ToastBus.show("تم الحظر"); nav.back() } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }, { dBlock = false })
    if (dEdit) EditProfileDialog { dEdit = false }
    if (dDetails) DetailsDialog { dDetails = false }
    lightbox?.let { (kind, key) ->
        Dialog(onDismissRequest = { lightbox = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Color(0xE6000000)).clickable { lightbox = null }, contentAlignment = Alignment.Center) {
                val d = when (kind) { "avatar" -> users[key]?.avatar; "cover" -> users[key]?.cover; else -> null }
                val bm = if (kind == "post") MediaCache.peek("post:$key") else rememberDataImage("lb:$kind:$key:${d?.hashCode()}", d)
                if (bm != null) Image(bm, null, Modifier.fillMaxWidth().padding(8.dp), contentScale = ContentScale.Fit)
            }
        }
    }
}

@Composable
private fun Stat(num: String, label: String, onClick: (() -> Unit)?) {
    val k = LocalK.current
    Column(Modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        Text(num, style = baseText().copy(fontSize = 16.8.sp, fontWeight = FontWeight.Bold, lineHeight = 24.sp))
        Text(label, style = baseText().copy(color = k.muted, fontSize = 12.8.sp, lineHeight = 18.sp))
    }
}

@Composable
private fun AboutRow(icon: Int, label: String, value: String, first: Boolean) {
    val k = LocalK.current
    Column {
        if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KIcon(icon, Modifier.padding(top = 3.dp), tint = k.blue)
            Column {
                Text(label, style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 17.sp))
                Text(value, style = baseText().copy(fontSize = 14.4.sp, lineHeight = 23.sp))
            }
        }
    }
}
