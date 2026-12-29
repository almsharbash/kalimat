package com.kalimat.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.post.PostCard
import com.kalimat.app.ui.shell.NavState

/** viewSaved() */
@Composable
fun SavedScreen(nav: NavState) {
    val repo = KalimatApp.instance.repo
    val posts by repo.posts.collectAsStateWithLifecycle()
    val hidden by repo.hidden.collectAsStateWithLifecycle()
    val blocked by repo.blocked.collectAsStateWithLifecycle()
    var shown by rememberSaveable { mutableStateOf(10) }
    LaunchedEffect(Unit) { runCatching { repo.syncSaved() } }
    val list = posts.filter { it.saved && repo.canSee(it) }.sortedByDescending { it.createdAt }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { HeadCard("المحفوظات", "لحظات احتفظت بها لتعود إليها") }
        if (list.isEmpty()) item { EmptyBox("لم تحفظ أي حكاية بعد", "اضغط «حفظ» تحت أي منشور ليظهر هنا.") }
        else {
            items(list.take(shown), key = { it.id }) { PostCard(it, nav) }
            if (list.size > shown) item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { KButton("عرض المزيد (${fmt(list.size - shown)})", { shown += 10 }, kind = KBtn.Ghost) } }
        }
    }
}
