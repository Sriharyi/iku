package io.github.sriharyi.iku.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.Choices
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.BuzzStyle
import io.github.sriharyi.iku.walk.CuePlayer
import io.github.sriharyi.iku.walk.Pace

/** How wide each picture is, or null when the two don't fit on one line with the name of the style. */
private fun pictureWidth(room: Dp, fontScale: Float): Dp? {
    val name = 36.dp + 90.dp * fontScale
    return ((room - name - 32.dp) / 2).coerceAtMost(92.dp).takeIf { fontScale <= 1.3f && it >= 60.dp }
}

/** The five buzz styles. A tap picks one and plays it, so there is nothing to save. */
@Composable
fun StyleScreen(choices: Choices, player: CuePlayer, onBack: () -> Unit) {
    val sampler = rememberSampler(player)
    val cues = choices.cues.copy(style = player.usable(choices.style))
    val fontScale = LocalDensity.current.fontScale
    SystemBars(plainField)
    ListScreen(stringResource(R.string.buzz_style), onBack) {
        TryCards(cues, sampler)
        BoxWithConstraints {
            val picture = pictureWidth(maxWidth, fontScale)
            Column {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                ) {
                    Text(
                        stringResource(
                            when {
                                cues.vibration -> R.string.styles_hint
                                cues.sound -> R.string.styles_hint_hear
                                else -> R.string.styles_hint_see
                            },
                        ),
                        style = IkuText.small.copy(lineBreak = LineBreak.Heading),
                        color = ikuColors.softInk,
                        modifier = Modifier.weight(1f),
                    )
                    if (picture != null) {
                        Pace.entries.forEach { pace ->
                            Text(
                                stringResource(pace.label),
                                style = IkuText.small,
                                color = ikuColors.softInk,
                                modifier = Modifier
                                    .width(picture)
                                    .clearAndSetSemantics {},
                            )
                        }
                    }
                }
                Column(Modifier.selectableGroup()) {
                    player.styles.forEach { style ->
                        Line()
                        StyleRow(style, style == cues.style, picture) {
                            choices.style = style
                            sampler.play(cues.copy(style = style), Pace.SLOW, Pace.FAST)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleRow(style: BuzzStyle, picked: Boolean, picture: Dp?, onPick: () -> Unit) {
    val name = @Composable { modifier: Modifier ->
        Row(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            RadioMark(picked)
            Text(stringResource(style.text.name), style = IkuText.body)
        }
    }
    val pictures = @Composable {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Pace.entries.forEach { pace -> BuzzPicture(style, pace, ikuColors.mark(pace), picture ?: 92.dp) }
        }
    }
    val modifier = Modifier
        .fillMaxWidth()
        .selectable(picked, role = Role.RadioButton, onClick = onPick)
        .heightIn(min = 72.dp)
        .padding(vertical = 8.dp)
    if (picture == null) {
        Column(modifier, Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
            name(Modifier)
            pictures()
        }
    } else {
        Row(modifier, Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            name(Modifier.weight(1f))
            pictures()
        }
    }
}

@Composable
private fun RadioMark(picked: Boolean) {
    val color = if (picked) ikuColors.ink else ikuColors.outline
    Canvas(Modifier.size(24.dp)) {
        drawCircle(color, 10.dp.toPx(), style = Stroke(2.dp.toPx()))
        if (picked) drawCircle(color, 6.dp.toPx())
    }
}
