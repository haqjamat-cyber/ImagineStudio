package com.imaginestudio.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

object StudioPalette {
    val GoldLight = Color(0xFFF6D97C)
    val GoldMain = Color(0xFFE0AE3E)
    val GoldDeep = Color(0xFFB37D1E)
    val Emerald = Color(0xFF10B981)
    val EmeraldSoft = Color(0xFF34D399)
}

private val LuxuryDarkColors = darkColorScheme(
    primary = Color(0xFFFAFAFA),
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF1F1F26),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFE0AE3E),
    onSecondary = Color(0xFF120D02),
    secondaryContainer = Color(0xFF1B1914),
    onSecondaryContainer = Color(0xFFF6D97C),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF0C0C10),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF16161C),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF262630),
    outlineVariant = Color(0xFF1A1A22),
    error = Color(0xFFFB7185),
    onError = Color(0xFF09090B)
)

private val LuxuryLightColors = lightColorScheme(
    primary = Color(0xFF0F1014),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8E9EE),
    onPrimaryContainer = Color(0xFF0F1014),
    secondary = Color(0xFFC08A22),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFAF3E0),
    onSecondaryContainer = Color(0xFF7D560A),
    background = Color(0xFFF4F5F8),
    onBackground = Color(0xFF0F1014),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F1014),
    surfaceVariant = Color(0xFFF1F2F6),
    onSurfaceVariant = Color(0xFF646875),
    outline = Color(0xFFE2E4EC),
    outlineVariant = Color(0xFFECEEF4),
    error = Color(0xFFE11D48),
    onError = Color(0xFFFFFFFF)
)

private val StudioTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        letterSpacing = (-0.6).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun ImagineStudioTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = if (darkTheme) LuxuryDarkColors else LuxuryLightColors,
        typography = StudioTypography,
        content = content
    )
}
