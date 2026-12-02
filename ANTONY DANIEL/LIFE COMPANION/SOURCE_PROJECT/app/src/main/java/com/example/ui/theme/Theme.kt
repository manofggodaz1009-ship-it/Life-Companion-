package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val id: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromId(id: String): AppThemeMode = entries.find { it.id == id } ?: DARK
    }
}

enum class AppColorTheme(val id: String, val accent: Color, val dimAccent: Color) {
    ROYAL_GOLD("gold", LuxuryGold, LuxuryGoldDim),
    OBSIDIAN_EMERALD("emerald", EmeraldAccent, EmeraldDim),
    MIDNIGHT_SAPPHIRE("sapphire", SapphireAccent, SapphireDim),
    CRIMSON_VELVET("crimson", CrimsonAccent, CrimsonDim);

    companion object {
        fun fromId(id: String): AppColorTheme = entries.find { it.id == id } ?: ROYAL_GOLD
    }
}

@Immutable
data class AppColors(
    val background: Color,
    val cardBackground: Color,
    val elevatedSurface: Color,
    val accent: Color,
    val accentBright: Color,
    val accentDim: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val border: Color,
    val isDark: Boolean
)

val LocalAppColors = staticCompositionLocalOf {
    AppColors(
        background = LuxuryBackground,
        cardBackground = LuxuryCardBackground,
        elevatedSurface = LuxuryElevatedSurface,
        accent = LuxuryGold,
        accentBright = LuxuryGoldBright,
        accentDim = LuxuryGoldDim,
        primaryText = LuxuryPrimaryText,
        secondaryText = LuxurySecondaryText,
        border = LuxuryBorder,
        isDark = true
    )
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LifeCompanionTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    colorTheme: AppColorTheme = AppColorTheme.ROYAL_GOLD,
    textScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val accent = if (!isDark && colorTheme == AppColorTheme.ROYAL_GOLD) LightGold else colorTheme.accent
    val accentBright = if (colorTheme == AppColorTheme.ROYAL_GOLD) LuxuryGoldBright else accent.copy(alpha = 0.85f)

    val appColors = if (isDark) {
        AppColors(
            background = LuxuryBackground,
            cardBackground = LuxuryCardBackground,
            elevatedSurface = LuxuryElevatedSurface,
            accent = accent,
            accentBright = accentBright,
            accentDim = colorTheme.dimAccent,
            primaryText = LuxuryPrimaryText,
            secondaryText = LuxurySecondaryText,
            border = if (colorTheme == AppColorTheme.ROYAL_GOLD) LuxuryBorder else accent.copy(alpha = 0.25f),
            isDark = true
        )
    } else {
        AppColors(
            background = LightBackground,
            cardBackground = LightCardBackground,
            elevatedSurface = LightElevatedSurface,
            accent = accent,
            accentBright = accent,
            accentDim = colorTheme.dimAccent,
            primaryText = LightPrimaryText,
            secondaryText = LightSecondaryText,
            border = LightBorder,
            isDark = false
        )
    }

    val m3Scheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF080808),
            primaryContainer = colorTheme.dimAccent,
            onPrimaryContainer = LuxuryPrimaryText,
            secondary = accentBright,
            onSecondary = Color(0xFF080808),
            background = LuxuryBackground,
            onBackground = LuxuryPrimaryText,
            surface = LuxuryCardBackground,
            onSurface = LuxuryPrimaryText,
            surfaceVariant = LuxuryElevatedSurface,
            onSurfaceVariant = LuxurySecondaryText,
            outline = appColors.border,
            error = ErrorRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.16f),
            onPrimaryContainer = LightPrimaryText,
            secondary = accent,
            onSecondary = Color.White,
            background = LightBackground,
            onBackground = LightPrimaryText,
            surface = LightCardBackground,
            onSurface = LightPrimaryText,
            surfaceVariant = LightElevatedSurface,
            onSurfaceVariant = LightSecondaryText,
            outline = LightBorder,
            error = ErrorRed,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = scaledTypography(textScale),
            shapes = AppShapes,
            content = content
        )
    }
}
