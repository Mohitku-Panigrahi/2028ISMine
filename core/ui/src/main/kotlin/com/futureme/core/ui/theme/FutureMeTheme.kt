package com.futureme.core.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.futureme.core.ui.R

object FutureMeColors {
    val VoidObsidian = Color(0xFF06070B)
    val VoidPanel = Color(0xFF0E1019)
    val GlassSurface = Color(0xCC131624)
    val Night = Color(0xFF0B0D14)
    val Obsidian = Color(0xFF06070B)
    val Panel = Color(0xFF10131F)
    val Paper = Color(0xFFF1F5F9)
    val Signal = Color(0xFFF59E0B)       // Forged Gold
    val Promise = Color(0xFF22D3EE)      // Tactical Cyan
    val Rest = Color(0xFFA78BFA)         // Electric Violet
    val DarkCrimson = Color(0xFFE11D48)  // Ember Crimson
    val EmeraldGlow = Color(0xFF10B981)
    val MutedSlate = Color(0xFF94A3B8)
    val LightPanel = Color(0xFFFFFFFF)
    val LightInk = Color(0xFF14213D)
    val LightSecondaryInk = Color(0xFF475569)
}

private val FutureMeDarkScheme = darkColorScheme(
    primary = FutureMeColors.Signal,
    onPrimary = FutureMeColors.VoidObsidian,
    secondary = FutureMeColors.Promise,
    onSecondary = FutureMeColors.VoidObsidian,
    tertiary = FutureMeColors.Rest,
    onTertiary = FutureMeColors.VoidObsidian,
    background = FutureMeColors.VoidObsidian,
    onBackground = FutureMeColors.Paper,
    surface = FutureMeColors.VoidPanel,
    onSurface = FutureMeColors.Paper,
    surfaceVariant = Color(0xFF181C2E),
    onSurfaceVariant = FutureMeColors.MutedSlate,
    outline = FutureMeColors.Paper.copy(alpha = 0.12f),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val FutureMeLightScheme = lightColorScheme(
    primary = FutureMeColors.Night,
    onPrimary = Color.White,
    secondary = Color(0xFF2563EB),
    onSecondary = Color.White,
    tertiary = Color(0xFF6D28D9),
    onTertiary = Color.White,
    background = FutureMeColors.Paper,
    onBackground = FutureMeColors.LightInk,
    surface = FutureMeColors.LightPanel,
    onSurface = FutureMeColors.LightInk,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = FutureMeColors.LightSecondaryInk,
    outline = FutureMeColors.LightInk.copy(alpha = 0.12f)
)

val DisplayFontFamily = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_bold, FontWeight.Bold)
)

val BodyFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold)
)

val FutureMeTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    )
)

val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun FutureMeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotionOverride: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val animatorScale = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    val reducedMotion = reducedMotionOverride || animatorScale == 0f

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = if (darkTheme) FutureMeDarkScheme else FutureMeLightScheme,
            typography = FutureMeTypography,
            content = content
        )
    }
}
