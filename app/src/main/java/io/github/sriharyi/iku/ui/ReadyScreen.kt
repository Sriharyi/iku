package io.github.sriharyi.iku.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.BuzzStyle
import io.github.sriharyi.iku.walk.Pace
import io.github.sriharyi.iku.walk.Signal
import io.github.sriharyi.iku.walk.WalkLength

@Composable
fun ReadyScreen(
    length: WalkLength,
    first: Pace,
    style: BuzzStyle,
    @StringRes blocker: Int?,
    onLength: (WalkLength) -> Unit,
    onFirst: (Pace) -> Unit,
    onTry: (Signal) -> Unit,
    onChangeStyle: () -> Unit,
    onLog: () -> Unit,
    onStart: () -> Unit,
) = ScreenFrame(
    background = MaterialTheme.colorScheme.background,
    centered = false,
    buttons = { MainButton(stringResource(R.string.start_walking), onStart) },
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.ready_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        TextButton(onClick = onLog, shape = ButtonShape) {
            Text(stringResource(R.string.log_open), style = MaterialTheme.typography.titleMedium)
        }
    }
    Text(
        stringResource(if (first == Pace.SLOW) R.string.ready_method_slow else R.string.ready_method_fast),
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
            val rounds = pluralStringResource(R.plurals.rounds, option.rounds, option.rounds)
            OptionCard(
                title = stringResource(R.string.length_minutes, option.minutes),
                note = if (option == WalkLength.SHORT) {
                    stringResource(R.string.length_short_note, rounds)
                } else {
                    rounds
                },
                selected = option == length,
                onClick = { onLength(option) },
            )
        }
    }

    SectionTitle(stringResource(R.string.first_title))
    Row(
        modifier = Modifier
            .height(IntrinsicSize.Max)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OptionCard(
            title = stringResource(R.string.first_slow),
            note = stringResource(R.string.first_slow_note),
            selected = first == Pace.SLOW,
            onClick = { onFirst(Pace.SLOW) },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
        OptionCard(
            title = stringResource(R.string.first_fast),
            note = stringResource(R.string.first_fast_note),
            selected = first == Pace.FAST,
            onClick = { onFirst(Pace.FAST) },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
    }

    SectionTitle(stringResource(R.string.signals_title), stringResource(R.string.signals_hint))
    Row(
        modifier = Modifier.height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TryButton(Pace.FAST, style.text.fast, Modifier.weight(1f)) { onTry(Signal.FAST) }
        TryButton(Pace.SLOW, style.text.slow, Modifier.weight(1f)) { onTry(Signal.SLOW) }
    }
    TextButton(
        onClick = onChangeStyle,
        shape = ButtonShape,
        modifier = Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Text(stringResource(R.string.change_style), style = MaterialTheme.typography.titleMedium)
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
