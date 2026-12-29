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
    val VoidObsidian = Color(0xFF0A0C0B)
    val VoidPanel = Color(0xFF121614)
    val GlassSurface = Color(0xCC141816)
    val Night = Color(0xFF0D110F)
    val Obsidian = Color(0xFF0A0C0B)
    val Panel = Color(0xFF141816)
    val Paper = Color(0xFFE8E0CE)
    val Signal = Color(0xFFD4A359)       // Gold Smoke Flare
    val Promise = Color(0xFF34D399)      // Green Signal Flare
    val Rest = Color(0xFF5EEAD4)         // ODM / Titan-Eye Teal
    val DarkCrimson = Color(0xFFDC2626)  // Crimson Flare
    val EmeraldGlow = Color(0xFF2D6A4F)  // Scout Emerald
    val MutedSlate = Color(0xFF9BA69B)
    val LightPanel = Color(0xFFFFFFFF)
    val LightInk = Color(0xFF14213D)
    val LightSecondaryInk = Color(0xFF475569)
}

object AotColors {
    val SurveyObsidian = Color(0xFF0A0C0B)
    val GunmetalPanel = Color(0xCC141816)
    val SteelSurface = Color(0xFF1C221F)
    val SteelHairline = Color(0xFF425049)
    val Parchment = Color(0xFFE8E0CE)
    val MutedSage = Color(0xFF9BA69B)
    val ScoutEmerald = Color(0xFF2D6A4F)
    val GreenFlare = Color(0xFF34D399)
    val GoldFlare = Color(0xFFD4A359)
    val CrimsonFlare = Color(0xFFDC2626)
    val TitanEyeCyan = Color(0xFF5EEAD4)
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
    surfaceVariant = AotColors.SteelSurface,
    onSurfaceVariant = FutureMeColors.MutedSlate,
    outline = AotColors.SteelHairline,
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
    displayLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    ),
    displaySmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp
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
    titleSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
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
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp,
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
