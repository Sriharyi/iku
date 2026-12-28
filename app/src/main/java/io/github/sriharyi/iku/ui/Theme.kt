package io.github.sriharyi.iku.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.sriharyi.iku.walk.Pace

/** The colors that fill the Walking screen, so the pace shows at a glance. */
@Immutable
data class PaceColors(val background: Color, val ink: Color, val ring: Color, val track: Color)

@Composable
fun paceColors(pace: Pace): PaceColors = when (pace) {
    Pace.FAST ->
        if (isSystemInDarkTheme()) {
            PaceColors(Color(0xFF2B1408), Color(0xFFFFC9A8), Color(0xFFFF8A47), Color(0xFF55301B))
        } else {
            PaceColors(Color(0xFFFFE4D3), Color(0xFF6B2700), Color(0xFFD9480F), Color(0xFFF7C5A6))
        }
    Pace.SLOW ->
        if (isSystemInDarkTheme()) {
            PaceColors(Color(0xFF0A1A2B), Color(0xFFB5D8FF), Color(0xFF4DA3F5), Color(0xFF1D3A57))
        } else {
            PaceColors(Color(0xFFDCECFB), Color(0xFF0B3558), Color(0xFF1C6FC0), Color(0xFFB3D3F0))
        }
}

private val Light = lightColorScheme(
    primary = Color(0xFFB93C08),
    onPrimary = Color.White,
    background = Color(0xFFF8F7F4),
    onBackground = Color(0xFF1B1D1F),
    surface = Color(0xFFF8F7F4),
    onSurface = Color(0xFF1B1D1F),
    onSurfaceVariant = Color(0xFF565B60),
    outline = Color(0xFF8A8F94),
    outlineVariant = Color(0xFFD5D6D4),
    errorContainer = Color(0xFFFFE9A8),
    onErrorContainer = Color(0xFF4A3800),
    inverseSurface = Color(0xFF2B2E31),
    inverseOnSurface = Color(0xFFF1F1EF),
    inversePrimary = Color(0xFFFF8A47),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFF8A47),
    onPrimary = Color(0xFF2B1000),
    background = Color(0xFF121416),
    onBackground = Color(0xFFECEDEE),
    surface = Color(0xFF121416),
    onSurface = Color(0xFFECEDEE),
    onSurfaceVariant = Color(0xFFB2B7BB),
    outline = Color(0xFF7D8388),
    outlineVariant = Color(0xFF33383C),
    errorContainer = Color(0xFF4A3B0A),
    onErrorContainer = Color(0xFFFFE9A8),
    inverseSurface = Color(0xFFECEDEE),
    inverseOnSurface = Color(0xFF1B1D1F),
    inversePrimary = Color(0xFFB93C08),
)

@Composable
fun IkuTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
