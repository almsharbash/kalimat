package com.kalimat.app.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kalimat.app.ui.theme.LocalFonts
import com.kalimat.app.ui.theme.LocalK
import com.kalimat.app.ui.theme.baseText
import com.kalimat.app.util.Validators

/** أيقونة بنفس مقاس .ic (1.25rem = 20dp) */
@Composable
fun KIcon(res: Int, modifier: Modifier = Modifier, tint: Color = LocalK.current.ink, size: androidx.compose.ui.unit.Dp = 20.dp) {
    androidx.compose.foundation.Image(
        painterResource(res), null, modifier.size(size), colorFilter = ColorFilter.tint(tint),
    )
}

enum class KBtn { Primary, Ghost, Out, Danger, Gold }

/** .btn / .btn.sm / .ghost / .out / .danger / .gold */
@Composable
fun KButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    kind: KBtn = KBtn.Primary, enabled: Boolean = true, small: Boolean = false, icon: Int? = null,
) {
    val k = LocalK.current
    val (bg, fg, border) = when (kind) {
        KBtn.Primary -> Triple(k.btn, Color.White, null)
        KBtn.Ghost -> Triple(k.soft, k.blueD, null)
        KBtn.Out -> Triple(Color.Transparent, k.ink, k.line)
        KBtn.Danger -> Triple(k.danger, Color.White, null)
        KBtn.Gold -> Triple(k.gold, Color(0xFF102A52), null)
    }
    val shape = RoundedCornerShape(if (small) 11.dp else 13.dp)
    Box(
        modifier
            .alpha(if (enabled) 1f else .5f)
            .defaultMinSize(minHeight = if (small) 34.dp else 42.dp)
            .clip(shape)
            .background(bg)
            .then(if (border != null) Modifier.border(BorderStroke(1.dp, border), shape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (small) 12.dp else 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (icon != null) KIcon(icon, tint = fg, size = if (small) 16.dp else 20.dp)
            Text(text, style = baseText().copy(color = fg, fontWeight = FontWeight.SemiBold, fontSize = if (small) 12.8.sp else 16.sp), textAlign = TextAlign.Center)
        }
    }
}

/** .lnk */
@Composable
fun KLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick).padding(vertical = 2.dp),
        style = baseText().copy(color = LocalK.current.blue, fontSize = 13.4.sp, fontWeight = FontWeight.SemiBold),
    )
}

private val METER_COLORS = listOf(0xFFC0392B, 0xFFE0792B, 0xFFD9A52A, 0xFF4AA3DF, 0xFF1F8A6B).map { Color(it) }
private val METER_LABELS = listOf("ضعيفة جداً", "ضعيفة", "متوسطة", "جيدة", "قوية")

/** .field: label + input (+ عين كلمة المرور + مقياس القوة) + رسالة الخطأ */
@Composable
fun KField(
    label: String, value: String, onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier, error: String? = null, ltr: Boolean = true,
    password: Boolean = false, meter: Boolean = false, readOnly: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text, imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null, maxLength: Int = Int.MAX_VALUE, codeStyle: Boolean = false,
) {
    val k = LocalK.current
    var show by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, style = baseText().copy(color = k.muted, fontSize = 12.8.sp, lineHeight = 20.sp))
        Box(Modifier.fillMaxWidth().clip(shape).background(k.card).border(1.dp, k.line, shape)) {
            val ts = baseText().copy(
                fontSize = if (codeStyle) 24.sp else 16.sp,
                fontFamily = if (codeStyle) androidx.compose.ui.text.font.FontFamily.SansSerif else LocalFonts.current.plex,
                textAlign = if (codeStyle) TextAlign.Center else if (ltr) TextAlign.Left else TextAlign.Start,
                textDirection = if (ltr) TextDirection.Ltr else TextDirection.Rtl,
                letterSpacing = if (codeStyle) 12.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
            )
            BasicTextField(
                value = value,
                onValueChange = { if (it.length <= maxLength) onValueChange(it) },
                singleLine = true, readOnly = readOnly, textStyle = ts,
                cursorBrush = SolidColor(k.blue),
                visualTransformation = if (password && !show) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (password) KeyboardType.Password else keyboardType, imeAction = imeAction,
                    autoCorrectEnabled = false,
                ),
                keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
                modifier = Modifier.fillMaxWidth().padding(start = if (password) 46.dp else 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            )
            if (password) {
                Box(
                    Modifier.align(Alignment.CenterStart).padding(start = 5.dp).size(36.dp).clip(RoundedCornerShape(10.dp))
                        .clickable { show = !show },
                    contentAlignment = Alignment.Center,
                ) { KIcon(if (show) KIcons.eyeoff else KIcons.eye, tint = k.muted) }
            }
        }
        if (meter) {
            val sc = if (value.isEmpty()) 0 else Validators.pwScore(value)
            val frac by animateFloatAsState(if (value.isEmpty()) 0f else (sc + 1) * .2f, tween(200), label = "m")
            val col by animateColorAsState(METER_COLORS[sc], tween(200), label = "mc")
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(k.line)) {
                Box(Modifier.fillMaxWidth(frac).height(6.dp).background(col))
            }
            Text(
                if (value.isEmpty()) "٨ أحرف على الأقل، وتشمل حرفاً ورقماً" else "قوة كلمة المرور: " + METER_LABELS[sc],
                style = baseText().copy(color = k.muted, fontSize = 11.84.sp, lineHeight = 19.sp),
            )
        }
        if (!error.isNullOrBlank()) Text(error, style = baseText().copy(color = k.danger, fontSize = 12.16.sp, lineHeight = 19.sp))
        else Spacer(Modifier.height(0.dp))
    }
}
