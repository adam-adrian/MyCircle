package id.halaqohku.app.ui.theme

import androidx.compose.ui.graphics.Color

// Grounded deep Islamic forest green (warm dark emerald, zero mint/tosca cast)
val ForestPrimary = Color(0xFF1B4332)

// Light Theme — Distinct warm limestone/mushaf tonal ladder (no borders needed!)
val LightPrimary = Color(0xFF1B4332)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD8E0D5) // Calm sage-linen
val LightOnPrimaryContainer = Color(0xFF122B20)

val LightSecondary = Color(0xFF4C5E50) // Muted moss/olive green
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE3E5DC) // Warm olive linen
val LightOnSecondaryContainer = Color(0xFF1E2920)

val LightTertiary = Color(0xFF8A6A2F) // Antique brass/gold
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFEDE1C5) // Soft parchment gold
val LightOnTertiaryContainer = Color(0xFF2D2108)

val LightError = Color(0xFF8C322D)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFF1DCD7)
val LightOnErrorContainer = Color(0xFF41120F)

val LightBackground = Color(0xFFEFEDE6) // Warm canvas so white cards float cleanly
val LightOnBackground = Color(0xFF1C1F1C)
val LightSurface = Color(0xFFEFEDE6)
val LightOnSurface = Color(0xFF1C1F1C)
val LightSurfaceVariant = Color(0xFFE1DFD6)
val LightOnSurfaceVariant = Color(0xFF4E524C)
val LightOutline = Color(0xFF7B7F78)
val LightOutlineVariant = Color(0xFFCFCDB8)

val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF6F4EE)
val LightSurfaceContainer = Color(0xFFECE9E1)
val LightSurfaceContainerHigh = Color(0xFFE4E1D7)
val LightSurfaceContainerHighest = Color(0xFFDBD8CE)

// Dark Theme — Clear warm charcoal-forest tonal steps (no flat black wireframe!)
val DarkPrimary = Color(0xFFA9C2AE)
val DarkOnPrimary = Color(0xFF152B1F)
val DarkPrimaryContainer = Color(0xFF234031)
val DarkOnPrimaryContainer = Color(0xFFDCE7DE)

val DarkSecondary = Color(0xFFB3BEB2)
val DarkOnSecondary = Color(0xFF212B22)
val DarkSecondaryContainer = Color(0xFF2E3830)
val DarkOnSecondaryContainer = Color(0xFFD7DDD5)

val DarkTertiary = Color(0xFFD4BC8B)
val DarkOnTertiary = Color(0xFF3A2B0A)
val DarkTertiaryContainer = Color(0xFF4E3D19)
val DarkOnTertiaryContainer = Color(0xFFEDE1C5)

val DarkError = Color(0xFFE6ABA4)
val DarkOnError = Color(0xFF541814)
val DarkErrorContainer = Color(0xFF6B2520)
val DarkOnErrorContainer = Color(0xFFF1DCD7)

val DarkBackground = Color(0xFF101411)
val DarkOnBackground = Color(0xFFE2E3DC)
val DarkSurface = Color(0xFF101411)
val DarkOnSurface = Color(0xFFE2E3DC)
val DarkSurfaceVariant = Color(0xFF393F3A)
val DarkOnSurfaceVariant = Color(0xFFB5B9B1)
val DarkOutline = Color(0xFF81867E)
val DarkOutlineVariant = Color(0xFF2F3530)

val DarkSurfaceContainerLowest = Color(0xFF0C0F0D)
val DarkSurfaceContainerLow = Color(0xFF181D19)
val DarkSurfaceContainer = Color(0xFF1F2520)
val DarkSurfaceContainerHigh = Color(0xFF272F28)
val DarkSurfaceContainerHighest = Color(0xFF313A32)

// Muted, earthy semantic attendance colors (H / S / I / A)
data class AttendanceColors(
    val container: Color,
    val content: Color
)

val HadirLight = AttendanceColors(container = Color(0xFF1B4332), content = Color(0xFFFFFFFF))
val SakitLight = AttendanceColors(container = Color(0xFF9B6A14), content = Color(0xFFFFFFFF))
val IzinLight = AttendanceColors(container = Color(0xFF385A73), content = Color(0xFFFFFFFF))
val AlphaLight = AttendanceColors(container = Color(0xFF8C322D), content = Color(0xFFFFFFFF))

val HadirSoftLight = AttendanceColors(container = Color(0xFFE2E7DF), content = Color(0xFF183628))
val SakitSoftLight = AttendanceColors(container = Color(0xFFF2E6CA), content = Color(0xFF634308))
val IzinSoftLight = AttendanceColors(container = Color(0xFFDDE5EC), content = Color(0xFF203B4F))
val AlphaSoftLight = AttendanceColors(container = Color(0xFFF0DDD8), content = Color(0xFF611F1B))

val HadirDark = AttendanceColors(container = Color(0xFFA9C2AE), content = Color(0xFF13291E))
val SakitDark = AttendanceColors(container = Color(0xFFDAB66A), content = Color(0xFF3E2900))
val IzinDark = AttendanceColors(container = Color(0xFF9BBCD3), content = Color(0xFF142D40))
val AlphaDark = AttendanceColors(container = Color(0xFFE0A29A), content = Color(0xFF4D1410))

val HadirSoftDark = AttendanceColors(container = Color(0xFF233227), content = Color(0xFFC9DBCD))
val SakitSoftDark = AttendanceColors(container = Color(0xFF382F1C), content = Color(0xFFE8D19E))
val IzinSoftDark = AttendanceColors(container = Color(0xFF22303B), content = Color(0xFFC1D6E6))
val AlphaSoftDark = AttendanceColors(container = Color(0xFF3A2321), content = Color(0xFFEDBEB7))
