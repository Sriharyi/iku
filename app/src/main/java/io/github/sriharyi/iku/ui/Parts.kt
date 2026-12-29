package io.github.sriharyi.iku.ui

import android.animation.ValueAnimator
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.logic.Week
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** 24 from the sides, 16 below the last button, and never wider than reads well on a tablet. */
@Composable
fun Screen(
    background: Color = colors.background,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier.fillMaxSize().background(background).windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.widthIn(max = 528.dp).fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            content = content,
        )
    }
}

/**
 * The part of a screen above its button. Leftover height goes between its children, and if large text needs
 * more room than there is, it scrolls.
 */
@Composable
fun ColumnScope.Middle(content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight).fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween,
            content = content,
        )
    }
}

@Composable
fun Gap(height: Dp) = Spacer(Modifier.height(height))

@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(CircleShape)
            .background(colors.ink)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Type.label, color = colors.background, textAlign = TextAlign.Center)
    }
}

/** The other thing to do, quieter than the [MainButton]. */
@Composable
fun LineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(CircleShape)
            .border(2.dp, colors.ink, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Type.label, textAlign = TextAlign.Center)
    }
}

@Composable
fun TextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Type.small)
    }
}

private const val HOLD_MS = 1000L

/**
 * A button that has to be held for a second, so a pocket or a wet sleeve can't press it. The colour fills it
 * from the left, and the words change colour where it has passed.
 */
@Composable
fun HoldButton(text: String, keepHolding: String, action: String, color: Color, field: Color, onHeld: () -> Unit) {
    var fill by remember { mutableFloatStateOf(0f) }
    var hint by remember { mutableStateOf(false) }
    val held by rememberUpdatedState(onHeld)
    val scope = rememberCoroutineScope()
    val words = if (hint) keepHolding else text

    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .clip(CircleShape)
            .border(2.dp, color, CircleShape)
            .pointerInput(Unit) {
                var job: Job? = null
                awaitEachGesture {
                    awaitFirstDown()
                    job?.cancel()
                    var done = false
                    // Counted by the clock and not by an animation, which a phone can have turned off.
                    job = scope.launch {
                        hint = false
                        val start = withFrameMillis { it }
                        while (isActive && fill < 1) fill = withFrameMillis { (it - start).toFloat() / HOLD_MS }.coerceIn(0f, 1f)
                        done = true
                        held()
                    }
                    waitForUpOrCancellation()
                    if (!done) {
                        job?.cancel()
                        job = scope.launch {
                            hint = true
                            launch {
                                val from = fill
                                val start = withFrameMillis { it }
                                while (fill > 0) fill = withFrameMillis { from - (it - start) / 150f }.coerceAtLeast(0f)
                            }
                            delay(2_000)
                            hint = false
                        }
                    }
                }
            }
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = action
                onClick { held(); true }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(words, style = Type.label, color = color, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 28.dp))
        Box(
            Modifier
                .matchParentSize()
                .drawWithContent { clipRect(right = size.width * fill) { this@drawWithContent.drawContent() } }
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Text(words, style = Type.label, color = field, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 28.dp))
        }
    }
}

enum class Icon(val path: String, val line: Float = 2f) {
    MINUS("M5 12H19"),
    PLUS("M5 12H19M12 5V19"),
    BACK("M20 12H4M11 5L4 12L11 19"),
    DELETE("M4 7H20M9 7V4H15V7M6 7L7 20H17L18 7M10 11V16M14 11V16", 1.75f),
    NEXT("M9 5L16 12L9 19"),
    OUTSIDE("M9 5H19V15M19 5L6 18"),
}

@Composable
fun IconPicture(icon: Icon, color: Color = colors.ink, modifier: Modifier = Modifier) {
    val path = remember(icon) { PathParser().parsePathString(icon.path).toPath() }
    Canvas(modifier.size(24.dp)) {
        scale(size.width / 24, size.width / 24, pivot = Offset.Zero) {
            drawPath(path, color, style = Stroke(icon.line, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun IconButton(
    icon: Icon,
    spoken: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = colors.ink,
) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        IconPicture(icon, if (enabled) color else colors.outline.copy(alpha = 0.5f))
    }
}

/** The way back, and where you are. */
@Composable
fun TopBar(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        // Its arrow, not its edge, lines up with the text below.
        IconButton(Icon.BACK, stringResource(R.string.back), onBack, Modifier.offset(x = (-12).dp))
        Text(title, style = Type.label, modifier = Modifier.weight(1f).semantics { heading() })
    }
}

/** One of a few choices, side by side in one line. */
@Composable
fun <T> Pick(
    options: List<T>,
    picked: T,
    onPick: (T) -> Unit,
    fill: @Composable (T) -> Color,
    onFill: @Composable (T) -> Color,
    modifier: Modifier = Modifier,
    /** Whether the choices share the whole width. */
    wide: Boolean = false,
    label: @Composable (T, Color) -> Unit,
) {
    Row(modifier.heightIn(min = 52.dp).border(2.dp, colors.outline, CircleShape).padding(2.dp)) {
        options.forEach { option ->
            val on = option == picked
            Row(
                (if (wide) Modifier.weight(1f) else Modifier.widthIn(min = 72.dp))
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(if (on) fill(option) else Color.Transparent)
                    .selectable(on, role = Role.RadioButton) { onPick(option) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) { label(option, if (on) onFill(option) else colors.ink) }
        }
    }
}

/** A row of seven, Monday first. A thick line is a day walked. */
@Composable
fun Days(week: Week, today: Long, modifier: Modifier = Modifier) {
    val letters = remember { dayLetters() }
    val spoken = spokenDays(week, today)
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        week.days.forEachIndexed { i, walked ->
            val isToday = week.monday + i == today
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DayMark(walked, isToday, Modifier.size(40.dp, 28.dp), 9.dp, 2.dp)
                Gap(4.dp)
                Text(letters[i], style = Type.small, color = if (walked || isToday) colors.ink else colors.softInk)
            }
        }
    }
}

@Composable
private fun spokenDays(week: Week, today: Long): String {
    val names = week.days.mapIndexedNotNull { i, walked -> if (walked) dayName(week.monday + i) else null }
    return if (names.isEmpty()) {
        stringResource(R.string.spoken_no_days, dayName(today))
    } else {
        stringResource(R.string.spoken_days, names.joinToString(), dayName(today))
    }
}

@Composable
fun DayMark(walked: Boolean, today: Boolean, modifier: Modifier, walkedLine: Dp, todayLine: Dp) {
    val color = if (walked || today) colors.ink else colors.outline
    val line = if (walked) walkedLine else if (today) todayLine else 1.dp
    Canvas(modifier) {
        val stroke = line.toPx()
        drawRoundRect(
            color,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = CornerRadius((size.height - stroke) / 2),
            style = Stroke(stroke),
        )
    }
}

/** A thin line between rows. */
@Composable
fun RowLine() = Box(Modifier.fillMaxWidth().height(1.dp).background(colors.quiet))

/** What just happened, and the way to take it back if there is one. */
@Composable
fun MessageBar(text: String, action: String?, onAction: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .widthIn(max = 528.dp)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(colors.ink)
            .padding(start = 24.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = Type.body, color = colors.background, modifier = Modifier.weight(1f).padding(vertical = 12.dp))
        if (action != null) {
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier.heightIn(min = 48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onAction).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    action,
                    style = Type.body.copy(textDecoration = TextDecoration.Underline),
                    color = colors.background,
                )
            }
        }
    }
}

/** The clock that never jumps, read again whenever [msToNext] says something on screen changes. */
@Composable
fun rememberNow(key: Any?, msToNext: (Long) -> Long): Long {
    val next by rememberUpdatedState(msToNext)
    val now by produceState(SystemClock.elapsedRealtime(), key) {
        while (true) {
            value = SystemClock.elapsedRealtime()
            delay(next(value).coerceIn(1, 1000))
        }
    }
    return now
}

/** False if the walker has turned animations off for the whole phone. */
@Composable
fun animationsOn(): Boolean = remember { ValueAnimator.areAnimatorsEnabled() }

/** Stops very large text from pushing the time off the screen. It is large enough already. */
@Composable
fun BigWord(text: String, modifier: Modifier = Modifier, color: Color = colors.ink) {
    val density = LocalDensity.current
    val limited = Density(density.density, density.fontScale.coerceAtMost(1.1f))
    CompositionLocalProvider(LocalDensity provides limited) {
        Text(text, style = Type.pace, color = color, modifier = modifier.offset(x = (-4).dp).semantics { heading() })
    }
}

@Composable
fun plural(id: Int, count: Int): String = LocalResources.current.getQuantityString(id, count, count)
