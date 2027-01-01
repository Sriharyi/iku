package io.github.sriharyi.iku.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.PACE_MINUTES
import io.github.sriharyi.iku.walk.Pace

/** A plain page that keeps every choice in reach until the new Settings are built, in part 3. */
@Composable
fun SettingsScreen(
    first: Pace,
    onFirst: (Pace) -> Unit,
    onChangeStyle: () -> Unit,
    /** Only in a test build, where short parts make a walk quick to try. Null in the real app. */
    testMinutes: Int?,
    onTestMinutes: (Int) -> Unit,
    onBack: () -> Unit,
) {
    SystemBars(plainField)
    ListScreen {
        TopBar(stringResource(R.string.settings), onBack, stringResource(R.string.back))
        Text(
            stringResource(R.string.first_title),
            style = IkuText.label,
            modifier = Modifier
                .padding(top = 20.dp, bottom = 12.dp)
                .semantics { heading() },
        )
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OptionCard(
                title = stringResource(R.string.slow),
                note = stringResource(R.string.first_slow_note),
                selected = first == Pace.SLOW,
                onClick = { onFirst(Pace.SLOW) },
            )
            OptionCard(
                title = stringResource(R.string.fast),
                note = stringResource(R.string.first_fast_note),
                selected = first == Pace.FAST,
                onClick = { onFirst(Pace.FAST) },
            )
        }
        SecondButton(stringResource(R.string.change_style), Modifier.padding(top = 28.dp), onChangeStyle)
        if (testMinutes != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 28.dp),
            ) {
                Text(stringResource(R.string.test_minutes), style = IkuText.body, modifier = Modifier.weight(1f))
                SmallButton(IkuIcons.Minus, stringResource(R.string.minute_fewer), testMinutes > PACE_MINUTES.first) {
                    onTestMinutes(testMinutes - 1)
                }
                Text(stringResource(R.string.min, testMinutes), style = IkuText.label)
                SmallButton(IkuIcons.Plus, stringResource(R.string.minute_more), testMinutes < PACE_MINUTES.last) {
                    onTestMinutes(testMinutes + 1)
                }
            }
        }
    }
}
