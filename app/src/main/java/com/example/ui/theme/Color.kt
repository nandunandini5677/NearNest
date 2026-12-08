package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Shared Semantic Accent & Offline Tokens (from Stitch tailwind.config.js)
val AccentAmber = Color(0xFFC88A2B)
val OfflineReadyLight = Color(0xFF1B5E3F)
val OfflineReadyContainerLight = Color(0xFFE2F2E9)
val OnOfflineReadyContainerLight = Color(0xFF103D27)

val OfflineReadyDark = Color(0xFF6DD5A0)
val OfflineReadyContainerDark = Color(0xFF143C29)
val OnOfflineReadyContainerDark = Color(0xFFC8F2DB)

// Light Palette — Warm Archival Paper, Deep Slate Teal, Amber Ochre
val LightPrimary = Color(0xFF15333C)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFF2D4A53)
val LightOnPrimaryContainer = Color(0xFF9AB9C3)

val LightSecondary = Color(0xFF835400)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFFB957)
val LightOnSecondaryContainer = Color(0xFF734A00)

val LightTertiary = Color(0xFF442915)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFF5D3F29)
val LightOnTertiaryContainer = Color(0xFFD5AB8F)

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF93000A)

val LightBackground = Color(0xFFFAF9F6)
val LightOnBackground = Color(0xFF1A1C1A)
val LightSurface = Color(0xFFFAF9F6)
val LightSurfaceDim = Color(0xFFDBDAD7)
val LightSurfaceBright = Color(0xFFFAF9F6)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF4F3F0)
val LightSurfaceContainer = Color(0xFFEFEEEB)
val LightSurfaceContainerHigh = Color(0xFFE9E8E5)
val LightSurfaceContainerHighest = Color(0xFFE3E2DF)
val LightOnSurface = Color(0xFF1A1C1A)
val LightSurfaceVariant = Color(0xFFDEE3E6)
val LightOnSurfaceVariant = Color(0xFF42484A)
val LightOutline = Color(0xFF72787B)
val LightOutlineVariant = Color(0xFFC1C7CA)
val LightInverseSurface = Color(0xFF2F312F)
val LightInverseOnSurface = Color(0xFFF2F1EE)
val LightInversePrimary = Color(0xFFADCBD6)

// Dark Palette — Deep Topographic Charcoal
val DarkPrimary = Color(0xFFADCBD6)
val DarkOnPrimary = Color(0xFF16343D)
val DarkPrimaryContainer = Color(0xFF2D4A53)
val DarkOnPrimaryContainer = Color(0xFF9AB9C3)

val DarkSecondary = Color(0xFFFFB957)
val DarkOnSecondary = Color(0xFF452B00)
val DarkSecondaryContainer = Color(0xFF9E6600)
val DarkOnSecondaryContainer = Color(0xFFFFF7F1)

val DarkTertiary = Color(0xFFE9BEA1)
val DarkOnTertiary = Color(0xFF452A16)
val DarkTertiaryContainer = Color(0xFF5D3F29)
val DarkOnTertiaryContainer = Color(0xFFD5AB8F)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

val DarkBackground = Color(0xFF121412)
val DarkOnBackground = Color(0xFFE3E2DF)
val DarkSurface = Color(0xFF121412)
val DarkSurfaceDim = Color(0xFF121412)
val DarkSurfaceBright = Color(0xFF383938)
val DarkSurfaceContainerLowest = Color(0xFF0D0F0D)
val DarkSurfaceContainerLow = Color(0xFF1A1C1A)
val DarkSurfaceContainer = Color(0xFF1F201E)
val DarkSurfaceContainerHigh = Color(0xFF292A29)
val DarkSurfaceContainerHighest = Color(0xFF343533)
val DarkOnSurface = Color(0xFFE3E2DF)
val DarkSurfaceVariant = Color(0xFF42484A)
val DarkOnSurfaceVariant = Color(0xFFC1C7CA)
val DarkOutline = Color(0xFF8B9294)
val DarkOutlineVariant = Color(0xFF42484A)
val DarkInverseSurface = Color(0xFFE3E2DF)
val DarkInverseOnSurface = Color(0xFF2F312F)
val DarkInversePrimary = Color(0xFF46636C)

@Immutable
data class NearNestExtendedColors(
    val offlineReady: Color,
    val offlineReadyContainer: Color,
    val onOfflineReadyContainer: Color,
    val accentAmber: Color
)

val LightExtendedColors = NearNestExtendedColors(
    offlineReady = OfflineReadyLight,
    offlineReadyContainer = OfflineReadyContainerLight,
    onOfflineReadyContainer = OnOfflineReadyContainerLight,
    accentAmber = AccentAmber
)

val DarkExtendedColors = NearNestExtendedColors(
    offlineReady = OfflineReadyDark,
    offlineReadyContainer = OfflineReadyContainerDark,
    onOfflineReadyContainer = OnOfflineReadyContainerDark,
    accentAmber = AccentAmber
)

val LocalNearNestColors = staticCompositionLocalOf { LightExtendedColors }
