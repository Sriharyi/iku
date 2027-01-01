package io.github.sriharyi.iku.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import io.github.sriharyi.iku.R
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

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
    /** How high the picture in the middle is for its width. */
    pictureHeight: Float = TRACK_HEIGHT / TRACK_WIDTH,
) = Screen(field, modifier, bottom = bottom) { room ->
    Layout(
        contents = listOf({ Column(content = top) }, track, { Column(content = below) }),
        modifier = room.scrolls(),
    ) { (tops, tracks, belows), constraints ->
        val width = constraints.maxWidth
        // The scrolling parent asks for at least the height that is on screen.
        val onScreen = constraints.minHeight
        val loose = Constraints(minWidth = width, maxWidth = width)
        val above = tops.single().measure(loose)
        val under = belows.single().measure(loose)

        val gap = 12.dp.roundToPx()
        val words = above.height + gapAbove.roundToPx() + gap + under.height
        val full = width * pictureHeight
        val trackHeight = (onScreen - words).toFloat().coerceIn(full * smallestTrack, full)
        val trackWidth = (trackHeight / pictureHeight).roundToInt()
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

/** A page with its name on top, which stays there when the rest scrolls. */
@Composable
fun ListScreen(
    title: String,
    onBack: () -> Unit,
    bottom: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) = Screen(plainField, top = { TopBar(title, onBack) }, bottom = bottom) { room ->
    Column(room.scrolls().padding(top = 8.dp, bottom = 16.dp), content = content)
}

/** What the Log and Your data show as long as there are no walks. */
@Composable
fun NoWalksScreen(
    title: String,
    words: String,
    onBack: () -> Unit,
    bottom: @Composable ColumnScope.() -> Unit = {},
) = Screen(plainField, top = { TopBar(title, onBack) }, bottom = bottom) { room ->
    Layout(
        modifier = room.scrolls(),
        content = {
            EmptyTrack { Text(stringResource(R.string.no_walks_yet), Modifier.shrinkToFit(), style = IkuText.label) }
            Text(words, style = IkuText.body, color = ikuColors.softInk, textAlign = TextAlign.Center)
        },
    ) { (track, text), constraints ->
        val width = constraints.maxWidth
        val lanes = track.measure(Constraints.fixed(width, (width * TRACK_HEIGHT / TRACK_WIDTH).roundToInt()))
        val lines = text.measure(Constraints(maxWidth = minOf(width, 320.dp.roundToPx())))
        val both = lanes.height + 28.dp.roundToPx() + lines.height
        // A little above the middle, where it looks right under the title.
        val above = (constraints.minHeight - both).coerceAtLeast(0) / 3
        layout(width, maxOf(constraints.minHeight, both)) {
            lanes.place(0, above)
            lines.place((width - lines.width) / 2, above + both - lines.height)
        }
    }
}

/** For the middle of a [Screen]. */
@Composable
private fun Modifier.scrolls() = verticalScroll(rememberScrollState()).padding(horizontal = SIDES)

/** Everything between [top] and [bottom] is up to [content], which gets the room there is. */
@Composable
fun Screen(
    field: Field,
    modifier: Modifier = Modifier,
    top: @Composable () -> Unit = {},
    bottom: @Composable ColumnScope.() -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) = CompositionLocalProvider(LocalContentColor provides field.ink) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(field.color)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .widthIn(max = MAX_WIDTH)
                .fillMaxWidth()
                .padding(horizontal = SIDES),
        ) { top() }
        content(
            Modifier
                .weight(1f)
                .widthIn(max = MAX_WIDTH)
                .fillMaxWidth(),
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
fun SmallButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = ikuColors.ink,
    onClick: () -> Unit,
) = IconButton(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.size(48.dp),
) {
    Icon(icon, label, tint = if (enabled) tint else ikuColors.outline)
}

@Composable
fun TopBar(title: String, onBack: () -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier.heightIn(min = 56.dp),
) {
    // The arrow lines up with the text below it, so the room around it reaches into the side.
    Box(Modifier.width(44.dp).offset(x = (-12).dp)) { SmallButton(IkuIcons.Back, stringResource(R.string.back), onClick = onBack) }
    Text(title, style = IkuText.label, modifier = Modifier.semantics { heading() })
}

/** A text that can be tapped, for what is done least. */
@Composable
fun QuietButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = ikuColors.ink,
    decoration: TextDecoration? = null,
    onClick: () -> Unit,
) = TextButton(
    onClick = onClick,
    shape = CircleShape,
    colors = ButtonDefaults.textButtonColors(contentColor = color),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    modifier = modifier.heightIn(min = 48.dp),
) {
    Text(text, style = IkuText.body, textAlign = TextAlign.Center, textDecoration = decoration)
}

/** Says what just happened, in the colors of the main button. */
@Composable
fun MessageBar(text: String, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) = Row(
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(28.dp))
        .background(ikuColors.ink)
        .heightIn(min = 56.dp)
        .padding(start = 24.dp, end = 8.dp),
) {
    Text(
        text,
        style = IkuText.body,
        color = ikuColors.background,
        modifier = Modifier
            .weight(1f)
            .padding(vertical = 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
    action()
}

/** How long a [MessageBar] stays. Whoever needs more time can ask for it in the phone's settings. */
@Composable
fun messageMs(hasButton: Boolean): Long =
    LocalAccessibilityManager.current?.calculateRecommendedTimeoutMillis(
        6000, containsIcons = false, containsText = true, containsControls = hasButton,
    ) ?: 6000

/** Runs [onOver] once a [MessageBar] was there long enough. A new [message] starts from the beginning. */
@Composable
fun HideMessage(message: Any?, hasButton: Boolean, onOver: () -> Unit) {
    val stayMs = messageMs(hasButton)
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        delay(stayMs)
        onOver()
    }
}
