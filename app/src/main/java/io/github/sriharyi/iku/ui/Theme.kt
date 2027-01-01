package io.github.sriharyi.iku.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.Pace

/** A screen in the color of a pace, and everything drawn on it. */
@Immutable
data class Field(val color: Color, val ink: Color)

/** Green is always Slow and orange is always Fast. docs/DESIGN.md lists where each color is used. */
@Immutable
data class IkuColors(
    val slowField: Field,
    val slowMark: Color,
    val fastField: Field,
    val fastMark: Color,
    val background: Color,
    val ink: Color,
    val softInk: Color,
    val outline: Color,
    val quiet: Color,
    val dialog: Color,
) {
    fun field(pace: Pace) = if (pace == Pace.SLOW) slowField else fastField
    fun mark(pace: Pace) = if (pace == Pace.SLOW) slowMark else fastMark

    /** A button or a card in the color of a pace, with what is readable on it. */
    fun markField(pace: Pace) = Field(mark(pace), if (mark(pace).luminance() < 0.18f) Color.White else Color.Black)
}

private val Light = IkuColors(
    slowField = Field(Color(0xFF10513A), ink = Color.White),
    slowMark = Color(0xFF10513A),
    fastField = Field(Color(0xFFFF8A4C), ink = Color.Black),
    fastMark = Color(0xFFFF8A4C),
    background = Color.White,
    ink = Color.Black,
    softInk = Color(0xFF5F5F5F),
    outline = Color(0xFF8A8A8A),
    quiet = Color(0xFFE2E2E2),
    dialog = Color.White,
)

private val Dark = IkuColors(
    slowField = Field(Color(0xFF072E20), ink = Color(0xFFCFEEDF)),
    slowMark = Color(0xFF4FA880),
    fastField = Field(Color(0xFF93400F), ink = Color(0xFFFFE3D2)),
    fastMark = Color(0xFFFF8A4C),
    background = Color.Black,
    ink = Color.White,
    softInk = Color(0xFFABABAB),
    outline = Color(0xFF7A7A7A),
    quiet = Color(0xFF333333),
    dialog = Color(0xFF1C1C1C),
)

/** The one font, in its one weight. Its licence is in assets/font_licence_OFL.txt. */
@OptIn(ExperimentalTextApi::class)
private val Sofia = FontFamily(
    Font(
        R.font.sofia_sans_semi_condensed,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
)

private fun textStyle(size: Int, line: Int) = TextStyle(
    fontFamily = Sofia,
    fontWeight = FontWeight.Medium,
    fontSize = size.sp,
    lineHeight = line.sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/** The only text sizes in the app. */
object IkuText {
    /** Slow, Fast, Paused, Walk done. */
    val pace = textStyle(80, 84)
    val big = textStyle(40, 44)
    val title = textStyle(32, 40)
    val label = textStyle(24, 32)
    val body = textStyle(20, 28)
    val small = textStyle(18, 24)
}

private val LocalColors = staticCompositionLocalOf { Light }

val ikuColors: IkuColors
    @Composable get() = LocalColors.current

@Composable
fun IkuTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) Dark else Light
    CompositionLocalProvider(LocalColors provides colors) {
        MaterialTheme(colorScheme = materialColors(colors, dark), typography = materialText, content = content)
    }
}

// The pages that still have Android's own look take the same colors and text sizes.

private fun materialColors(colors: IkuColors, dark: Boolean) =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = colors.ink,
        onPrimary = colors.background,
        background = colors.background,
        onBackground = colors.ink,
        surface = colors.background,
        onSurface = colors.ink,
        onSurfaceVariant = colors.softInk,
        outline = colors.outline,
        outlineVariant = colors.quiet,
        inverseSurface = colors.ink,
        inverseOnSurface = colors.background,
        inversePrimary = colors.background,
    )

private val materialText = Typography(
    headlineMedium = IkuText.title,
    titleLarge = IkuText.label,
    titleMedium = IkuText.body,
    bodyLarge = IkuText.body,
    bodyMedium = IkuText.small,
    labelLarge = IkuText.body,
)
