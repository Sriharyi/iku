package io.github.sriharyi.iku.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.logic.Pace

/** The colours of docs/DESIGN.md. Green is always slow and orange is always fast. */
@Immutable
class IkuColors(
    val isDark: Boolean,
    private val slowField: Color,
    private val onSlowField: Color,
    private val slowMark: Color,
    private val onSlowMark: Color,
    private val fastField: Color,
    private val onFastField: Color,
    private val fastMark: Color,
    private val onFastMark: Color,
    val background: Color,
    val ink: Color,
    val softInk: Color,
    val outline: Color,
    val quiet: Color,
) {
    /** Fills the whole screen while walking. */
    fun field(pace: Pace) = if (pace == Pace.SLOW) slowField else fastField
    fun onField(pace: Pace) = if (pace == Pace.SLOW) onSlowField else onFastField

    /** The pace everywhere else, always next to its word. */
    fun mark(pace: Pace) = if (pace == Pace.SLOW) slowMark else fastMark
    fun onMark(pace: Pace) = if (pace == Pace.SLOW) onSlowMark else onFastMark
}

private val Light = IkuColors(
    isDark = false,
    slowField = Color(0xFF10513A),
    onSlowField = Color.White,
    slowMark = Color(0xFF10513A),
    onSlowMark = Color.White,
    fastField = Color(0xFFFF8A4C),
    onFastField = Color.Black,
    fastMark = Color(0xFFFF8A4C),
    onFastMark = Color.Black,
    background = Color.White,
    ink = Color.Black,
    softInk = Color(0xFF5F5F5F),
    outline = Color(0xFF8A8A8A),
    quiet = Color(0xFFE2E2E2),
)

private val Dark = IkuColors(
    isDark = true,
    slowField = Color(0xFF072E20),
    onSlowField = Color(0xFFCFEEDF),
    slowMark = Color(0xFF4FA880),
    onSlowMark = Color.Black,
    fastField = Color(0xFF93400F),
    onFastField = Color(0xFFFFE3D2),
    fastMark = Color(0xFFFF8A4C),
    onFastMark = Color.Black,
    background = Color.Black,
    ink = Color.White,
    softInk = Color(0xFFABABAB),
    outline = Color(0xFF7A7A7A),
    quiet = Color(0xFF333333),
)

private val LocalColors = staticCompositionLocalOf { Light }

val colors: IkuColors
    @Composable @ReadOnlyComposable get() = LocalColors.current

private val Sofia = FontFamily(
    Font(
        R.font.sofia_sans_semi_condensed,
        FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
)

private fun style(size: Int, line: Int) =
    TextStyle(fontFamily = Sofia, fontWeight = FontWeight.Medium, fontSize = size.sp, lineHeight = line.sp)

/** The six text sizes. */
object Type {
    val pace = style(80, 84)
    val big = style(40, 44)
    val title = style(32, 40)
    val label = style(24, 32)
    val body = style(20, 28)
    val small = style(18, 24)

    /** Keeps a number that changes every second from shaking the line it is in. */
    val labelNumbers = label.copy(fontFeatureSettings = "tnum")
}

@Composable
fun IkuTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val iku = if (dark) Dark else Light
    // Material only draws the touch effect and fills in the default text.
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = iku.ink, background = iku.background, surface = iku.background, onSurface = iku.ink,
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalColors provides iku, LocalContentColor provides iku.ink, content = content)
    }
}
