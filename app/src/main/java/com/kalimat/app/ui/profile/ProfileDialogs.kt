package com.kalimat.app.ui.profile

import android.app.DatePickerDialog
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.About
import com.kalimat.app.data.ApiException
import com.kalimat.app.data.COVERS
import com.kalimat.app.data.GENDERS
import com.kalimat.app.data.REL
import com.kalimat.app.data.TONES
import com.kalimat.app.data.VIS
import com.kalimat.app.data.toneOf
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KField
import com.kalimat.app.ui.common.KModal
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.common.angleGradient
import com.kalimat.app.ui.common.cfail
import com.kalimat.app.ui.common.rememberDataImage
import com.kalimat.app.ui.common.rememberImagePicker
import com.kalimat.app.ui.post.KTextArea
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import com.kalimat.app.util.Validators
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

@Composable
private fun Lbl(t: String) = Text(t, style = baseText().copy(color = LocalK.current.muted, fontSize = 12.8.sp, lineHeight = 20.sp))

/** profileModal() */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileDialog(onClose: () -> Unit) {
    val k = LocalK.current
    val repo = KalimatApp.instance.repo
    val scope = rememberCoroutineScope()
    val me = repo.users.value[repo.meId] ?: return
    val curTone = repo.myTone.value ?: toneOf(me.id)
    val curCover = me.coverI ?: (toneOf(me.id) % COVERS.size)
    var name by rememberSaveable { mutableStateOf(me.name) }
    var handle by rememberSaveable { mutableStateOf(me.handle) }
    var bio by rememberSaveable { mutableStateOf(me.bio) }
    var tone by rememberSaveable { mutableStateOf(curTone) }
    var cover by rememberSaveable { mutableStateOf(curCover) }
    // undefined = لم يتغيّر، "" = إزالة، غير ذلك = صورة جديدة
    var tmpAvatar by remember { mutableStateOf<String?>(null) }
    var tmpCover by remember { mutableStateOf<String?>(null) }
    var errName by remember { mutableStateOf<String?>(null) }
    var errHandle by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val pickAvatar = rememberImagePicker("الصورة الشخصية", 512) { tmpAvatar = it }
    val pickCover = rememberImagePicker("صورة الغلاف", 1280) { tmpCover = it }
    val avData = when (tmpAvatar) { null -> me.avatar; "" -> null; else -> tmpAvatar }
    val cvData = when (tmpCover) { null -> me.cover; "" -> null; else -> tmpCover }
    val maxH = (LocalConfiguration.current.screenHeightDp * 0.7f).dp

    KModal("تعديل الملف الشخصي", onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = maxH).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Lbl("الصورة الشخصية")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val img = rememberDataImage("edit-av:${avData?.hashCode()}", avData)
                Box(Modifier.size(78.dp).clip(RoundedCornerShape(24.dp)).background(Color(TONES[tone % TONES.size])), contentAlignment = Alignment.Center) {
                    if (img != null) Image(img, null, Modifier.size(78.dp), contentScale = ContentScale.Crop)
                    else Text(name.firstOrNull()?.toString() ?: "؟", style = baseText().copy(color = Color.White, fontSize = 25.6.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                }
                KButton("صورة / كاميرا", pickAvatar, kind = KBtn.Ghost, small = true)
                KButton("إزالة", { tmpAvatar = "" }, kind = KBtn.Out, small = true)
            }
            Lbl("صورة الغلاف")
            run {
                val img = rememberDataImage("edit-cv:${cvData?.hashCode()}", cvData)
                Box(Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(12.dp)).angleGradient(COVERS[cover % COVERS.size], 120)) {
                    if (img != null) Image(img, null, Modifier.fillMaxWidth().height(84.dp), contentScale = ContentScale.Crop)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KButton("صورة / كاميرا", pickCover, kind = KBtn.Ghost, small = true)
                KButton("إزالة الصورة", { tmpCover = "" }, kind = KBtn.Out, small = true)
            }
            Lbl("لون الصورة الرمزية")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TONES.forEachIndexed { i, c ->
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                        .border(if (tone == i) 3.dp else 1.dp, if (tone == i) k.btn else k.line, CircleShape).clickable { tone = i })
                }
            }
            Lbl("لون الغلاف (عند عدم وجود صورة)")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                COVERS.forEachIndexed { i, g ->
                    Box(Modifier.size(width = 52.dp, height = 34.dp).clip(RoundedCornerShape(10.dp)).angleGradient(g, 120)
                        .border(if (cover == i) 3.dp else 1.dp, if (cover == i) k.btn else k.line, RoundedCornerShape(10.dp)).clickable { cover = i })
                }
            }
            KField("الاسم", name, { name = it }, error = errName, ltr = false, maxLength = 40)
            KField("اسم المستخدم", handle, { handle = it }, error = errHandle, maxLength = 20)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) { Lbl("النبذة"); KTextArea(bio, { bio = it }, 160) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            KButton("إلغاء", onClose, kind = KBtn.Out)
            KButton("حفظ", {
                errName = null; errHandle = null
                val n = name.trim(); val h = handle.trim().lowercase()
                if (!Validators.validName(n)) { errName = "الاسم يجب أن يكون حروفاً فقط (٢–٤٠) دون رموز أو إيموجي."; return@KButton }
                if (!Regex("^[a-z0-9_.]{3,20}$", RegexOption.IGNORE_CASE).matches(h)) { errHandle = "٣–٢٠ من الأحرف الإنجليزية والأرقام و _ و ."; return@KButton }
                if (busy) return@KButton
                busy = true
                scope.launch {
                    try {
                        val body = buildJsonObject {
                            put("name", JsonPrimitive(n)); put("bio", JsonPrimitive(bio.trim().take(160)))
                            if (h != me.handle.lowercase()) put("handle", JsonPrimitive(h))
                            when (tmpAvatar) { null -> {}; "" -> put("avatar", JsonNull); else -> put("avatar", JsonPrimitive(tmpAvatar)) }
                            when (tmpCover) { null -> {}; "" -> put("cover", JsonNull); else -> put("cover", JsonPrimitive(tmpCover)) }
                            put("coverI", JsonPrimitive(cover))
                        }
                        repo.setMyTone(tone)
                        repo.pushProfile(body)
                        onClose(); ToastBus.show("تم حفظ الملف الشخصي")
                    } catch (x: ApiException) {
                        if (x.status == 409 && x.msg.isNotBlank()) errHandle = x.msg else cfail(x)
                    } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) }
                    finally { busy = false }
                }
            }, enabled = !busy)
        }
    }
}

@Composable
private fun Opt(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val k = LocalK.current
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked, onChange, colors = CheckboxDefaults.colors(checkedColor = k.btn, uncheckedColor = k.muted, checkmarkColor = Color.White))
        Text(label, style = baseText())
    }
}

@Composable
private fun SelectField(label: String, value: String, items: List<Pair<String, String>>, onPick: (String) -> Unit) {
    val k = LocalK.current
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Lbl(label)
        Box {
            Row(Modifier.fillMaxWidth().clip(shape).background(k.card).border(1.dp, k.line, shape).clickable { open = true }.padding(horizontal = 12.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(items.firstOrNull { it.first == value }?.second?.ifEmpty { "—" } ?: "—", style = baseText())
                Text("▾", style = baseText().copy(color = k.muted))
            }
            DropdownMenu(open, { open = false }, containerColor = k.card) {
                items.forEach { (v, l) -> DropdownMenuItem(text = { Text(l.ifEmpty { "—" }, style = baseText()) }, onClick = { open = false; onPick(v) }) }
            }
        }
    }
}

/** detailsModal(): work/city تُحفظ على الخادم، والبقية محلياً كما في الأصل */
@Composable
fun DetailsDialog(onClose: () -> Unit) {
    val repo = KalimatApp.instance.repo
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val me = repo.users.value[repo.meId] ?: return
    val a = repo.about.value
    var work by rememberSaveable { mutableStateOf(me.work) }
    var edu by rememberSaveable { mutableStateOf(a.education) }
    var city by rememberSaveable { mutableStateOf(me.city) }
    var home by rememberSaveable { mutableStateOf(a.hometown) }
    var rel by rememberSaveable { mutableStateOf(a.relation) }
    var gender by rememberSaveable { mutableStateOf(a.gender) }
    var bday by rememberSaveable { mutableStateOf(a.birthday) }
    var site by rememberSaveable { mutableStateOf(a.website) }
    var vis by rememberSaveable { mutableStateOf(a.detailsVis) }
    var showB by rememberSaveable { mutableStateOf(a.showBirthday) }
    var showE by rememberSaveable { mutableStateOf(a.showEmail) }
    var errSite by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val maxH = (LocalConfiguration.current.screenHeightDp * 0.7f).dp
    KModal("تعديل التفاصيل", onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = maxH).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KField("العمل", work, { work = it }, ltr = false, maxLength = 80)
            KField("الدراسة", edu, { edu = it }, ltr = false, maxLength = 80)
            KField("يقيم في", city, { city = it }, ltr = false, maxLength = 60)
            KField("من", home, { home = it }, ltr = false, maxLength = 60)
            SelectField("الحالة الاجتماعية", rel, REL.map { it to it }) { rel = it }
            SelectField("الجنس", gender, GENDERS.map { it to it }) { gender = it }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Lbl("تاريخ الميلاد")
                val k = LocalK.current
                val shape = RoundedCornerShape(12.dp)
                Row(Modifier.fillMaxWidth().clip(shape).background(k.card).border(1.dp, k.line, shape).clickable {
                    val now = java.util.Calendar.getInstance()
                    val p = bday.split("-").mapNotNull { it.toIntOrNull() }
                    DatePickerDialog(ctx, { _, y, m, d -> bday = "%04d-%02d-%02d".format(y, m + 1, d) },
                        p.getOrElse(0) { now.get(java.util.Calendar.YEAR) - 20 }, p.getOrElse(1) { 1 } - 1, p.getOrElse(2) { 1 }).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
                }.padding(horizontal = 12.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(bday.ifEmpty { "—" }, style = baseText())
                    if (bday.isNotEmpty()) Text("مسح", Modifier.clickable { bday = "" }, style = baseText().copy(color = k.blue, fontSize = 13.sp))
                }
            }
            KField("الموقع الإلكتروني", site, { site = it }, error = errSite, maxLength = 200)
            SelectField("من يرى هذه التفاصيل؟", vis, VIS.map { it.key to it.value.first }) { vis = it }
            Opt("إظهار تاريخ الميلاد", showB) { showB = it }
            Opt("إظهار بريدي الإلكتروني", showE) { showE = it }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            KButton("إلغاء", onClose, kind = KBtn.Out)
            KButton("حفظ", {
                errSite = null
                val s = site.trim()
                if (s.isNotEmpty() && !Regex("^https?://\\S+$").matches(s)) { errSite = "اكتب رابطاً صحيحاً يبدأ بـ http:// أو https://"; return@KButton }
                if (busy) return@KButton
                busy = true
                scope.launch {
                    try {
                        repo.saveAbout(About(edu.trim().take(80), home.trim().take(60), rel, gender, bday, s.take(200), vis, showB, showE))
                        repo.pushProfile(buildJsonObject { put("work", JsonPrimitive(work.trim().take(80))); put("city", JsonPrimitive(city.trim().take(60))) })
                        onClose(); ToastBus.show("تم حفظ التفاصيل")
                    } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; cfail(x) } finally { busy = false }
                }
            }, enabled = !busy)
        }
    }
}
