package id.halaqohku.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import id.halaqohku.app.data.db.AttendanceStatus

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest
)

// M3 Expressive concentric shape scale (outer 20dp -> inner well 12dp -> inner button 8dp)
private val HalaqohShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

data class SemanticPalette(
    val isDark: Boolean
) {
    /** Raised button surface inside a surfaceContainerHigh well (never sinks black in Dark Mode). */
    val stepperButtonContainer: Color
        get() = if (isDark) DarkSurfaceContainerHighest else LightSurfaceContainerLowest

    val stepperButtonContent: Color
        get() = if (isDark) DarkOnSurface else LightOnSurface

    fun strong(status: AttendanceStatus): AttendanceColors = when (status) {
        AttendanceStatus.H -> if (isDark) HadirDark else HadirLight
        AttendanceStatus.S -> if (isDark) SakitDark else SakitLight
        AttendanceStatus.I -> if (isDark) IzinDark else IzinLight
        AttendanceStatus.A -> if (isDark) AlphaDark else AlphaLight
    }

    fun soft(status: AttendanceStatus): AttendanceColors = when (status) {
        AttendanceStatus.H -> if (isDark) HadirSoftDark else HadirSoftLight
        AttendanceStatus.S -> if (isDark) SakitSoftDark else SakitSoftLight
        AttendanceStatus.I -> if (isDark) IzinSoftDark else IzinSoftLight
        AttendanceStatus.A -> if (isDark) AlphaSoftDark else AlphaSoftLight
    }
}

val LocalSemanticPalette = staticCompositionLocalOf { SemanticPalette(isDark = false) }

/**
 * Shared borderless tonal TextField colors with subtle container shift on focus (no wireframe borders).
 */
@Composable
fun tonalTextFieldColors(
    unfocusedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    focusedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = focusedContainerColor,
    unfocusedContainerColor = unfocusedContainerColor,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent
)

/**
 * High-contrast tonal TextField colors for AlertDialog (which defaults to surfaceContainerHigh).
 */
@Composable
fun dialogTextFieldColors(): TextFieldColors {
    val isDark = LocalSemanticPalette.current.isDark
    return tonalTextFieldColors(
        unfocusedContainerColor = if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        focusedContainerColor = if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HalaqohKuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticPalette = SemanticPalette(isDark = darkTheme)

    CompositionLocalProvider(LocalSemanticPalette provides semanticPalette) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = HalaqohShapes,
            typography = HalaqohTypography,
            content = content
        )
    }
}
