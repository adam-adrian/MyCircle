package id.halaqohku.app.ui.theme

import androidx.compose.ui.graphics.Color

// Grounded deep Islamic forest green (warm dark emerald, zero mint/tosca cast)
val ForestPrimary = Color(0xFF1B4332)

// Light Theme — Warm limestone/mushaf tonal ladder
val LightPrimary = Color(0xFF1B4332)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD6E5DA)
val LightOnPrimaryContainer = Color(0xFF0F2B1E)

val LightSecondary = Color(0xFF4C5E50)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFDFE5DA)
val LightOnSecondaryContainer = Color(0xFF1C281E)

val LightTertiary = Color(0xFF8A6A2F)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFEFE2C4)
val LightOnTertiaryContainer = Color(0xFF2D2006)

val LightError = Color(0xFF9B2C2C)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFF6DFDC)
val LightOnErrorContainer = Color(0xFF471212)

val LightBackground = Color(0xFFEAE7DF)
val LightOnBackground = Color(0xFF1A1E1B)
val LightSurface = Color(0xFFEAE7DF)
val LightOnSurface = Color(0xFF1A1E1B)
val LightSurfaceVariant = Color(0xFFDDDAD0)
val LightOnSurfaceVariant = Color(0xFF555B54)
val LightOutline = Color(0xFF7C827A)
val LightOutlineVariant = Color(0xFFCFCBC0)

val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF9F8F4)
val LightSurfaceContainer = Color(0xFFF2F0E9)
val LightSurfaceContainerHigh = Color(0xFFE0DDD3)
val LightSurfaceContainerHighest = Color(0xFFD4D0C4)

// Dark Theme — Warm charcoal-forest tonal steps
val DarkPrimary = Color(0xFFA6C6AD)
val DarkOnPrimary = Color(0xFF11291D)
val DarkPrimaryContainer = Color(0xFF224030)
val DarkOnPrimaryContainer = Color(0xFFD8E9DC)

val DarkSecondary = Color(0xFFB4C1B4)
val DarkOnSecondary = Color(0xFF212B22)
val DarkSecondaryContainer = Color(0xFF2D382F)
val DarkOnSecondaryContainer = Color(0xFFD8E0D7)

val DarkTertiary = Color(0xFFD9C08B)
val DarkOnTertiary = Color(0xFF3A2B0A)
val DarkTertiaryContainer = Color(0xFF4E3C17)
val DarkOnTertiaryContainer = Color(0xFFF2E5C7)

val DarkError = Color(0xFFE9ADA5)
val DarkOnError = Color(0xFF541814)
val DarkErrorContainer = Color(0xFF6C241E)
val DarkOnErrorContainer = Color(0xFFF5DDD8)

val DarkBackground = Color(0xFF101411)
val DarkOnBackground = Color(0xFFE6E8E1)
val DarkSurface = Color(0xFF101411)
val DarkOnSurface = Color(0xFFE6E8E1)
val DarkSurfaceVariant = Color(0xFF393F3A)
val DarkOnSurfaceVariant = Color(0xFFA6ACA4)
val DarkOutline = Color(0xFF7A8078)
val DarkOutlineVariant = Color(0xFF2D342E)

val DarkSurfaceContainerLowest = Color(0xFF0B0E0C)
val DarkSurfaceContainerLow = Color(0xFF181E19)
val DarkSurfaceContainer = Color(0xFF1F2620)
val DarkSurfaceContainerHigh = Color(0xFF273029)
val DarkSurfaceContainerHighest = Color(0xFF323D34)

// Muted, earthy semantic attendance colors (H / S / I / A) — all >= 5.5:1 strong contrast
data class AttendanceColors(
    val container: Color,
    val content: Color
)

val HadirLight = AttendanceColors(container = Color(0xFF1B4332), content = Color(0xFFFFFFFF))
val SakitLight = AttendanceColors(container = Color(0xFF8C5E0F), content = Color(0xFFFFFFFF))
val IzinLight = AttendanceColors(container = Color(0xFF2E5674), content = Color(0xFFFFFFFF))
val AlphaLight = AttendanceColors(container = Color(0xFF9B2C2C), content = Color(0xFFFFFFFF))

val HadirSoftLight = AttendanceColors(container = Color(0xFFDCE6DE), content = Color(0xFF143325))
val SakitSoftLight = AttendanceColors(container = Color(0xFFF3E6C8), content = Color(0xFF5B3D05))
val IzinSoftLight = AttendanceColors(container = Color(0xFFDAE5EE), content = Color(0xFF1D3A50))
val AlphaSoftLight = AttendanceColors(container = Color(0xFFF4DCD7), content = Color(0xFF611C17))

val HadirDark = AttendanceColors(container = Color(0xFFA6C6AD), content = Color(0xFF11291D))
val SakitDark = AttendanceColors(container = Color(0xFFDDB869), content = Color(0xFF3C2800))
val IzinDark = AttendanceColors(container = Color(0xFF9AC0DA), content = Color(0xFF122C40))
val AlphaDark = AttendanceColors(container = Color(0xFFE5A49C), content = Color(0xFF4D130E))

val HadirSoftDark = AttendanceColors(container = Color(0xFF203326), content = Color(0xFFC8DFCD))
val SakitSoftDark = AttendanceColors(container = Color(0xFF392F1A), content = Color(0xFFECD5A0))
val IzinSoftDark = AttendanceColors(container = Color(0xFF20303C), content = Color(0xFFC1D8EA))
val AlphaSoftDark = AttendanceColors(container = Color(0xFF3C2220), content = Color(0xFFF0C0B9))
