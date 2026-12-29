package com.kalimat.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.ui.common.Chips
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KChip
import com.kalimat.app.ui.common.KTabs
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.post.Composer
import com.kalimat.app.ui.post.PostCard
import com.kalimat.app.ui.shell.NavState
import kotlinx.coroutines.launch

/** viewHome() */
@Composable
fun HomeScreen(nav: NavState) {
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val posts by repo.posts.collectAsStateWithLifecycle()
    val followed by repo.followed.collectAsStateWithLifecycle()
    val cmap by repo.comments.collectAsStateWithLifecycle()
    val hidden by repo.hidden.collectAsStateWithLifecycle()
    val next by repo.feedNext.collectAsStateWithLifecycle()
    val muted by repo.muted.collectAsStateWithLifecycle()
    val anns by repo.announce.collectAsStateWithLifecycle()
    var annSeen by remember { mutableStateOf(repo.annSeen()) }
    var sort by rememberSaveable { mutableStateOf("new") }
    var feed by rememberSaveable { mutableStateOf("all") }
    var shown by rememberSaveable { mutableStateOf(10) }
    var moreBusy by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(nav.focusComposer) { if (nav.focusComposer > 0) listState.animateScrollToItem(0) }

    val me = repo.meId
    val list = remember(posts, followed, hidden, sort, feed, cmap, muted) {
        var l = posts.filter { repo.canSeeFeed(it) }
        if (feed == "following") l = l.filter { it.authorId == me || it.authorId in followed }
        fun cc(p: com.kalimat.app.data.Post) = maxOf(p.cc, cmap[p.id]?.size ?: 0)
        when (sort) {
            "old" -> l.sortedBy { it.createdAt }
            "top" -> l.sortedByDescending { it.rxTotal + cc(it) * 2 }
            else -> l.sortedByDescending { it.createdAt }
        }
    }
    val visible = list.take(shown)

    LazyColumn(
        Modifier.fillMaxSize(), state = listState,
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        item(key = "head") {
            HeadCard("مساحتك اليومية", "مساحة صغيرة لكل ما يستحق أن يُحكى") {
                Chips {
                    listOf("new" to "الأحدث", "old" to "الأقدم", "top" to "الأكثر تفاعلاً").forEach { (k, l) -> KChip(l, sort == k) { sort = k } }
                }
            }
        }
        anns.firstOrNull { it.id !in annSeen }?.let { a -> item(key = "ann") { com.kalimat.app.ui.notifs.AnnCard(a, true, nav) { repo.annClose(a.id); annSeen = repo.annSeen() } } }
        item(key = "composer") { Composer(nav.focusComposer) { scope.launch { listState.animateScrollToItem(0) } } }
        item(key = "stories") { com.kalimat.app.ui.stories.StoriesStrip() }
        item(key = "reelsStrip") { com.kalimat.app.ui.reels.ReelsStrip(nav) }
        item(key = "tabs") { KTabs(listOf("all" to "كل الحكايات", "following" to "أتابعهم"), feed) { feed = it; shown = 10 } }
        if (list.isEmpty()) {
            item(key = "empty") {
                EmptyBox("لا توجد منشورات هنا بعد", if (feed == "following") "تابع بعض الأشخاص ليظهر محتواهم هنا." else "شارك حكاية لتظهر هنا.")
            }
        } else {
            items(visible, key = { it.id }) { p -> PostCard(p, nav) }
            val remaining = list.size - visible.size
            if (remaining > 0 || next != null) {
                item(key = "more") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        KButton(
                            if (remaining > 0) "عرض المزيد (${fmt(remaining)})" else "عرض المزيد",
                            {
                                shown += 10
                                if (shown >= list.size && next != null && !moreBusy) {
                                    moreBusy = true
                                    scope.launch { try { repo.loadMore() } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } finally { moreBusy = false } }
                                }
                            },
                            kind = KBtn.Ghost,
                        )
                    }
                }
            }
        }
    }
}
