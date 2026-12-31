package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AppThemeMode(val storageKey: String, val arabicLabel: String) {
    LIGHT("light", "فاتح"),
    DARK("dark", "داكن"),
    SYSTEM("system", "حسب النظام");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: LIGHT
    }
}

val LocalHarajIsDark = staticCompositionLocalOf { false }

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

private val HarajDarkColorScheme = darkColorScheme(
    primary = Color(0xFF38A1F3),
    onPrimary = Color.White,
    primaryContainer = HarajDarkBlueSoft,
    onPrimaryContainer = Color(0xFF93C5FD),
    secondary = Color(0xFF22C57A),
    onSecondary = Color(0xFF042617),
    secondaryContainer = HarajDarkGreenSoft,
    onSecondaryContainer = Color(0xFF6EE7B7),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color(0xFF2B1803),
    tertiaryContainer = HarajDarkAmberSoft,
    onTertiaryContainer = Color(0xFFFCD34D),
    background = HarajDarkBackground,
    onBackground = HarajDarkTextPrimary,
    surface = HarajDarkSurface,
    onSurface = HarajDarkTextPrimary,
    surfaceVariant = HarajDarkSurfaceMuted,
    onSurfaceVariant = HarajDarkTextSecondary,
    outline = HarajDarkDivider,
    outlineVariant = Color(0xFF25303C),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF4C1D1D),
    onErrorContainer = Color(0xFFFECACA)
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
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    // Force full Arabic RTL layout direction across the entire app
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalHarajIsDark provides isDark
    ) {
        MaterialTheme(
            colorScheme = if (isDark) HarajDarkColorScheme else HarajLightColorScheme,
            typography = Typography,
            shapes = HarajShapes,
            content = content
        )
    }
}
