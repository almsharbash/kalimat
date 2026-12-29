package com.kalimat.app.ui.common

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.graphics.Color
import com.kalimat.app.util.CharClasses

private val RICH = Regex("(#[" + CharClasses.L + CharClasses.N + "_]+|https?://[^\\s<]+|(?:^|\\s)@[a-zA-Z0-9_.]{3,20})")

/** richText(): وسوم (#) وروابط وإشارات (@) بلون وسماكة .ptext a / .men */
fun richText(text: String, blue: Color, onTag: (String) -> Unit): AnnotatedString = buildAnnotatedString {
    val style = SpanStyle(color = blue, fontWeight = FontWeight.SemiBold)
    var last = 0
    for (m in RICH.findAll(text)) {
        append(text.substring(last, m.range.first))
        val part = m.value
        when {
            part.startsWith("#") -> withLink(
                LinkAnnotation.Clickable("tag", TextLinkStyles(style)) { onTag(part.drop(1)) },
            ) { append(part) }
            part.startsWith("http") -> withLink(LinkAnnotation.Url(part, TextLinkStyles(style))) { append(part) }
            else -> { // إشارة @
                val lead = part.takeWhile { it.isWhitespace() }
                append(lead)
                withStyle(style) { append(part.drop(lead.length)) }
            }
        }
        last = m.range.last + 1
    }
    append(text.substring(last))
}
