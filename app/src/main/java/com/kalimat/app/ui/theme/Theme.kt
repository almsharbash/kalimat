package com.kalimat.app.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

/** متغيرات CSS (:root و [data-theme=dark]) بنفس القيم حرفياً. */
data class KColors(
    val bg: Color, val card: Color, val card2: Color, val ink: Color, val muted: Color,
    val line: Color, val blue: Color, val blueD: Color, val btn: Color, val btnH: Color,
    val soft: Color, val gold: Color, val goldD: Color, val danger: Color, val ok: Color,
    val top1: Color, val top2: Color, val isDark: Boolean,
)

val LightK = KColors(
    bg = Color(0xFFEAF2FC), card = Color(0xFFFFFFFF), card2 = Color(0xFFF2F7FD), ink = Color(0xFF14263D),
    muted = Color(0xFF566B86), line = Color(0xFFD8E4F2), blue = Color(0xFF2563B0), blueD = Color(0xFF16407C),
    btn = Color(0xFF2563B0), btnH = Color(0xFF1B4A86), soft = Color(0xFFE1EDFB), gold = Color(0xFFF4B942),
    goldD = Color(0xFF8A5A00), danger = Color(0xFFC0392B), ok = Color(0xFF1F8A6B),
    top1 = Color(0xFF15407A), top2 = Color(0xFF0B2858), isDark = false,
)
val DarkK = KColors(
    bg = Color(0xFF07142A), card = Color(0xFF0E2341), card2 = Color(0xFF12294B), ink = Color(0xFFE8F0FC),
    muted = Color(0xFF9BB0CC), line = Color(0xFF1C3861), blue = Color(0xFF6DB0F5), blueD = Color(0xFFA8CDFA),
    btn = Color(0xFF2F78D0), btnH = Color(0xFF3C8DE6), soft = Color(0xFF14305A), gold = Color(0xFFF4B942),
    goldD = Color(0xFFF4B942), danger = Color(0xFFFF8A7A), ok = Color(0xFF53D1AE),
    top1 = Color(0xFF0F2D5C), top2 = Color(0xFF0A2146), isDark = true,
)

val LocalK = staticCompositionLocalOf { LightK }

class KFonts(val plex: FontFamily, val manrope: FontFamily)

private fun load(ctx: Context, path: String, w: FontWeight): Font? =
    runCatching { ctx.assets.open(path).close(); Font(ctx.assets, path, w) }.getOrNull()

/** يحمّل الخطوط من assets/fonts إن وُجدت (انظر README)، وإلا يستخدم خط النظام. */
fun buildFonts(ctx: Context): KFonts {
    val plex = listOfNotNull(
        load(ctx, "fonts/IBMPlexSansArabic-Regular.ttf", FontWeight.Normal),
        load(ctx, "fonts/IBMPlexSansArabic-Medium.ttf", FontWeight.Medium),
        load(ctx, "fonts/IBMPlexSansArabic-SemiBold.ttf", FontWeight.SemiBold),
        load(ctx, "fonts/IBMPlexSansArabic-Bold.ttf", FontWeight.Bold),
    )
    val man = listOfNotNull(
        load(ctx, "fonts/Manrope-Bold.ttf", FontWeight.Bold),
        load(ctx, "fonts/Manrope-ExtraBold.ttf", FontWeight.ExtraBold),
    )
    return KFonts(
        plex = if (plex.isEmpty()) FontFamily.Default else FontFamily(plex),
        manrope = if (man.isEmpty()) FontFamily.SansSerif else FontFamily(man),
    )
}

val LocalFonts = staticCompositionLocalOf { KFonts(FontFamily.Default, FontFamily.SansSerif) }

@Composable
fun KalimatTheme(content: @Composable () -> Unit) {
    val prefs = com.kalimat.app.KalimatApp.instance.prefs
    val theme by prefs.theme.collectAsState()
    val fs by prefs.fs.collectAsState()
    val dark = theme == "dark" || (theme == "auto" && isSystemInDarkTheme())
    val mult = when (fs) { "s" -> 15f / 16f; "l" -> 18f / 16f; else -> 1f }
    val k = if (dark) DarkK else LightK
    val ctx = LocalContext.current
    val fonts = androidx.compose.runtime.remember { buildFonts(ctx) }
    val scheme = if (dark) darkColorScheme(primary = k.btn, background = k.bg, surface = k.card, onSurface = k.ink)
    else lightColorScheme(primary = k.btn, background = k.bg, surface = k.card, onSurface = k.ink)
    CompositionLocalProvider(
        LocalK provides k,
        LocalFonts provides fonts,
        LocalLayoutDirection provides LayoutDirection.Rtl, // dir="rtl" في النسخة الأصلية
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(androidx.compose.ui.platform.LocalDensity.current.density, androidx.compose.ui.platform.LocalDensity.current.fontScale * mult),
    ) {
        MaterialTheme(colorScheme = scheme) { content() }
    }
}

/** النص الأساسي: IBM Plex Sans Arabic، 16sp، ارتفاع سطر 1.6 */
@Composable
fun baseText(): TextStyle = TextStyle(
    fontFamily = LocalFonts.current.plex, color = LocalK.current.ink,
    fontSize = 16.sp,
    lineHeight = 25.6.sp,
)
