package com.mugenwatch.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Cerydra UI/UX-testing exact MD3 dark tokens from src/styles/global.css
val Primary = Color(0xFF36BAE8)
val OnPrimary = Color(0xFF001E22)
val PrimaryContainer = Color(0xFF003D47)
val OnPrimaryContainer = Color(0xFF5FE0ED)

val Secondary = Color(0xFFA3A3A3)
val OnSecondary = Color(0xFF121212)
val SecondaryContainer = Color(0xFF333333)
val OnSecondaryContainer = Color(0xFFE5E5E5)

val Background = Color(0xFF1E1E1E)
val OnBackground = Color(0xFFE5E5E5)
val Surface = Color(0xFF212121)
val SurfaceContainerLow = Color(0xFF262626)
val SurfaceContainer = Color(0xFF2B2B2B)
val SurfaceContainerHigh = Color(0xFF303030)
val SurfaceContainerHighest = Color(0xFF383838)
val OnSurface = Color(0xFFE5E5E5)
val OnSurfaceVariant = Color(0xFFA3A3A3)
val Outline = Color(0xFF525252)
val OutlineVariant = Color(0xFF404040)

val StarGold = Color(0xFFFFD700)
val ErrorRed = Color(0xFFEF4444)
val ErrorLight = Color(0xFFF87171)
val SuccessGreen = Color(0xFF4ADE80)
val RoseExclude = Color(0xFFFB7185)
val RankGold = Color(0xFFFBBF24)
val RankSilver = Color(0xFFD4D4D8)
val RankBronze = Color(0xFFB45309)

// Incognito purple theme from .theme-incognito in global.css
val IncognitoPrimary = Color(0xFFA855F7)
val IncognitoOnPrimary = Color(0xFFFAF5FF)
val IncognitoPrimaryContainer = Color(0xFF7E22CE)
val IncognitoOnPrimaryContainer = Color(0xFFF3E8FF)
val IncognitoBackground = Color(0xFF141218)
val IncognitoSurface = Color(0xFF141218)
val IncognitoSurfaceContainerLow = Color(0xFF1D1B20)
val IncognitoSurfaceContainer = Color(0xFF211F26)
val IncognitoSurfaceContainerHigh = Color(0xFF2B2930)
val IncognitoSurfaceContainerHighest = Color(0xFF36343B)
val IncognitoOutline = Color(0xFF938F99)

@Immutable
data class CerydraColors(
    val primary: Color = Primary,
    val onPrimary: Color = OnPrimary,
    val primaryContainer: Color = PrimaryContainer,
    val onPrimaryContainer: Color = OnPrimaryContainer,
    val secondary: Color = Secondary,
    val onSecondary: Color = OnSecondary,
    val background: Color = Background,
    val onBackground: Color = OnBackground,
    val surface: Color = Surface,
    val surfaceContainerLow: Color = SurfaceContainerLow,
    val surfaceContainer: Color = SurfaceContainer,
    val surfaceContainerHigh: Color = SurfaceContainerHigh,
    val surfaceContainerHighest: Color = SurfaceContainerHighest,
    val onSurface: Color = OnSurface,
    val onSurfaceVariant: Color = OnSurfaceVariant,
    val outline: Color = Outline,
    val outlineVariant: Color = OutlineVariant,
    val star: Color = StarGold,
    val error: Color = ErrorRed,
    val errorLight: Color = ErrorLight,
    val success: Color = SuccessGreen,
    val isIncognito: Boolean = false
)

val DefaultCerydraColors = CerydraColors()

val IncognitoCerydraColors = CerydraColors(
    primary = IncognitoPrimary,
    onPrimary = IncognitoOnPrimary,
    primaryContainer = IncognitoPrimaryContainer,
    onPrimaryContainer = IncognitoOnPrimaryContainer,
    background = IncognitoBackground,
    surface = IncognitoSurface,
    surfaceContainerLow = IncognitoSurfaceContainerLow,
    surfaceContainer = IncognitoSurfaceContainer,
    surfaceContainerHigh = IncognitoSurfaceContainerHigh,
    surfaceContainerHighest = IncognitoSurfaceContainerHighest,
    outline = IncognitoOutline,
    isIncognito = true
)

val LocalCerydraColors = staticCompositionLocalOf { DefaultCerydraColors }
