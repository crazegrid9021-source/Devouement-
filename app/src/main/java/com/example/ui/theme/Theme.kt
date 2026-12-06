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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val DevouementShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DevouementTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.SAPPHIRE,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentPreset.darkPrimary,
            onPrimary = accentPreset.darkOnPrimary,
            primaryContainer = accentPreset.darkContainer,
            onPrimaryContainer = DarkTextPrimary,
            secondary = Color(0xFF9EA8BA),
            onSecondary = ObsidianBlack,
            secondaryContainer = Color(0xFF1F2430),
            onSecondaryContainer = DarkTextPrimary,
            tertiary = Color(0xFF7DD3FC),
            background = ObsidianBlack,
            onBackground = DarkTextPrimary,
            surface = CharcoalSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = CharcoalElevated,
            onSurfaceVariant = DarkTextSecondary,
            outline = Color(0x2EFFFFFF),
            outlineVariant = Color(0x18FFFFFF),
            error = Color(0xFFFF5C77),
            onError = Color(0xFF2B0610)
        )
    } else {
        lightColorScheme(
            primary = accentPreset.lightPrimary,
            onPrimary = accentPreset.lightOnPrimary,
            primaryContainer = accentPreset.lightContainer,
            onPrimaryContainer = LightTextPrimary,
            secondary = Color(0xFF545E70),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE7ECF4),
            onSecondaryContainer = LightTextPrimary,
            tertiary = Color(0xFF0284C7),
            background = PorcelainWhite,
            onBackground = LightTextPrimary,
            surface = AlabasterSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = WarmNeutralElevated,
            onSurfaceVariant = LightTextSecondary,
            outline = Color(0x2410131A),
            outlineVariant = Color(0x1410131A),
            error = Color(0xFFD12C51),
            onError = Color.White
        )
    }

    val glassPalette = if (darkTheme) DarkGlassPalette(accentPreset) else LightGlassPalette(accentPreset)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalGlassPalette provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DevouementTypography,
            shapes = DevouementShapes,
            content = content
        )
    }
}
