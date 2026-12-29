package com.kalimat.app.ui.explore

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.ApiException
import com.kalimat.app.data.Post
import com.kalimat.app.ui.common.AvSize
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.FriendButton
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KAvatar
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KChip
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.KTabs
import com.kalimat.app.ui.common.PersonRow
import com.kalimat.app.ui.common.SideCard
import com.kalimat.app.ui.common.count
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.common.rememberDataImage
import com.kalimat.app.ui.common.sessionExpired
import com.kalimat.app.ui.common.unit
import com.kalimat.app.ui.post.PostCard
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import com.kalimat.app.util.CharClasses
import kotlinx.coroutines.delay

private val TAG_RE = Regex("#[" + CharClasses.L + CharClasses.N + "_]+")
private val TAG_UNITS = listOf("منشور", "منشوران", "منشورات", "منشورًا")

/** viewExplore() — يُستخدم أيضاً لمسار الوسم (#/tag/x) بتمرير استعلام ابتدائي "#x" */
@Composable
fun ExploreScreen(nav: NavState, initialQuery: String = "") {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val posts by repo.posts.collectAsStateWithLifecycle()
    val users by repo.users.collectAsStateWithLifecycle()
    val fr by repo.fr.collectAsStateWithLifecycle()
    val hidden by repo.hidden.collectAsStateWithLifecycle()
    val followed by repo.followed.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    var q by rememberSaveable { mutableStateOf(initialQuery) }
    var tab by rememberSaveable { mutableStateOf("all") }
    var shown by rememberSaveable { mutableStateOf(10) }
    var recents by remember { mutableStateOf(repo.recents()) }
    var gone by remember { mutableStateOf(repo.pykGone()) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) { if (initialQuery.isEmpty()) runCatching { focus.requestFocus() } }
    // بحث عن بعد بعد توقف الكتابة ٤٥٠ مللي ثانية
    LaunchedEffect(q) {
        val t = q.trim()
        if (t.removePrefix("#").length >= 2) {
            delay(450)
            try { repo.searchRemote(t) } catch (x: ApiException) { if (x.status == 401) sessionExpired() } catch (_: Exception) {}
        }
    }
    LaunchedEffect(q, tab) { shown = 10 }

    val me = repo.meId
    val query = q.trim().lowercase()
    val people = remember(users, blocked) { users.values.filter { it.id != me && it.id !in blocked } }
    val muted by repo.muted.collectAsStateWithLifecycle()
    val feedPosts = remember(posts, hidden, followed, muted) { posts.filter { repo.canSeeFeed(it) } }
    val trending = remember(feedPosts) {
        val m = HashMap<String, Int>()
        feedPosts.forEach { p -> TAG_RE.findAll(p.text).forEach { t -> val key = t.value.drop(1).lowercase(); m[key] = (m[key] ?: 0) + 1 } }
        m.entries.sortedByDescending { it.value }.take(8).map { it.key to it.value }
    }
    fun topSorted(l: List<Post>) = l.sortedByDescending { it.rxTotal + maxOf(it.cc, 0) * 2 }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item(key = "head") { HeadCard("استكشاف", "ابحث عن أشخاص ومنشورات ووسوم") }
        item(key = "search") {
            val shape = RoundedCornerShape(14.dp)
            Row(Modifier.fillMaxWidth().clip(shape).background(k.card).border(1.dp, k.line, shape).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KIcon(KIcons.search, tint = k.muted)
                Box(Modifier.weight(1f).height(44.dp), contentAlignment = Alignment.CenterStart) {
                    if (q.isEmpty()) Text("ابحث عن شخص أو كلمة أو #وسم", style = baseText().copy(color = k.muted))
                    BasicTextField(
                        q, { q = it }, Modifier.fillMaxWidth().focusRequester(focus), singleLine = true, textStyle = baseText(), cursorBrush = SolidColor(k.blue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, keyboardType = KeyboardType.Text),
                        keyboardActions = KeyboardActions(onSearch = { recents = repo.recentAdd(q) }),
                    )
                }
                if (q.isNotEmpty()) Box(Modifier.clickable { q = "" }.padding(4.dp)) { KIcon(KIcons.close, tint = k.muted, size = 18.dp) }
            }
        }
        item(key = "tabs") { KTabs(listOf("all" to "الكل", "people" to "أشخاص", "posts" to "منشورات", "tags" to "وسوم"), tab) { tab = it } }

        if (query.isEmpty()) {
            if (recents.isNotEmpty()) item(key = "recents") {
                SideCard(null) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("عمليات البحث الأخيرة", style = baseText().copy(color = k.blueD, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                        KChip("مسح الكل", false) { repo.recentClear(); recents = emptyList() }
                    }
                    recents.forEachIndexed { i, r ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
                        Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.weight(1f).clickable { q = r }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KIcon(KIcons.search, tint = k.ink)
                                Text(r, style = baseText().copy(fontSize = 14.7.sp))
                            }
                            Box(Modifier.clickable { recents = repo.recentDel(r) }.padding(4.dp)) { KIcon(KIcons.close, tint = k.muted, size = 18.dp) }
                        }
                    }
                }
            }
            val pyk = people.filter { it.id !in fr && it.id !in gone }.take(12)
            if ((tab == "all" || tab == "people") && pyk.isNotEmpty()) item(key = "pyk") {
                SideCard("أشخاص قد تعرفهم") {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pyk.forEach { u -> PykCard(u, { nav.go(Route.User(it)) }) { repo.pykDel(u.id); gone = repo.pykGone() } }
                    }
                }
            }
            if (tab != "posts") item(key = "trend") {
                SideCard("الوسوم الرائجة") {
                    if (trending.isEmpty()) Text("لا توجد وسوم بعد.", style = baseText().copy(color = k.muted))
                    trending.forEach { (t, n) -> TagRow(t, n) { nav.go(Route.Tag(t)) } }
                }
            }
            if (tab != "tags") item(key = "people") {
                SideCard("أشخاص") { people.forEachIndexed { i, u -> PersonRow(u, i == 0, { nav.go(Route.User(it)) }) } }
            }
            if (tab == "all" || tab == "posts") {
                item(key = "toph") { Text("الأكثر تفاعلاً", Modifier.padding(start = 4.dp, top = 4.dp), style = baseText().copy(color = k.blueD, fontSize = 16.sp, fontWeight = FontWeight.Bold)) }
                postsBlock(topSorted(feedPosts), shown, nav, "لا توجد منشورات", "", { shown += 10 })
            }
        } else {
            val isTag = query.startsWith("#")
            val term = query.removePrefix("#")
            val pm = people.filter { "${it.name} ${it.handle} ${it.bio}".lowercase().contains(term) }
            val tm = trending.filter { it.first.contains(term) }
            val postsM = feedPosts.filter { p ->
                val a = users[p.authorId]
                if (isTag) TAG_RE.findAll(p.text.lowercase()).any { it.value == "#$term" }
                else "${p.text} ${a?.name.orEmpty()} ${a?.handle.orEmpty()}".lowercase().contains(term)
            }.sortedByDescending { it.createdAt }
            if (!isTag && (tab == "all" || tab == "people") && pm.isNotEmpty()) item(key = "pm") {
                SideCard("أشخاص") { pm.forEachIndexed { i, u -> PersonRow(u, i == 0, { nav.go(Route.User(it)) }) } }
            }
            if (!isTag && (tab == "all" || tab == "tags") && tm.isNotEmpty()) item(key = "tm") {
                SideCard("وسوم") { tm.forEach { (t, n) -> TagRow(t, n) { nav.go(Route.Tag(t)) } } }
            }
            if (tab == "all" || tab == "posts" || isTag) postsBlock(postsM, shown, nav, "", "", { shown += 10 })
            if (pm.isEmpty() && postsM.isEmpty() && tm.isEmpty()) item(key = "none") { EmptyBox("لم نعثر على ما تبحث عنه", "جرّب كلمات أخرى، ربما تجد ما تقصده.") }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.postsBlock(list: List<Post>, shown: Int, nav: NavState, emptyT: String, emptyS: String, more: () -> Unit) {
    if (list.isEmpty()) { if (emptyT.isNotEmpty()) item(key = "pe") { EmptyBox(emptyT, emptyS) }; return }
    items(list.take(shown), key = { "p" + it.id }) { PostCard(it, nav) }
    if (list.size > shown) item(key = "pmore") {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { KButton("عرض المزيد (${fmt(list.size - shown)})", more, kind = KBtn.Ghost) }
    }
}

@Composable
private fun TagRow(t: String, n: Int, onClick: () -> Unit) {
    val k = LocalK.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("#$t", style = baseText().copy(color = k.blue, fontWeight = FontWeight.SemiBold, fontSize = 13.6.sp))
        Text(unit(n, TAG_UNITS), style = baseText().copy(color = k.muted, fontSize = 13.6.sp))
    }
}

@Composable
private fun PykCard(u: com.kalimat.app.data.User, onOpen: (String) -> Unit, onRemove: () -> Unit) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val stats by repo.stats.collectAsStateWithLifecycle()
    val shape = RoundedCornerShape(16.dp)
    val img = rememberDataImage("pyk:${u.id}:${u.avatar?.hashCode()}", u.avatar)
    Column(Modifier.width(160.dp).clip(shape).background(k.card).border(1.dp, k.line, shape)) {
        Box(Modifier.fillMaxWidth().height(130.dp).background(k.soft).clickable { onOpen(u.id) }, contentAlignment = Alignment.Center) {
            if (img != null) Image(img, u.name, Modifier.fillMaxWidth().height(130.dp), contentScale = ContentScale.Crop) else KAvatar(u, AvSize.Xl)
        }
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(u.name, style = baseText().copy(fontSize = 14.4.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(count(stats[u.id]?.followers ?: 0, listOf("متابع واحد", "متابعان", "متابعين", "متابعًا"), "بلا متابعين"), style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 16.sp))
            FriendButton(u, modifier = Modifier.fillMaxWidth())
            if (!u.verified) KButton("إزالة", onRemove, Modifier.fillMaxWidth(), kind = KBtn.Out, small = true)
        }
    }
}
