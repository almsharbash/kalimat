package com.kalimat.app.ui.post

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.ui.common.EmptyBox
import com.kalimat.app.ui.common.HeadCard
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText

/** viewPost(id) */
@Composable
fun PostScreen(id: String, nav: NavState) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val posts by repo.posts.collectAsStateWithLifecycle()
    val followed by repo.followed.collectAsStateWithLifecycle()
    val hidden by repo.hidden.collectAsStateWithLifecycle()
    val loading by repo.loadingPost.collectAsStateWithLifecycle()
    LaunchedEffect(id) { runCatching { repo.loadPost(id) } }

    val p = posts.firstOrNull { it.id == id }
    val visible = p != null && repo.canSee(p)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        when {
            !visible && loading == id -> {
                item { HeadCard("المنشور", "") }
                item { EmptyBox("جارٍ التحميل…", "") }
            }
            !visible -> {
                item { HeadCard("المنشور", "") }
                item { EmptyBox("المنشور غير متاح", "ربما حُذف أو أُخفي أو أن الرابط غير صحيح.") }
                item { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { KButton("العودة للرئيسية", { nav.root(Route.Home) }, kind = KBtn.Ghost) } }
            }
            else -> {
                item {
                    Row(
                        Modifier.clip(RoundedCornerShape(13.dp)).background(k.soft).clickable { if (!nav.back()) nav.root(Route.Home) }.padding(horizontal = 16.dp).padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        KIcon(KIcons.back, tint = k.blueD)
                        Text("رجوع", style = baseText().copy(color = k.blueD, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                    }
                }
                item(key = p!!.id) { PostCard(p, nav, detail = true) }
            }
        }
    }
}
