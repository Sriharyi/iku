package io.github.sriharyi.iku.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.walk.Pace

/** The thin line between two rows. */
@Composable
fun Line() = HorizontalDivider(thickness = 1.dp, color = ikuColors.quiet)

@Composable
private fun SettingRow(modifier: Modifier = Modifier, height: Dp = 56.dp, content: @Composable RowScope.() -> Unit) =
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .padding(vertical = 8.dp),
        content = content,
    )

@Composable
private fun RowScope.RowWords(title: String, note: String?) = Column(
    Modifier
        .weight(1f)
        .padding(end = 16.dp),
) {
    Text(title, style = IkuText.body)
    if (note != null) Text(note, style = IkuText.small, color = ikuColors.softInk)
}

/** A row that opens something. [value] is what is picked there now. */
@Composable
fun ArrowRow(title: String, icon: ImageVector, note: String? = null, value: String? = null, onClick: () -> Unit) =
    SettingRow(
        Modifier.clickable(role = Role.Button, onClick = onClick),
        height = if (note == null) 56.dp else 76.dp,
    ) {
        RowWords(title, note)
        if (value != null) {
            Text(value, style = IkuText.body, color = ikuColors.softInk, modifier = Modifier.padding(end = 6.dp))
        }
        // This arrow is narrower than its box, so move it to the end of the row.
        val moved = if (icon == IkuIcons.NextPage) 6.dp else 0.dp
        Icon(icon, null, tint = ikuColors.ink, modifier = Modifier.offset(x = moved))
    }

@Composable
fun SwitchRow(title: String, on: Boolean, note: String? = null, onChange: (Boolean) -> Unit) =
    SettingRow(Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange)) {
        RowWords(title, note)
        val colors = ikuColors
        Switch(
            checked = on,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.background,
                checkedTrackColor = colors.ink,
                checkedBorderColor = colors.ink,
                uncheckedThumbColor = colors.outline,
                uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = colors.outline,
            ),
        )
    }

/** A number with minus and plus next to it. */
@Composable
fun StepRow(
    title: String,
    note: String,
    value: Int,
    range: IntRange,
    text: String,
    lessLabel: String,
    moreLabel: String,
    onChange: (Int) -> Unit,
) = SettingRow(height = 76.dp) {
    RowWords(title, note)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.offset(x = 12.dp),
    ) {
        SmallButton(IkuIcons.Minus, lessLabel, enabled = value > range.first) { onChange(value - 1) }
        Text(
            text,
            style = IkuText.label,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 60.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        SmallButton(IkuIcons.Plus, moreLabel, enabled = value < range.last) { onChange(value + 1) }
    }
}

/** Slow and Fast side by side, for which one comes first. */
@Composable
fun PaceRow(title: String, picked: Pace, onPick: (Pace) -> Unit) = SettingRow(height = 76.dp) {
    RowWords(title, note = null)
    Row(
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .border(2.dp, ikuColors.outline, CircleShape)
            .padding(2.dp)
            .selectableGroup(),
    ) {
        Pace.entries.forEach { pace ->
            val on = pace == picked
            val field = if (on) ikuColors.markField(pace) else Field(Color.Transparent, ikuColors.ink)
            Text(
                stringResource(pace.label),
                style = IkuText.body,
                color = field.ink,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(field.color)
                    .selectable(on, role = Role.RadioButton) { onPick(pace) }
                    .heightIn(min = 48.dp)
                    .widthIn(min = 72.dp)
                    .padding(horizontal = 12.dp)
                    .wrapContentSize(),
            )
        }
    }
}
