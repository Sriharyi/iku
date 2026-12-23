package io.github.sriharyi.iku.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.Pace
import io.github.sriharyi.iku.walk.Signal
import io.github.sriharyi.iku.walk.WalkLength

@Composable
fun ReadyScreen(
    length: WalkLength,
    @StringRes blocker: Int?,
    onLength: (WalkLength) -> Unit,
    onTry: (Signal) -> Unit,
    onStart: () -> Unit,
) = ScreenFrame(
    background = MaterialTheme.colorScheme.background,
    centered = false,
    buttons = { MainButton(stringResource(R.string.start_walking), onStart) },
) {
    Text(
        stringResource(R.string.ready_title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        stringResource(R.string.ready_method),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )

    if (blocker != null) {
        Text(
            stringResource(blocker),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier
                .padding(top = 16.dp)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.errorContainer, ButtonShape)
                .padding(16.dp),
        )
    }

    Column(
        modifier = Modifier
            .padding(top = 20.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WalkLength.entries.forEach { option ->
            LengthRow(option, selected = option == length, onClick = { onLength(option) })
        }
    }

    Text(
        stringResource(R.string.signals_title),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .padding(top = 32.dp)
            .semantics { heading() },
    )
    Text(
        stringResource(R.string.signals_hint),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
    )
    Row(
        modifier = Modifier.height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TryButton(Pace.FAST, R.string.signal_fast_hint, Modifier.weight(1f)) { onTry(Signal.FAST) }
        TryButton(Pace.SLOW, R.string.signal_slow_hint, Modifier.weight(1f)) { onTry(Signal.SLOW) }
    }
}

@Composable
private fun LengthRow(option: WalkLength, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val rounds = pluralStringResource(R.plurals.rounds, option.rounds, option.rounds)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ButtonShape)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) colors.primary else colors.outlineVariant,
                ButtonShape,
            )
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(
                stringResource(R.string.length_minutes, option.minutes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                if (option == WalkLength.SHORT) stringResource(R.string.length_short_note, rounds) else rounds,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TryButton(pace: Pace, @StringRes hint: Int, modifier: Modifier, onClick: () -> Unit) {
    val colors = paceColors(pace)
    OutlinedButton(
        onClick = onClick,
        shape = ButtonShape,
        border = BorderStroke(1.dp, colors.ring),
        contentPadding = PaddingValues(12.dp),
        modifier = modifier.fillMaxHeight(),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(pace.label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
