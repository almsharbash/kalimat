package com.kalimat.app.ui.post

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalimat.app.data.Post
import com.kalimat.app.ui.common.KBtn
import com.kalimat.app.ui.common.KButton
import com.kalimat.app.ui.common.KIcon
import com.kalimat.app.ui.common.KIcons
import com.kalimat.app.ui.common.KModal
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText

/** .field textarea: بلا إطار، خط سفلي فقط */
@Composable
fun KTextArea(value: String, onChange: (String) -> Unit, max: Int, modifier: Modifier = Modifier, placeholder: String = "", minHeight: Int = 78) {
    val k = LocalK.current
    Box(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().heightIn(min = minHeight.dp).padding(horizontal = 2.dp, vertical = 4.dp)) {
                if (value.isEmpty() && placeholder.isNotEmpty()) Text(placeholder, style = baseText().copy(color = k.muted, lineHeight = 28.8.sp))
                BasicTextField(
                    value, { if (it.length <= max) onChange(it) }, Modifier.fillMaxWidth(),
                    textStyle = baseText().copy(lineHeight = 28.8.sp), cursorBrush = SolidColor(k.blue),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
            Box(Modifier.fillMaxWidth().padding(top = 0.dp).heightIn(min = 1.dp).background(k.line))
        }
    }
}

@Composable
private fun Actions(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) { content() }
}

@Composable
fun ConfirmDialog(msg: String, label: String, onConfirm: () -> Unit, onClose: () -> Unit, danger: Boolean = true) {
    KModal("تأكيد", onClose) {
        Text(msg, style = baseText().copy(lineHeight = 28.8.sp))
        Actions {
            KButton("إلغاء", onClose, kind = KBtn.Out)
            KButton(label, { onConfirm() }, kind = if (danger) KBtn.Danger else KBtn.Primary)
        }
    }
}

@Composable
fun TextEditDialog(title: String, initial: String, max: Int, onSave: (String) -> Unit, onClose: () -> Unit) {
    var t by rememberSaveable { mutableStateOf(initial) }
    KModal(title, onClose) {
        KTextArea(t, { t = it }, max)
        Actions {
            KButton("إلغاء", onClose, kind = KBtn.Out)
            KButton("حفظ", { onSave(t) })
        }
    }
}

val REPORT_REASONS = listOf("محتوى مسيء أو مؤذٍ", "إزعاج أو محتوى مكرر", "معلومات مضللة", "انتحال شخصية", "أخرى")

@Composable
fun ReportDialog(onSend: (String, String) -> Unit, onClose: () -> Unit) {
    val k = LocalK.current
    var reason by rememberSaveable { mutableStateOf(REPORT_REASONS[0]) }
    var note by rememberSaveable { mutableStateOf("") }
    KModal("إبلاغ عن منشور", onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("اختر سبب الإبلاغ:", style = baseText().copy(color = k.muted, fontSize = 13.6.sp))
            REPORT_REASONS.forEach { r ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { reason = r }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(reason == r, { reason = r }, colors = RadioButtonDefaults.colors(selectedColor = k.btn, unselectedColor = k.muted))
                    Text(r, style = baseText())
                }
            }
            KTextArea(note, { note = it }, 300, placeholder = "تفاصيل إضافية (اختياري)")
        }
        Actions {
            KButton("إلغاء", onClose, kind = KBtn.Out)
            KButton("إرسال البلاغ", { onSend(reason, note) }, kind = KBtn.Danger)
        }
    }
}

@Composable
fun RepostDialog(root: Post, onSend: (String) -> Unit, onClose: () -> Unit) {
    var t by rememberSaveable { mutableStateOf("") }
    KModal("إعادة نشر", onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KTextArea(t, { t = it }, 300, placeholder = "أضف تعليقك (اختياري)")
            EmbedCard(root.id, link = false, onOpen = {})
        }
        Actions {
            KButton("إلغاء", onClose, kind = KBtn.Out)
            Row(
                Modifier.defaultButton().clickable { onSend(t.trim()) }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                KIcon(KIcons.repeat, tint = androidx.compose.ui.graphics.Color.White)
                Text("إعادة نشر", style = baseText().copy(color = androidx.compose.ui.graphics.Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
            }
        }
    }
}

@Composable
private fun Modifier.defaultButton(): Modifier =
    this.heightIn(min = 42.dp).clip(RoundedCornerShape(13.dp)).background(LocalK.current.btn)
