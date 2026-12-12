package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class BrowserColorPalette(
    val void: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceGlass: Color,
    val electricCyan: Color,
    val electricCyanDim: Color,
    val goldAccent: Color,
    val emeraldShield: Color,
    val incognitoPurple: Color,
    val kidsTeal: Color,
    val amberWarn: Color,
    val coralDanger: Color,
    val crispWhite: Color,
    val mutedSlate: Color,
    val subtleBorder: Color,
    val isDark: Boolean
)

val DarkBrowserPalette = BrowserColorPalette(
    void = Color(0xFF0B0F19),
    surface = Color(0xFF161E2E),
    surfaceElevated = Color(0xFF1E293B),
    surfaceGlass = Color(0xEB101726),
    electricCyan = Color(0xFF38BDF8),
    electricCyanDim = Color(0xFF0284C7),
    goldAccent = Color(0xFFD4AF37),
    emeraldShield = Color(0xFF34D399),
    incognitoPurple = Color(0xFFA78BFA),
    kidsTeal = Color(0xFF2DD4BF),
    amberWarn = Color(0xFFFBBF24),
    coralDanger = Color(0xFFF87171),
    crispWhite = Color(0xFFF8FAFC),
    mutedSlate = Color(0xFF94A3B8),
    subtleBorder = Color(0xFF2B394F),
    isDark = true
)

val LightBrowserPalette = BrowserColorPalette(
    void = Color(0xFFF1F5F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE2E8F0),
    surfaceGlass = Color(0xF5FFFFFF),
    electricCyan = Color(0xFF0369A1),
    electricCyanDim = Color(0xFF075985),
    goldAccent = Color(0xFFB45309),
    emeraldShield = Color(0xFF047857),
    incognitoPurple = Color(0xFF6D28D9),
    kidsTeal = Color(0xFF0F766E),
    amberWarn = Color(0xFFD97706),
    coralDanger = Color(0xFFDC2626),
    crispWhite = Color(0xFF0F172A),
    mutedSlate = Color(0xFF475569),
    subtleBorder = Color(0xFFCBD5E1),
    isDark = false
)

val LocalBrowserPalette = staticCompositionLocalOf { DarkBrowserPalette }

val TheaterVoid: Color
    @Composable get() = LocalBrowserPalette.current.void

val TheaterSurface: Color
    @Composable get() = LocalBrowserPalette.current.surface

val TheaterSurfaceElevated: Color
    @Composable get() = LocalBrowserPalette.current.surfaceElevated

val TheaterSurfaceGlass: Color
    @Composable get() = LocalBrowserPalette.current.surfaceGlass

val ElectricCyan: Color
    @Composable get() = LocalBrowserPalette.current.electricCyan

val ElectricCyanDim: Color
    @Composable get() = LocalBrowserPalette.current.electricCyanDim

val GoldAccent: Color
    @Composable get() = LocalBrowserPalette.current.goldAccent

val EmeraldShield: Color
    @Composable get() = LocalBrowserPalette.current.emeraldShield

val IncognitoPurple: Color
    @Composable get() = LocalBrowserPalette.current.incognitoPurple

val KidsTeal: Color
    @Composable get() = LocalBrowserPalette.current.kidsTeal

val AmberWarn: Color
    @Composable get() = LocalBrowserPalette.current.amberWarn

val CoralDanger: Color
    @Composable get() = LocalBrowserPalette.current.coralDanger

val CrispWhite: Color
    @Composable get() = LocalBrowserPalette.current.crispWhite

val MutedSlate: Color
    @Composable get() = LocalBrowserPalette.current.mutedSlate

val SubtleBorder: Color
    @Composable get() = LocalBrowserPalette.current.subtleBorder
