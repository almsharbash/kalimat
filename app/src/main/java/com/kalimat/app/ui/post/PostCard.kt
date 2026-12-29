package com.kalimat.app.ui.post

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.FEELINGS
import com.kalimat.app.data.Post
import com.kalimat.app.data.RX
import com.kalimat.app.data.RX_LABEL
import com.kalimat.app.data.STORY_BG
import com.kalimat.app.data.User
import com.kalimat.app.data.VIS
import com.kalimat.app.data.WEB_BASE
import com.kalimat.app.ui.common.AvSize
import com.kalimat.app.ui.common.KAvatar
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.MediaImage
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.VerifiedBadge
import com.kalimat.app.ui.common.ago
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.count
import com.kalimat.app.ui.common.fmt
import com.kalimat.app.ui.common.angleGradient
import com.kalimat.app.ui.common.kcard
import com.kalimat.app.ui.common.richText
import com.kalimat.app.ui.common.unit
import com.kalimat.app.ui.shell.NavState
import com.kalimat.app.ui.shell.Route
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import kotlinx.coroutines.launch

@Composable
private fun PostText(text: String, nav: NavState, sizeSp: Float = 14.4f, modifier: Modifier = Modifier) {
    val k = LocalK.current
    Text(
        richText(text, k.blue) { nav.go(Route.Tag(it)) }, modifier,
        style = baseText().copy(fontSize = sizeSp.sp, lineHeight = (sizeSp * 1.95f).sp),
    )
}

@Composable
fun EmbedCard(id: String, link: Boolean, onOpen: () -> Unit) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val posts by repo.posts.collectAsStateWithLifecycle()
    val users by repo.users.collectAsStateWithLifecycle()
    val o = posts.firstOrNull { it.id == id }
    val shape = RoundedCornerShape(14.dp)
    val avail = o != null && (if (o.ghost) true else repo.canSee(o))
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp).clip(shape).background(k.card2).border(1.dp, k.line, shape)
            .then(if (link && avail) Modifier.clickable(onClick = onOpen) else Modifier).padding(12.dp),
    ) {
        if (!avail || o == null) {
            Text("المنشور الأصلي غير متاح.", style = baseText().copy(color = k.muted, fontSize = 13.6.sp))
        } else {
            val a = users[o.authorId] ?: User(o.authorId, "عضو", o.authorId)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KAvatar(a, AvSize.Sm)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(a.name, style = baseText().copy(fontSize = 14.4.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (a.verified) { Spacer(Modifier.width(4.dp)); VerifiedBadge() }
                    }
                    Text(ago(o.createdAt), style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 16.sp))
                }
            }
            if (o.text.isNotEmpty()) Text(o.text, Modifier.padding(vertical = 8.dp), style = baseText().copy(fontSize = 15.2.sp, lineHeight = 29.sp))
            if (o.hasImg) MediaImage("post", o.id, Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun PollView(p: Post, mine: Boolean) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val pl = p.poll ?: return
    val total = pl.options.sumOf { it.votes }
    val voted = pl.myVote != null
    val show = voted || mine
    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        pl.options.forEachIndexed { i, o ->
            val pc = if (total > 0) Math.round(o.votes * 100f / total) else 0
            val shape = RoundedCornerShape(12.dp)
            val isMine = pl.myVote == i
            Box(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp).clip(shape).background(k.card2)
                    .border(1.dp, if (isMine) k.btn else k.line, shape)
                    .clickable { scope.launch { try { repo.vote(p.id, i) } catch (x: Exception) { cfail(x) } } },
            ) {
                if (show) Box(Modifier.matchParentSize()) { Box(Modifier.fillMaxWidth(pc / 100f).fillMaxHeight().background(if (isMine) Color(0x472F78D0) else k.soft)) }
                Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(o.t, Modifier.weight(1f), style = baseText())
                    if (show) Text(fmt(pc) + "٪", style = baseText().copy(fontWeight = FontWeight.Bold))
                }
            }
        }
        Text(
            count(total, listOf("صوت واحد", "صوتان", "أصوات", "صوتًا"), "لا أصوات بعد") + if (voted) " · يمكنك تغيير تصويتك" else "",
            style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 19.sp),
        )
    }
}

@Composable
private fun ActBtn(modifier: Modifier, onClick: () -> Unit, content: @Composable () -> Unit) {
    Row(
        modifier.defaultMinSize(minHeight = 40.dp).clip(RoundedCornerShape(11.dp)).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) { content() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostCard(p: Post, nav: NavState, detail: Boolean = false) {
    val k = LocalK.current
    val ctx = LocalContext.current
    val app = KalimatApp.instance
    val repo = app.repo
    val scope = rememberCoroutineScope()
    val users by repo.users.collectAsStateWithLifecycle()
    val views by repo.views.collectAsStateWithLifecycle()
    val cmap by repo.comments.collectAsStateWithLifecycle()
    val a = users[p.authorId] ?: User(p.authorId, "عضو", p.authorId)
    val mine = p.authorId == repo.meId
    var open by rememberSaveable(p.id) { mutableStateOf(false) }
    val showComments = detail || open
    var menu by remember { mutableStateOf(false) }
    var rxOpen by remember { mutableStateOf(false) }
    var dEdit by remember { mutableStateOf(false) }
    var dDel by remember { mutableStateOf(false) }
    var dReport by remember { mutableStateOf(false) }
    var dRepost by remember { mutableStateOf(false) }
    var lightbox by remember { mutableStateOf(false) }
    var dBlock by remember { mutableStateOf(false) }
    var dModNote by remember { mutableStateOf(false) }
    var dModRemove by remember { mutableStateOf(false) }
    val isMod = app.session.account.collectAsStateWithLifecycle().value?.isMod == true
    val muted by repo.muted.collectAsStateWithLifecycle()

    LaunchedEffect(p.id) { repo.markSeen(p) }

    fun copyLink() {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("link", WEB_BASE + "#/post/" + java.net.URLEncoder.encode(p.id, "UTF-8")))
        ToastBus.show("نُسخ الرابط")
    }
    fun share() {
        val url = WEB_BASE + "#/post/" + java.net.URLEncoder.encode(p.id, "UTF-8")
        val txt = p.text.take(120).let { if (it.isEmpty()) url else "$it\n$url" }
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, "حكاية على كلمات").putExtra(Intent.EXTRA_TEXT, txt)
        ctx.startActivity(Intent.createChooser(i, "حكاية على كلمات"))
    }
    fun run(block: suspend () -> Unit) { scope.launch { try { block() } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } } }

    Column(Modifier.kcard().padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 8.dp)) {
        // ---------- الرأس ----------
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.weight(1f).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { nav.go(Route.User(a.id)) },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KAvatar(a)
                Column(Modifier.weight(1f, fill = false)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(a.name, style = baseText().copy(fontSize = 14.4.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (a.verified) { Spacer(Modifier.width(4.dp)); VerifiedBadge() }
                        if (p.feeling.isNotEmpty()) Text(" يشعر ${p.feeling}", style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 19.sp))
                    }
                    Text("@${a.handle}", style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 16.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif, textDirection = TextDirection.Ltr, textAlign = TextAlign.Right))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (mine && p.visibility != "public") KIcon(iconFor(VIS[p.visibility]!!.second), tint = k.muted, size = 13.6.dp)
                Text(
                    ago(p.createdAt) + if (p.edited) " · عُدّل" else "",
                    Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { nav.go(Route.Post(p.id)) },
                    style = baseText().copy(color = k.muted, fontSize = 11.52.sp, lineHeight = 16.sp),
                )
                Box {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).clickable { rxOpen = false; menu = true }, contentAlignment = Alignment.Center) {
                        KIcon(KIcons.dots, tint = k.muted, size = 17.6.dp)
                    }
                    PostMenu(menu, { menu = false }, p, mine,
                        onEdit = { dEdit = true }, onDelete = { dDel = true }, onCopy = { copyLink() },
                        onRepost = { dRepost = true }, onReport = { dReport = true },
                        onMute = { val now = repo.toggleMute(a.id); ToastBus.show(if (now) "تم الكتم" else "أُلغي الكتم") }, onBlock = { dBlock = true }, isMuted = a.id in muted, canMB = !a.verified, authorName = a.name, isMod = isMod, onModNote = { dModNote = true }, onModRemove = { dModRemove = true },
                        onHide = { repo.hide(p.id); ToastBus.show("أُخفي المنشور"); if (detail) nav.back() },
                        onVis = { v -> run { repo.patchPost(p.id, kotlinx.serialization.json.buildJsonObject { put("visibility", kotlinx.serialization.json.JsonPrimitive(v)) }); ToastBus.show("الخصوصية: " + VIS[v]!!.first) } },
                        onComments = { run { val j = repo.patchPost(p.id, kotlinx.serialization.json.buildJsonObject { put("commentsOff", kotlinx.serialization.json.JsonPrimitive(!p.commentsOff)) }); ToastBus.show(if (j?.commentsOff == true) "أُغلقت التعليقات" else "فُتحت التعليقات") } },
                    )
                }
            }
        }

        // ---------- المحتوى ----------
        val plainBg = p.bg != null && !p.hasImg && p.poll == null && p.repostOf == null
        if (p.text.isNotEmpty()) {
            if (plainBg) {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp).defaultMinSize(minHeight = 200.dp).clip(RoundedCornerShape(16.dp))
                        .angleGradient(STORY_BG[p.bg!!], 160).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(p.text, style = baseText().copy(color = Color.White, fontSize = 21.6.sp, fontWeight = FontWeight.Bold, lineHeight = 38.9.sp, textAlign = TextAlign.Center))
                }
            } else PostText(p.text, nav, modifier = Modifier.padding(vertical = 14.dp))
        }
        if (p.poll != null) PollView(p, mine)
        if (p.repostOf != null) EmbedCard(p.repostOf, true) { nav.go(Route.Post(p.repostOf)) }
        if (p.vid) {
            com.kalimat.app.ui.reels.ReelTile(p, "feed", nav, Modifier.fillMaxWidth(0.92f).widthIn(max = 360.dp).aspectRatio(9f / 14f).padding(bottom = 4.dp).align(Alignment.CenterHorizontally))
        } else if (p.hasImg) {
            MediaImage("post", p.id, Modifier.padding(bottom = 12.dp).clickable { lightbox = true })
        }

        // ---------- العدّادات ----------
        val top = p.reactions.entries.filter { it.value > 0 }.sortedByDescending { it.value }.take(3).joinToString("") { RX[it.key] ?: "" }
        val total = p.rxTotal
        val cc = maxOf(p.cc, cmap[p.id]?.size ?: 0)
        FlowRow(Modifier.fillMaxWidth().padding(horizontal = 2.dp).padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (total > 0) "$top " + unit(total, listOf("تفاعل واحد", "تفاعلان", "تفاعلات", "تفاعلًا")) else "كن أول من يتفاعل",
                style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 19.sp),
            )
            Text(
                count(cc, listOf("تعليق واحد", "تعليقان", "تعليقات", "تعليقًا"), "لا تعليقات") + " · " + fmt(views[p.id] ?: 0) + " مشاهدة",
                style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 19.sp),
            )
        }

        // ---------- الأزرار ----------
        Box(Modifier.fillMaxWidth()) {
            Column {
                Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val my = p.myReaction
                    ActBtn(Modifier.weight(1f), { if (my != null) run { repo.react(p.id, my) } else rxOpen = true }) {
                        if (my != null) {
                            Text(RX[my] ?: "", style = baseText().copy(fontSize = 17.6.sp))
                            Text(RX_LABEL[my] ?: "", style = baseText().copy(color = k.danger, fontSize = 11.2.sp))
                        } else {
                            KIcon(KIcons.heart, tint = k.muted, size = 17.6.dp)
                            Text("تفاعل", style = baseText().copy(color = k.muted, fontSize = 11.2.sp))
                        }
                    }
                    ActBtn(Modifier.width(36.dp), { rxOpen = !rxOpen }) { Text("😊", style = baseText().copy(fontSize = 16.8.sp)) }
                    ActBtn(Modifier.weight(1f), {
                        if (!detail) { open = !open }
                    }) {
                        KIcon(KIcons.chat, tint = if (showComments) k.blue else k.muted, size = 17.6.dp)
                        Text("تعليق", style = baseText().copy(color = if (showComments) k.blue else k.muted, fontSize = 11.2.sp))
                    }
                    ActBtn(Modifier.weight(1f), { run { repo.toggleSave(p.id) } }) {
                        KIcon(KIcons.bookmark, tint = if (p.saved) k.blue else k.muted, size = 17.6.dp)
                        Text(if (p.saved) "محفوظ" else "حفظ", style = baseText().copy(color = if (p.saved) k.blue else k.muted, fontSize = 11.2.sp))
                    }
                    ActBtn(Modifier.weight(1f), { share() }) {
                        KIcon(KIcons.share, tint = k.muted, size = 17.6.dp)
                        Text("مشاركة", style = baseText().copy(color = k.muted, fontSize = 11.2.sp))
                    }
                }
            }
            if (rxOpen) {
                Popup(alignment = Alignment.TopStart, offset = IntOffset(0, with(androidx.compose.ui.platform.LocalDensity.current) { -56.dp.roundToPx() }), onDismissRequest = { rxOpen = false }) {
                    Row(
                        Modifier.shadow(12.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(k.card).border(1.dp, k.line, RoundedCornerShape(16.dp)).padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        RX.forEach { (key, emoji) ->
                            Box(
                                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (p.myReaction == key) k.soft else Color.Transparent)
                                    .clickable { rxOpen = false; run { repo.react(p.id, key) } },
                                contentAlignment = Alignment.Center,
                            ) { Text(emoji, style = baseText().copy(fontSize = 24.sp)) }
                        }
                    }
                }
            }
        }

        if (showComments) CommentsSection(p, nav)
    }

    // ---------- النوافذ ----------
    if (dEdit) TextEditDialog("تعديل المنشور", p.text, 500, { t ->
        dEdit = false
        if (t.trim().isEmpty() && !p.hasImg && p.poll == null) ToastBus.show("اكتب شيئاً أولاً.")
        else run { repo.editPost(p.id, t.trim()); ToastBus.show("تم تحديث المنشور") }
    }, { dEdit = false })
    if (dDel) ConfirmDialog("حذف هذا المنشور نهائياً؟", "حذف", {
        dDel = false
        run { repo.deletePost(p.id); if (detail) nav.back(); ToastBus.show("تم حذف المنشور") }
    }, { dDel = false })
    if (dReport) ReportDialog({ reason, note ->
        dReport = false
        run { repo.report(p.id, reason, note); if (detail) nav.back(); ToastBus.show("شكراً، تم تسجيل البلاغ وأُخفي المنشور.") }
    }, { dReport = false })
    if (dRepost) {
        val rootId = p.repostOf ?: p.id
        val root = repo.post(rootId)
        if (root == null || root.visibility != "public") { dRepost = false; ToastBus.show("لا يمكن إعادة نشر هذا المنشور.") }
        else RepostDialog(root, { t ->
            dRepost = false
            run {
                repo.publish(kotlinx.serialization.json.buildJsonObject {
                    put("text", kotlinx.serialization.json.JsonPrimitive(t)); put("repostOf", kotlinx.serialization.json.JsonPrimitive(root.id))
                    put("visibility", kotlinx.serialization.json.JsonPrimitive(app.prefs.defVis))
                })
                ToastBus.show("تمت إعادة النشر على ملفك")
            }
        }, { dRepost = false })
    }
    if (dBlock) ConfirmDialog("حظر ${a.name}؟ لن ترى منشوراته أو رسائله، وستُلغى متابعته.", "حظر", { dBlock = false; run { repo.block(a); ToastBus.show("تم الحظر"); if (detail) nav.back() } }, { dBlock = false })
    if (dModNote) com.kalimat.app.ui.mod.ModNoteDialog(p.id) { dModNote = false }
    if (dModRemove) ConfirmDialog("إزالة هذا المنشور؟ سيختفي عن الجميع، ويمكنك إعادته من لوحة الإشراف.", "إزالة", { dModRemove = false; run { repo.modAct(p.id, "remove"); ToastBus.show("أُزيل المنشور"); if (detail) nav.root(Route.Mod) } }, { dModRemove = false })
    if (lightbox) Lightbox(p.id) { lightbox = false }
}

private fun iconFor(n: String): Int = when (n) { "globe" -> KIcons.globe; "users" -> KIcons.users; else -> KIcons.lock }

@Composable
private fun PostMenu(
    expanded: Boolean, onDismiss: () -> Unit, p: Post, mine: Boolean,
    onEdit: () -> Unit, onDelete: () -> Unit, onCopy: () -> Unit, onRepost: () -> Unit, onReport: () -> Unit,
    onHide: () -> Unit, onVis: (String) -> Unit, onComments: () -> Unit,
    onMute: () -> Unit, onBlock: () -> Unit, isMuted: Boolean, canMB: Boolean, authorName: String,
    isMod: Boolean, onModNote: () -> Unit, onModRemove: () -> Unit,
) {
    val k = LocalK.current
    @Composable
    fun Item(icon: Int, label: String, danger: Boolean = false, check: Boolean = false, onClick: () -> Unit) {
        DropdownMenuItem(
            text = { Row(Modifier.widthIn(min = 170.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = baseText().copy(color = if (danger) k.danger else k.ink, fontSize = 13.6.sp))
                if (check) Text("✓", style = baseText().copy(color = k.ok))
            } },
            leadingIcon = { KIcon(icon, tint = if (danger) k.danger else k.ink) },
            onClick = { onDismiss(); onClick() },
        )
    }
    DropdownMenu(expanded, onDismiss, containerColor = k.card, shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, k.line)) {
        if (mine) {
            Item(KIcons.edit, "تعديل المنشور", onClick = onEdit)
            VIS.forEach { (key, v) -> Item(iconFor(v.second), "الخصوصية: " + v.first, check = p.visibility == key) { onVis(key) } }
            Item(KIcons.chat, if (p.commentsOff) "فتح التعليقات" else "إغلاق التعليقات", onClick = onComments)
            Item(KIcons.link, "نسخ الرابط", onClick = onCopy)
            Item(KIcons.repeat, "إعادة نشر", onClick = onRepost)
            HorizontalDivider(color = k.line, modifier = Modifier.padding(vertical = 4.dp))
            Item(KIcons.trash, "حذف المنشور", danger = true, onClick = onDelete)
        } else {
            Item(KIcons.link, "نسخ الرابط", onClick = onCopy)
            Item(KIcons.repeat, "إعادة نشر على ملفي", onClick = onRepost)
            Item(KIcons.eyeoff, "إخفاء هذا المنشور", onClick = onHide)
            if (canMB) Item(KIcons.mute, (if (isMuted) "إلغاء كتم " else "كتم ") + authorName, onClick = onMute)
            if (canMB) Item(KIcons.ban, "حظر " + authorName, danger = true, onClick = onBlock)
            Item(KIcons.flag, "إبلاغ عن المنشور", danger = true, onClick = onReport)
        }
        if (isMod) {
            HorizontalDivider(color = k.line, modifier = Modifier.padding(vertical = 4.dp))
            Item(KIcons.shield, "ملاحظة إشراف", onClick = onModNote)
            Item(KIcons.trash, "إزالة (إشراف)", danger = true, onClick = onModRemove)
        }
    }
}

@Composable
private fun Lightbox(id: String, onClose: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().fillMaxHeight().background(Color(0xE6000000)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
            val bmp = com.kalimat.app.data.MediaCache.peek("post:$id")
            if (bmp != null) Image(bmp, null, Modifier.fillMaxWidth().padding(8.dp), contentScale = ContentScale.Fit)
        }
    }
}
