package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val HarajLightColorScheme = lightColorScheme(
    primary = HarajBlue,
    onPrimary = Color.White,
    primaryContainer = HarajBlueSoft,
    onPrimaryContainer = HarajBlueDark,
    secondary = HarajPriceGreen,
    onSecondary = Color.White,
    secondaryContainer = HarajPriceGreenSoft,
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = HarajPinnedAmber,
    onTertiary = Color.White,
    tertiaryContainer = HarajPinnedSoft,
    onTertiaryContainer = Color(0xFF92400E),
    background = HarajBackground,
    onBackground = HarajTextPrimary,
    surface = HarajSurface,
    onSurface = HarajTextPrimary,
    surfaceVariant = HarajSurfaceMuted,
    onSurfaceVariant = HarajTextSecondary,
    outline = HarajDivider,
    outlineVariant = Color(0xFFEDF1F5),
    error = HarajDanger,
    onError = Color.White,
    errorContainer = HarajDangerSoft,
    onErrorContainer = Color(0xFF991B1B)
)

val HarajShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HarajAlAhsaTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            }
        }
    }

    // Force full Arabic RTL layout direction across the entire app
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = HarajLightColorScheme,
            typography = Typography,
            shapes = HarajShapes,
            content = content
        )
    }
}
