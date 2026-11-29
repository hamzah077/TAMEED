package com.gothmi.tameed.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gothmi.tameed.R

/** ألوان البرنامج نفسها (style.css). */
object Tm {
    val ink = Color(0xFF16202A)
    val inkSoft = Color(0xFF5A6B7B)
    val muted = Color(0xFF8A99A8)
    val line = Color(0xFFD7DEE5)
    val lineSoft = Color(0xFFEAEFF3)
    val bg = Color(0xFFEEF1F4)
    val panel = Color(0xFFFFFFFF)
    val panelSoft = Color(0xFFF7F9FA)
    val navy = Color(0xFF0F3D6B)
    val navySoft = Color(0xFFE2E9F0)
    val gold = Color(0xFFF2B84B)
    val goldSoft = Color(0xFFFDF3E2)
    val good = Color(0xFF1F8A55)
    val goodSoft = Color(0xFFE4F4EC)
    val warn = Color(0xFFA06111)
    val warnSoft = Color(0xFFFDF3E2)
    val danger = Color(0xFFA52A2A)
    val dangerSoft = Color(0xFFFBECEC)
    val thBg = Color(0xFFEFF3F6)
    val outbidBg = Color(0xFFFBE3E0)
    val outbidInk = Color(0xFF9A3227)
    val whatsapp = Color(0xFF1FA855)

    /** ألوان حالة الطلب كما في البرنامج: draft/cmp/wait/appr/done */
    fun tone(t: String): Pair<Color, Color> = when (t) {
        "cmp" -> Pair(Color(0xFF0F3D6B), Color(0xFFE2E9F0))
        "wait" -> Pair(Color(0xFFA06111), Color(0xFFFDF3E2))
        "appr" -> Pair(Color(0xFF15683C), Color(0xFFE3F1E8))
        "done" -> Pair(Color(0xFF0A6058), Color(0xFFDDF0ED))
        else -> Pair(Color(0xFF5A6B7B), Color(0xFFEEF1F4))
    }
}

val Plex = FontFamily(
    Font(R.font.plex_regular, FontWeight.Normal),
    Font(R.font.plex_medium, FontWeight.Medium),
    Font(R.font.plex_semibold, FontWeight.SemiBold),
    Font(R.font.plex_bold, FontWeight.Bold),
)

val Riyal = FontFamily(Font(R.font.saudi_riyal, FontWeight.Normal))

private fun st(size: Int, weight: FontWeight = FontWeight.Normal, line: Int = (size * 1.5).toInt()) =
    TextStyle(fontFamily = Plex, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, color = Tm.ink)

private val TmTypography = Typography(
    displaySmall = st(30, FontWeight.Bold),
    headlineMedium = st(24, FontWeight.Bold),
    headlineSmall = st(20, FontWeight.Bold),
    titleLarge = st(18, FontWeight.Bold),
    titleMedium = st(16, FontWeight.SemiBold),
    titleSmall = st(14, FontWeight.SemiBold),
    bodyLarge = st(15),
    bodyMedium = st(14),
    bodySmall = st(12),
    labelLarge = st(14, FontWeight.SemiBold),
    labelMedium = st(12, FontWeight.Medium),
    labelSmall = st(11, FontWeight.Medium),
)

private val TmColors = lightColorScheme(
    primary = Tm.navy,
    onPrimary = Color.White,
    primaryContainer = Tm.navySoft,
    onPrimaryContainer = Tm.navy,
    secondary = Tm.gold,
    onSecondary = Tm.ink,
    background = Tm.bg,
    onBackground = Tm.ink,
    surface = Tm.panel,
    onSurface = Tm.ink,
    surfaceVariant = Tm.panelSoft,
    onSurfaceVariant = Tm.inkSoft,
    surfaceContainer = Tm.panel,
    surfaceContainerHigh = Tm.panel,
    surfaceContainerHighest = Tm.panelSoft,
    surfaceContainerLow = Tm.panel,
    outline = Tm.line,
    outlineVariant = Tm.lineSoft,
    error = Tm.danger,
)

private val TmShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun TameedTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TmColors, typography = TmTypography, shapes = TmShapes) {
        // البرنامج عربي: من اليمين إلى اليسار دائما
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            content()
        }
    }
}
