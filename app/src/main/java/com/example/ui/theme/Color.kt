package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.model.ThemeId

@Immutable
data class WellnessPalette(
    val heroStart: Color,
    val heroEnd: Color,
    val waterAccent: Color,
    val waterSoft: Color,
    val sleepAccent: Color,
    val sleepSoft: Color,
    val sunAccent: Color,
    val sunSoft: Color,
    val mintBadge: Color,
    val creamSurface: Color,
    val nightSkyTop: Color,
    val nightSkyBottom: Color,
    val nightCardSurface: Color,
    val nightTextPrimary: Color,
    val nightTextMuted: Color,
    val nightMoonGold: Color
)

fun lightSchemeFor(themeId: ThemeId): ColorScheme = when (themeId) {
    ThemeId.FOREST_MINT -> lightColorScheme(
        primary = Color(0xFF1B5E3A),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD8F3E3),
        onPrimaryContainer = Color(0xFF0A331D),
        secondary = Color(0xFF2E9E6E),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE4F6EC),
        onSecondaryContainer = Color(0xFF12422D),
        tertiary = Color(0xFF3E7CB1),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDCEEFF),
        onTertiaryContainer = Color(0xFF113554),
        background = Color(0xFFFAF8F2),
        onBackground = Color(0xFF16261D),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF16261D),
        surfaceVariant = Color(0xFFF3EFE4),
        onSurfaceVariant = Color(0xFF4B5E52),
        outline = Color(0xFFC9D4CB)
    )
    ThemeId.OCEAN_BLUE -> lightColorScheme(
        primary = Color(0xFF1464B8),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFD7E9FF),
        onPrimaryContainer = Color(0xFF062C56),
        secondary = Color(0xFF189AB4),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDDF5FA),
        onSecondaryContainer = Color(0xFF0A404D),
        tertiary = Color(0xFF2E9E6E),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDDF6EA),
        onTertiaryContainer = Color(0xFF0F3D29),
        background = Color(0xFFF6FAFE),
        onBackground = Color(0xFF102235),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF102235),
        surfaceVariant = Color(0xFFEBF3FC),
        onSurfaceVariant = Color(0xFF475C72),
        outline = Color(0xFFC4D7EA)
    )
    ThemeId.LAVENDER -> lightColorScheme(
        primary = Color(0xFF6B5CE7),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE9E6FF),
        onPrimaryContainer = Color(0xFF251A6E),
        secondary = Color(0xFF34A87F),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDDF7EC),
        onSecondaryContainer = Color(0xFF114431),
        tertiary = Color(0xFF4D88E5),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDCEBFF),
        onTertiaryContainer = Color(0xFF103165),
        background = Color(0xFFF6F4FD),
        onBackground = Color(0xFF1D1A33),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1D1A33),
        surfaceVariant = Color(0xFFEEEAF9),
        onSurfaceVariant = Color(0xFF565173),
        outline = Color(0xFFD5CEF0)
    )
    ThemeId.SUNSET_ORANGE -> lightColorScheme(
        primary = Color(0xFFD86228),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFE5D6),
        onPrimaryContainer = Color(0xFF592106),
        secondary = Color(0xFF2E8B57),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFDFF4E7),
        onSecondaryContainer = Color(0xFF123D24),
        tertiary = Color(0xFF3A7CA5),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDCF0FA),
        onTertiaryContainer = Color(0xFF11354B),
        background = Color(0xFFFFFAF4),
        onBackground = Color(0xFF2C1D14),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF2C1D14),
        surfaceVariant = Color(0xFFFAF0E6),
        onSurfaceVariant = Color(0xFF6B5344),
        outline = Color(0xFFE8D4C3)
    )
    ThemeId.ROSE_PINK -> lightColorScheme(
        primary = Color(0xFFC84B78),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFE0EC),
        onPrimaryContainer = Color(0xFF54142E),
        secondary = Color(0xFF2E9E6E),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE0F6EC),
        onSecondaryContainer = Color(0xFF11402B),
        tertiary = Color(0xFF5B7CE2),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFE1E8FF),
        onTertiaryContainer = Color(0xFF172B66),
        background = Color(0xFFFFF8FA),
        onBackground = Color(0xFF2B1721),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF2B1721),
        surfaceVariant = Color(0xFFFAEDF2),
        onSurfaceVariant = Color(0xFF6B4C5A),
        outline = Color(0xFFE8CCD8)
    )
    ThemeId.MINIMAL_WHITE -> lightColorScheme(
        primary = Color(0xFF23372C),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE8EFEA),
        onPrimaryContainer = Color(0xFF142119),
        secondary = Color(0xFF438A67),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE6F2EC),
        onSecondaryContainer = Color(0xFF153827),
        tertiary = Color(0xFF4778A8),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFE4EEF8),
        onTertiaryContainer = Color(0xFF132E47),
        background = Color(0xFFFCFCFA),
        onBackground = Color(0xFF181D1A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF181D1A),
        surfaceVariant = Color(0xFFF3F4F1),
        onSurfaceVariant = Color(0xFF555E58),
        outline = Color(0xFFD8DDD9)
    )
}

fun darkSchemeFor(themeId: ThemeId): ColorScheme = when (themeId) {
    ThemeId.FOREST_MINT -> darkColorScheme(
        primary = Color(0xFF6EE7B7),
        onPrimary = Color(0xFF072B1A),
        primaryContainer = Color(0xFF164A30),
        onPrimaryContainer = Color(0xFFC8F7E0),
        secondary = Color(0xFF34D399),
        onSecondary = Color(0xFF072A1C),
        secondaryContainer = Color(0xFF193C2B),
        onSecondaryContainer = Color(0xFFBEF5DC),
        tertiary = Color(0xFF7CC4FA),
        onTertiary = Color(0xFF0B2A42),
        tertiaryContainer = Color(0xFF193D59),
        onTertiaryContainer = Color(0xFFD0EAFF),
        background = Color(0xFF0E1A14),
        onBackground = Color(0xFFECF3EE),
        surface = Color(0xFF15241C),
        onSurface = Color(0xFFECF3EE),
        surfaceVariant = Color(0xFF1D3126),
        onSurfaceVariant = Color(0xFFAEC4B6),
        outline = Color(0xFF344E3F)
    )
    ThemeId.OCEAN_BLUE -> darkColorScheme(
        primary = Color(0xFF7CC0FF),
        onPrimary = Color(0xFF082644),
        primaryContainer = Color(0xFF15416E),
        onPrimaryContainer = Color(0xFFD6EAFF),
        secondary = Color(0xFF5CE1E6),
        onSecondary = Color(0xFF062E32),
        secondaryContainer = Color(0xFF144248),
        onSecondaryContainer = Color(0xFFC9F6F8),
        tertiary = Color(0xFF6EE7B7),
        onTertiary = Color(0xFF092A1C),
        tertiaryContainer = Color(0xFF164331),
        onTertiaryContainer = Color(0xFFC8F7E0),
        background = Color(0xFF0C1724),
        onBackground = Color(0xFFEAF2FA),
        surface = Color(0xFF132234),
        onSurface = Color(0xFFEAF2FA),
        surfaceVariant = Color(0xFF1A2F47),
        onSurfaceVariant = Color(0xFFA9C0D6),
        outline = Color(0xFF324D6B)
    )
    ThemeId.LAVENDER -> darkColorScheme(
        primary = Color(0xFFB3A9FF),
        onPrimary = Color(0xFF20165E),
        primaryContainer = Color(0xFF382C8A),
        onPrimaryContainer = Color(0xFFE7E3FF),
        secondary = Color(0xFF6EE7B7),
        onSecondary = Color(0xFF082B1B),
        secondaryContainer = Color(0xFF164631),
        onSecondaryContainer = Color(0xFFC8F7E0),
        tertiary = Color(0xFF8AB4FF),
        onTertiary = Color(0xFF0F2552),
        tertiaryContainer = Color(0xFF1E3C7A),
        onTertiaryContainer = Color(0xFFD9E7FF),
        background = Color(0xFF121024),
        onBackground = Color(0xFFEFEDFB),
        surface = Color(0xFF1A1733),
        onSurface = Color(0xFFEFEDFB),
        surfaceVariant = Color(0xFF252147),
        onSurfaceVariant = Color(0xFFB8B3D6),
        outline = Color(0xFF3E386B)
    )
    ThemeId.SUNSET_ORANGE -> darkColorScheme(
        primary = Color(0xFFFFAD7A),
        onPrimary = Color(0xFF471C04),
        primaryContainer = Color(0xFF703210),
        onPrimaryContainer = Color(0xFFFFE2D0),
        secondary = Color(0xFF6EE7B7),
        onSecondary = Color(0xFF072B1A),
        secondaryContainer = Color(0xFF164730),
        onSecondaryContainer = Color(0xFFC8F7E0),
        tertiary = Color(0xFF7CC4FA),
        onTertiary = Color(0xFF0B2A42),
        tertiaryContainer = Color(0xFF193D59),
        onTertiaryContainer = Color(0xFFD0EAFF),
        background = Color(0xFF1B130E),
        onBackground = Color(0xFFF7EEE8),
        surface = Color(0xFF261C15),
        onSurface = Color(0xFFF7EEE8),
        surfaceVariant = Color(0xFF34261D),
        onSurfaceVariant = Color(0xFFCDB9AA),
        outline = Color(0xFF543F31)
    )
    ThemeId.ROSE_PINK -> darkColorScheme(
        primary = Color(0xFFFF9DC1),
        onPrimary = Color(0xFF491128),
        primaryContainer = Color(0xFF732144),
        onPrimaryContainer = Color(0xFFFFDCE9),
        secondary = Color(0xFF6EE7B7),
        onSecondary = Color(0xFF072B1A),
        secondaryContainer = Color(0xFF164730),
        onSecondaryContainer = Color(0xFFC8F7E0),
        tertiary = Color(0xFF93AEFF),
        onTertiary = Color(0xFF112359),
        tertiaryContainer = Color(0xFF213980),
        onTertiaryContainer = Color(0xFFDCE4FF),
        background = Color(0xFF1B1016),
        onBackground = Color(0xFFF8ECF1),
        surface = Color(0xFF271720),
        onSurface = Color(0xFFF8ECF1),
        surfaceVariant = Color(0xFF36202C),
        onSurfaceVariant = Color(0xFFCDB1BE),
        outline = Color(0xFF573647)
    )
    ThemeId.MINIMAL_WHITE -> darkColorScheme(
        primary = Color(0xFFCFE6D7),
        onPrimary = Color(0xFF14241B),
        primaryContainer = Color(0xFF2A3D32),
        onPrimaryContainer = Color(0xFFE5F2EA),
        secondary = Color(0xFF7ACFA1),
        onSecondary = Color(0xFF0C2B1B),
        secondaryContainer = Color(0xFF1E3E2D),
        onSecondaryContainer = Color(0xFFCFF5DF),
        tertiary = Color(0xFF8ABAE6),
        onTertiary = Color(0xFF0D2842),
        tertiaryContainer = Color(0xFF1E3E5C),
        onTertiaryContainer = Color(0xFFD4E9FC),
        background = Color(0xFF121513),
        onBackground = Color(0xFFEDF0EE),
        surface = Color(0xFF1A1E1C),
        onSurface = Color(0xFFEDF0EE),
        surfaceVariant = Color(0xFF242A27),
        onSurfaceVariant = Color(0xFFB3BDB7),
        outline = Color(0xFF3B453F)
    )
}

fun wellnessPaletteFor(themeId: ThemeId, isDark: Boolean): WellnessPalette {
    val scheme = if (isDark) darkSchemeFor(themeId) else lightSchemeFor(themeId)
    return if (isDark) {
        WellnessPalette(
            heroStart = scheme.primaryContainer,
            heroEnd = scheme.secondaryContainer,
            waterAccent = Color(0xFF56CCF2),
            waterSoft = Color(0xFF143347),
            sleepAccent = Color(0xFFA5B4FC),
            sleepSoft = Color(0xFF1E2247),
            sunAccent = Color(0xFFFBBF24),
            sunSoft = Color(0xFF3A2B12),
            mintBadge = Color(0xFF34D399),
            creamSurface = scheme.surfaceVariant,
            nightSkyTop = Color(0xFF0A0F24),
            nightSkyBottom = Color(0xFF171E3E),
            nightCardSurface = Color(0xFF1E264D),
            nightTextPrimary = Color(0xFFF2F4FF),
            nightTextMuted = Color(0xFFB3BCE6),
            nightMoonGold = Color(0xFFFDE68A)
        )
    } else {
        WellnessPalette(
            heroStart = scheme.primaryContainer,
            heroEnd = scheme.secondaryContainer,
            waterAccent = Color(0xFF2196F3),
            waterSoft = Color(0xFFE3F4FF),
            sleepAccent = Color(0xFF5C6BC0),
            sleepSoft = Color(0xFFEBEFFF),
            sunAccent = Color(0xFFE89B1E),
            sunSoft = Color(0xFFFFF4DC),
            mintBadge = Color(0xFF38B27B),
            creamSurface = Color(0xFFF5F1E6),
            nightSkyTop = Color(0xFF0D142E),
            nightSkyBottom = Color(0xFF1D2752),
            nightCardSurface = Color(0xFF232E5C),
            nightTextPrimary = Color(0xFFF6F7FF),
            nightTextMuted = Color(0xFFC2C9EE),
            nightMoonGold = Color(0xFFFDE68A)
        )
    }
}
