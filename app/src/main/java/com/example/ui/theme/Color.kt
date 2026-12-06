package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Apple-inspired minimalist base tokens
val ObsidianBlack = Color(0xFF000000)
val CharcoalSurface = Color(0xFF141417)
val CharcoalElevated = Color(0xFF1C1C21)
val DarkTextPrimary = Color(0xFFF5F5F7)
val DarkTextSecondary = Color(0xFF8E8E93)
val DarkTextTertiary = Color(0xFF636366)

val PorcelainWhite = Color(0xFFF2F2F7)
val AlabasterSurface = Color(0xFFFFFFFF)
val WarmNeutralElevated = Color(0xFFE5E5EA)
val LightTextPrimary = Color(0xFF1C1C1E)
val LightTextSecondary = Color(0xFF6E6E73)
val LightTextTertiary = Color(0xFF8E8E93)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class AccentPreset(
    val displayName: String,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkContainer: Color,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightContainer: Color
) {
    SAPPHIRE(
        displayName = "Blue",
        darkPrimary = Color(0xFF0A84FF),
        darkOnPrimary = Color(0xFFFFFFFF),
        darkContainer = Color(0xFF10243C),
        lightPrimary = Color(0xFF007AFF),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFE1F0FF)
    ),
    TITANIUM(
        displayName = "Graphite",
        darkPrimary = Color(0xFFAEAEB2),
        darkOnPrimary = Color(0xFF000000),
        darkContainer = Color(0xFF242428),
        lightPrimary = Color(0xFF58585E),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFE8E8ED)
    ),
    EMERALD(
        displayName = "Green",
        darkPrimary = Color(0xFF30D158),
        darkOnPrimary = Color(0xFF00210A),
        darkContainer = Color(0xFF11291A),
        lightPrimary = Color(0xFF248A3D),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFDDF5E4)
    ),
    AMBER(
        displayName = "Amber",
        darkPrimary = Color(0xFFFF9F0A),
        darkOnPrimary = Color(0xFF261600),
        darkContainer = Color(0xFF33230C),
        lightPrimary = Color(0xFFD97706),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFFFF0D9)
    ),
    ROSE(
        displayName = "Rose",
        darkPrimary = Color(0xFFFF375F),
        darkOnPrimary = Color(0xFFFFFFFF),
        darkContainer = Color(0xFF38121B),
        lightPrimary = Color(0xFFD70040),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFFFE2E8)
    ),
    INDIGO(
        displayName = "Indigo",
        darkPrimary = Color(0xFF5E5CE6),
        darkOnPrimary = Color(0xFFFFFFFF),
        darkContainer = Color(0xFF1D1C3D),
        lightPrimary = Color(0xFF5856D6),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFE6E5FF)
    );

    companion object {
        fun fromName(name: String?): AccentPreset =
            entries.firstOrNull { it.name == name } ?: SAPPHIRE
    }
}

enum class ActivityCategory(
    val displayName: String,
    val colorLong: Long
) {
    DEEP_WORK("Focus", 0xFF0A84FF),
    HEALTH("Health", 0xFF30D158),
    LEARNING("Study", 0xFF5E5CE6),
    ROUTINE("Routine", 0xFF8E8E93),
    PERSONAL("Personal", 0xFFFF9F0A),
    MEETING("Meeting", 0xFF32ADE6),
    REST("Rest", 0xFFFF375F);

    val color: Color get() = Color(colorLong)

    companion object {
        fun fromName(name: String?): ActivityCategory =
            entries.firstOrNull { it.name == name || it.displayName.equals(name, ignoreCase = true) }
                ?: DEEP_WORK
    }
}

@Immutable
data class GlassPalette(
    val isDark: Boolean,
    val canvasBackground: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassDrawerSurface: Color,
    val specularTopBorder: Color,
    val specularBottomBorder: Color,
    val hairlineDivider: Color,
    val subtleFill: Color,
    val shadowColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color
)

val LocalGlassPalette = staticCompositionLocalOf {
    DarkGlassPalette(AccentPreset.SAPPHIRE)
}

fun DarkGlassPalette(accent: AccentPreset): GlassPalette = GlassPalette(
    isDark = true,
    canvasBackground = ObsidianBlack,
    glassSurface = Color(0xB818181C),
    glassSurfaceElevated = Color(0xD4202026),
    glassDrawerSurface = Color(0xEB141418),
    specularTopBorder = Color(0x24FFFFFF),
    specularBottomBorder = Color(0x08FFFFFF),
    hairlineDivider = Color(0x16FFFFFF),
    subtleFill = Color(0x14FFFFFF),
    shadowColor = Color(0x52000000),
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textTertiary = DarkTextTertiary,
    accent = accent.darkPrimary,
    accentSoft = accent.darkPrimary.copy(alpha = 0.16f),
    positive = Color(0xFF30D158),
    warning = Color(0xFFFF9F0A),
    danger = Color(0xFFFF453A)
)

fun LightGlassPalette(accent: AccentPreset): GlassPalette = GlassPalette(
    isDark = false,
    canvasBackground = PorcelainWhite,
    glassSurface = Color(0xD9FFFFFF),
    glassSurfaceElevated = Color(0xF2FFFFFF),
    glassDrawerSurface = Color(0xF5F7F7FA),
    specularTopBorder = Color(0xFFFFFFFF),
    specularBottomBorder = Color(0x12000000),
    hairlineDivider = Color(0x12000000),
    subtleFill = Color(0x0B000000),
    shadowColor = Color(0x12000000),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textTertiary = LightTextTertiary,
    accent = accent.lightPrimary,
    accentSoft = accent.lightPrimary.copy(alpha = 0.11f),
    positive = Color(0xFF248A3D),
    warning = Color(0xFFD97706),
    danger = Color(0xFFFF3B30)
)
