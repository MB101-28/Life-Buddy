package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.model.FontScaleLevel
import com.example.model.ThemeId
import com.example.model.ThemeMode

val LocalWellnessPalette = staticCompositionLocalOf {
    wellnessPaletteFor(ThemeId.FOREST_MINT, isDark = false)
}

val LifeBuddyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LifeBuddyTheme(
    themeId: ThemeId = ThemeId.FOREST_MINT,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    fontScaleLevel: FontScaleLevel = FontScaleLevel.NORMAL,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) darkSchemeFor(themeId) else lightSchemeFor(themeId)
    val wellnessPalette = wellnessPaletteFor(themeId, isDark)
    val typography = buildLifeBuddyTypography(fontScaleLevel)

    CompositionLocalProvider(LocalWellnessPalette provides wellnessPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = LifeBuddyShapes,
            content = content
        )
    }
}
