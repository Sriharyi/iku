package io.github.sriharyi.iku.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import kotlin.math.roundToInt

val ButtonShape = RoundedCornerShape(16.dp)

private val SIDES = 24.dp
private val MAX_WIDTH = 480.dp

/** The plain background of every screen except walking. */
val plainField: Field
    @Composable get() = Field(ikuColors.background, ikuColors.ink)

/**
 * A screen with the track in the middle of the space that is left between [top] and [below]. On a short
 * phone the track gets smaller, down to [smallestTrack]. If that isn't enough, everything above [bottom]
 * scrolls, so that the main button always stays in reach.
 */
@Composable
fun TrackScreen(
    field: Field,
    bottom: @Composable ColumnScope.() -> Unit,
    top: @Composable ColumnScope.() -> Unit,
    track: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    below: @Composable ColumnScope.() -> Unit = {},
    gapAbove: Dp = 12.dp,
    smallestTrack: Float = 0.5f,
) = Screen(field, bottom, modifier) { room ->
    Layout(
        contents = listOf({ Column(content = top) }, track, { Column(content = below) }),
        modifier = room,
    ) { (tops, tracks, belows), constraints ->
        val width = constraints.maxWidth
        // The scrolling parent asks for at least the height that is on screen.
        val onScreen = constraints.minHeight
        val loose = Constraints(minWidth = width, maxWidth = width)
        val above = tops.single().measure(loose)
        val under = belows.single().measure(loose)

        val gap = 12.dp.roundToPx()
        val words = above.height + gapAbove.roundToPx() + gap + under.height
        val full = width * TRACK_HEIGHT / TRACK_WIDTH
        val trackHeight = (onScreen - words).toFloat().coerceIn(full * smallestTrack, full)
        val trackWidth = (trackHeight * TRACK_WIDTH / TRACK_HEIGHT).roundToInt()
        val lanes = tracks.single().measure(Constraints.fixed(trackWidth, trackHeight.roundToInt()))

        val spare = (onScreen - words - lanes.height).coerceAtLeast(0)
        layout(width, words + lanes.height + spare) {
            above.place(0, 0)
            val y = above.height + gapAbove.roundToPx() + spare / 2
            lanes.place((width - lanes.width) / 2, y)
            under.place(0, words + lanes.height + spare - under.height)
        }
    }
}

/** A page of text and choices, from the top down. */
@Composable
fun ListScreen(bottom: @Composable ColumnScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) =
    Screen(plainField, bottom) { room -> Column(room, content = content) }

@Composable
private fun Screen(
    field: Field,
    bottom: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) = CompositionLocalProvider(LocalContentColor provides field.ink) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(field.color)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content(
            Modifier
                .weight(1f)
                .widthIn(max = MAX_WIDTH)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SIDES),
        )
        Column(
            modifier = Modifier
                .widthIn(max = MAX_WIDTH)
                .fillMaxWidth()
                .padding(start = SIDES, end = SIDES, bottom = 16.dp),
            content = bottom,
        )
    }
}

/** Gives the phone's own signs, such as the clock and the gesture bar, a color that reads on [field]. */
@Composable
fun SystemBars(field: Field) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    val dark = field.ink.luminance() < 0.5f
    SideEffect {
        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}

@Composable
fun MainButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) = Button(
    onClick = onClick,
    shape = CircleShape,
    contentPadding = PaddingValues(16.dp),
    modifier = modifier
        .fillMaxWidth()
        .heightIn(min = 72.dp),
) {
    Text(text, style = IkuText.label, textAlign = TextAlign.Center)
}

/** The other thing to do on a screen, quieter than its [MainButton]. */
@Composable
fun SecondButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) = OutlinedButton(
    onClick = onClick,
    shape = CircleShape,
    border = BorderStroke(2.dp, ikuColors.ink),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = ikuColors.ink),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    modifier = modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp),
) {
    Text(text, style = IkuText.label, textAlign = TextAlign.Center)
}

/** One of the two buttons next to Start walk. It keeps its size with larger text. */
@Composable
fun RoundButton(icon: ImageVector, label: String, onClick: () -> Unit) = OutlinedIconButton(
    onClick = onClick,
    shape = CircleShape,
    border = BorderStroke(2.dp, ikuColors.outline),
    modifier = Modifier.size(72.dp),
) {
    Icon(icon, label, tint = ikuColors.ink)
}

/** An icon with enough room around it for a thumb. */
@Composable
fun SmallButton(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) = IconButton(
    onClick = onClick,
    enabled = enabled,
    modifier = Modifier.size(48.dp),
) {
    Icon(icon, label, tint = if (enabled) ikuColors.ink else ikuColors.outline)
}

@Composable
fun TopBar(title: String, onBack: () -> Unit, backLabel: String) = Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.heightIn(min = 56.dp),
) {
    // The arrow lines up with the text below it, so the room around it reaches into the side.
    Box(Modifier.width(44.dp).offset(x = (-12).dp)) { SmallButton(IkuIcons.Back, backLabel, onClick = onBack) }
    Text(title, style = IkuText.label, modifier = Modifier.semantics { heading() })
}

/** One choice in a group where only one can be picked. [extra] sits at the end, outside the choice. */
@Composable
fun OptionCard(
    title: String,
    note: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    extra: @Composable RowScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(ButtonShape)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) colors.primary else colors.outlineVariant,
                ButtonShape,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .selectable(selected, role = Role.RadioButton, onClick = onClick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = null)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, style = IkuText.body)
                Text(note, style = IkuText.small, color = ikuColors.softInk)
            }
        }
        extra()
    }
}
