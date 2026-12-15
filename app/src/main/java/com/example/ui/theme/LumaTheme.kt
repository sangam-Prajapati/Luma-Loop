package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.engine.GameMode

enum class PipeGeometryStyle {
    CURVED,
    ANGULAR
}

enum class LumaThemeId(val key: String) {
    NEON("neon"),
    CIRCUIT("circuit"),
    AURORA("aurora"),
    GOLD("gold");

    companion object {
        fun fromKey(key: String?): LumaThemeId =
            entries.firstOrNull { it.key == key } ?: NEON
    }
}

@Immutable
data class LumaPalette(
    val id: LumaThemeId,
    val isLight: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val gridCellFill: Color,
    val pipeActive: Color,
    val pipeHollowCore: Color?,
    val pipeSolved: Color,
    val pipeSolvedCore: Color?,
    val collisionSpark: Color,
    val geometryStyle: PipeGeometryStyle,
    val hasOuterGlow: Boolean,
    val shadowColor: Color,
    val surfaceGlass: Color,
    val surfaceGlassElevated: Color,
    val surfaceBorder: Color,
    val onBackground: Color,
    val onBackgroundMuted: Color,
    val particleColor: Color,
    val accentChipBg: Color,
    val chipSwatch: Color
)

/**
 * Neon Pulse — Deep plum gradient, luminous neon magenta hollow tubes, cyan solved glow.
 */
val NeonPulsePalette = LumaPalette(
    id = LumaThemeId.NEON,
    isLight = false,
    bgTop = Color(0xFF2B093C),
    bgMid = Color(0xFF1F062D),
    bgBottom = Color(0xFF13041D),
    gridCellFill = Color(0xFF2B0E38),
    pipeActive = Color(0xFFFF2EC4),
    pipeHollowCore = Color(0xFF210630),
    pipeSolved = Color(0xFF5EF2FF),
    pipeSolvedCore = Color(0xFF0A2736),
    collisionSpark = Color(0xFFFF6B8B),
    geometryStyle = PipeGeometryStyle.CURVED,
    hasOuterGlow = true,
    shadowColor = Color(0x40000000),
    surfaceGlass = Color(0x45230A31),
    surfaceGlassElevated = Color(0xED1A0627),
    surfaceBorder = Color(0x48FF2EC4),
    onBackground = Color(0xFFFDF2FF),
    onBackgroundMuted = Color(0xB8E2C1EC),
    particleColor = Color(0xFFD89AD2),
    accentChipBg = Color(0x40FF2EC4),
    chipSwatch = Color(0xFFFF2EC4)
)

val NeonBreakPalette = NeonPulsePalette.copy(
    bgTop = Color(0xFF1A0526),
    bgMid = Color(0xFF12031B),
    bgBottom = Color(0xFF0A0210),
    gridCellFill = Color(0xFF21092E),
    pipeHollowCore = Color(0xFF160422),
    surfaceGlass = Color(0x4A14031F),
    surfaceGlassElevated = Color(0xF012031C),
    surfaceBorder = Color(0x425EF2FF)
)

/**
 * Circuit Heart — Deep burgundy gradient, sharp angular neon crimson hollow tubes, golden solved glow.
 */
val CircuitHeartPalette = LumaPalette(
    id = LumaThemeId.CIRCUIT,
    isLight = false,
    bgTop = Color(0xFF3C060B),
    bgMid = Color(0xFF2B0408),
    bgBottom = Color(0xFF190305),
    gridCellFill = Color(0xFF39090D),
    pipeActive = Color(0xFFFF2B2B),
    pipeHollowCore = Color(0xFF260407),
    pipeSolved = Color(0xFFFFB703),
    pipeSolvedCore = Color(0xFF332000),
    collisionSpark = Color(0xFFFF9F1C),
    geometryStyle = PipeGeometryStyle.ANGULAR,
    hasOuterGlow = true,
    shadowColor = Color(0x48000000),
    surfaceGlass = Color(0x482B0508),
    surfaceGlassElevated = Color(0xEE220306),
    surfaceBorder = Color(0x48FF2B2B),
    onBackground = Color(0xFFFFF3F0),
    onBackgroundMuted = Color(0xB8EBC0BA),
    particleColor = Color(0xFFD98484),
    accentChipBg = Color(0x40FF2B2B),
    chipSwatch = Color(0xFFFF2B2B)
)

val CircuitBreakPalette = CircuitHeartPalette.copy(
    bgTop = Color(0xFF230306),
    bgMid = Color(0xFF180204),
    bgBottom = Color(0xFF0E0102),
    gridCellFill = Color(0xFF290508),
    pipeHollowCore = Color(0xFF190204),
    surfaceGlass = Color(0x4D180204),
    surfaceGlassElevated = Color(0xF0170204),
    surfaceBorder = Color(0x45FFB703)
)

/**
 * Aurora — Nordic midnight fjord teal with bioluminescent mint-emerald curved hollow tubes.
 */
val AuroraPalette = LumaPalette(
    id = LumaThemeId.AURORA,
    isLight = false,
    bgTop = Color(0xFF05242B),
    bgMid = Color(0xFF041920),
    bgBottom = Color(0xFF020E13),
    gridCellFill = Color(0xFF082730),
    pipeActive = Color(0xFF2EF2B8),
    pipeHollowCore = Color(0xFF04221B),
    pipeSolved = Color(0xFFB388FF),
    pipeSolvedCore = Color(0xFF1E1038),
    collisionSpark = Color(0xFFFF7A90),
    geometryStyle = PipeGeometryStyle.CURVED,
    hasOuterGlow = true,
    shadowColor = Color(0x44000000),
    surfaceGlass = Color(0x4A06222B),
    surfaceGlassElevated = Color(0xF0041920),
    surfaceBorder = Color(0x482EF2B8),
    onBackground = Color(0xFFECFFFA),
    onBackgroundMuted = Color(0xB8A6D6CE),
    particleColor = Color(0xFF7BE8CC),
    accentChipBg = Color(0x382EF2B8),
    chipSwatch = Color(0xFF2EF2B8)
)

val AuroraBreakPalette = AuroraPalette.copy(
    bgTop = Color(0xFF03171D),
    bgMid = Color(0xFF021015),
    bgBottom = Color(0xFF01080B),
    gridCellFill = Color(0xFF061B22),
    pipeHollowCore = Color(0xFF021410),
    surfaceGlass = Color(0x5204141A),
    surfaceGlassElevated = Color(0xF2031217),
    surfaceBorder = Color(0x45B388FF)
)

/**
 * Obsidian Gold — Velvet charcoal slate with Art Deco champagne-gold angular hollow tubes.
 */
val ObsidianGoldPalette = LumaPalette(
    id = LumaThemeId.GOLD,
    isLight = false,
    bgTop = Color(0xFF211A14),
    bgMid = Color(0xFF16110D),
    bgBottom = Color(0xFF0C0907),
    gridCellFill = Color(0xFF241D17),
    pipeActive = Color(0xFFF5C451),
    pipeHollowCore = Color(0xFF211708),
    pipeSolved = Color(0xFFFFF4D6),
    pipeSolvedCore = Color(0xFF332914),
    collisionSpark = Color(0xFFFF6B57),
    geometryStyle = PipeGeometryStyle.ANGULAR,
    hasOuterGlow = true,
    shadowColor = Color(0x4A000000),
    surfaceGlass = Color(0x4A1E1812),
    surfaceGlassElevated = Color(0xF017120E),
    surfaceBorder = Color(0x48F5C451),
    onBackground = Color(0xFFFFF8EC),
    onBackgroundMuted = Color(0xB8D9C7AE),
    particleColor = Color(0xFFE5C484),
    accentChipBg = Color(0x38F5C451),
    chipSwatch = Color(0xFFF5C451)
)

val ObsidianGoldBreakPalette = ObsidianGoldPalette.copy(
    bgTop = Color(0xFF15100C),
    bgMid = Color(0xFF0E0B08),
    bgBottom = Color(0xFF070504),
    gridCellFill = Color(0xFF1B1510),
    pipeHollowCore = Color(0xFF161006),
    surfaceGlass = Color(0x52120E0A),
    surfaceGlassElevated = Color(0xF2100C09),
    surfaceBorder = Color(0x45FFF4D6)
)

fun paletteFor(themeId: LumaThemeId, mode: GameMode): LumaPalette = when (themeId) {
    LumaThemeId.NEON -> if (mode == GameMode.BREAK) NeonBreakPalette else NeonPulsePalette
    LumaThemeId.CIRCUIT -> if (mode == GameMode.BREAK) CircuitBreakPalette else CircuitHeartPalette
    LumaThemeId.AURORA -> if (mode == GameMode.BREAK) AuroraBreakPalette else AuroraPalette
    LumaThemeId.GOLD -> if (mode == GameMode.BREAK) ObsidianGoldBreakPalette else ObsidianGoldPalette
}

val LocalLumaPalette = staticCompositionLocalOf { NeonPulsePalette }

@Composable
fun LumaLoopTheme(
    themeId: LumaThemeId,
    mode: GameMode,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeId, mode)
    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.pipeActive,
            onPrimary = Color.White,
            secondary = palette.pipeSolved,
            onSecondary = Color.White,
            background = palette.bgTop,
            onBackground = palette.onBackground,
            surface = palette.surfaceGlassElevated,
            onSurface = palette.onBackground,
            surfaceVariant = palette.bgBottom,
            onSurfaceVariant = palette.onBackgroundMuted,
            outline = palette.surfaceBorder
        )
    } else {
        darkColorScheme(
            primary = palette.pipeActive,
            onPrimary = Color.White,
            secondary = palette.pipeSolved,
            onSecondary = Color(0xFF0D0814),
            background = palette.bgBottom,
            onBackground = palette.onBackground,
            surface = palette.surfaceGlassElevated,
            onSurface = palette.onBackground,
            surfaceVariant = palette.bgTop,
            onSurfaceVariant = palette.onBackgroundMuted,
            outline = palette.surfaceBorder
        )
    }

    CompositionLocalProvider(LocalLumaPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LumaTypography,
            content = content
        )
    }
}
