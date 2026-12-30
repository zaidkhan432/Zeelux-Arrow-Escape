package com.example.arrowescape.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val DisplayFont = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold),
)

val BodyFont = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val MonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold),
)

/**
 * Minimalist dark-ink-on-white aesthetic inspired directly by the reference screenshots.
 */
object EscapeColors {
    val PureWhite = Color(0xFFFFFFFF)
    val SoftSurface = Color(0xFFF6F8FB)
    val InkNavy = Color(0xFF0F172A)
    val InkSoft = Color(0xFF475569)
    val InkMuted = Color(0xFF94A3B8)
    val LineDivider = Color(0xFFE2E8F0)

    // Hearts & blocked warning highlight matching Screenshot 1
    val HeartRed = Color(0xFFFF3B5C)
    val HeartLost = Color(0xFFCFD8EA)
    val ErrorRed = Color(0xFFFF3355)

    // Clean UI accents
    val AccentIndigo = Color(0xFF4F46E5)
    val AccentIndigoSoft = Color(0xFFEEF2FF)
    val SuccessEmerald = Color(0xFF10B981)
    val SuccessEmeraldSoft = Color(0xFFD1FAE5)
    val StarGold = Color(0xFFF59E0B)
    val HintBlue = Color(0xFF0284C7)

    val Confetti = listOf(
        Color(0xFF4F46E5),
        Color(0xFFFF3B5C),
        Color(0xFF10B981),
        Color(0xFFF59E0B),
        Color(0xFF0EA5E9),
        Color(0xFF8B5CF6),
    )
}

private val LightColors = lightColorScheme(
    primary = EscapeColors.InkNavy,
    onPrimary = Color.White,
    primaryContainer = EscapeColors.AccentIndigoSoft,
    onPrimaryContainer = EscapeColors.InkNavy,
    secondary = EscapeColors.AccentIndigo,
    onSecondary = Color.White,
    background = EscapeColors.PureWhite,
    onBackground = EscapeColors.InkNavy,
    surface = EscapeColors.PureWhite,
    onSurface = EscapeColors.InkNavy,
    surfaceVariant = EscapeColors.SoftSurface,
    onSurfaceVariant = EscapeColors.InkSoft,
    outline = EscapeColors.LineDivider,
    error = EscapeColors.ErrorRed,
    onError = Color.White,
)

private val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 36.sp, letterSpacing = (-0.8).sp),
    headlineLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyLarge = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Bold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
)

@Composable
fun ZeeLuxEscapeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        content = content,
    )
}
