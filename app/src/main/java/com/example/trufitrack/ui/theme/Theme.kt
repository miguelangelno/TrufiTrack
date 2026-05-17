package com.example.trufitrack.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = TrufiBlue,
    onPrimary = Color.White,
    primaryContainer = TrufiBlueContainer,
    onPrimaryContainer = TrufiBlueDark,
    secondary = TrufiOrange,
    onSecondary = Color.White,
    secondaryContainer = TrufiOrangeContainer,
    onSecondaryContainer = Color(0xFF3E1F00),
    tertiary = TrufiTeal,
    onTertiary = Color.White,
    tertiaryContainer = TrufiTealContainer,
    onTertiaryContainer = Color(0xFF003D38),
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = SurfaceLight,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondary,
    outline = DividerColor,
    error = StatusRejected,
    onError = Color.White,
    errorContainer = StatusRejectedContainer,
    onErrorContainer = Color(0xFF410002),
)

private val DarkColorScheme = darkColorScheme(
    primary = TrufiBlueDarkTheme,
    onPrimary = Color(0xFF003087),
    primaryContainer = TrufiBlueDark,
    onPrimaryContainer = TrufiBlueContainer,
    secondary = TrufiOrangeDarkTheme,
    onSecondary = Color(0xFF4A2800),
    background = BackgroundDark,
    onBackground = Color(0xFFE6EDF3),
    surface = SurfaceDark,
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = Color(0xFF8B949E),
    outline = Color(0xFF2A3447),
    error = Color(0xFFFF7B72),
    onError = Color(0xFF690005),
)

@Composable
fun TrufiTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TrufiTypography,
        content = content
    )
}
