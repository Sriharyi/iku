package io.github.sriharyi.iku.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.Choices
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.CuePlayer
import io.github.sriharyi.iku.walk.GOALS
import io.github.sriharyi.iku.walk.PACE_MINUTES

@Composable
fun SettingsScreen(
    choices: Choices,
    player: CuePlayer,
    notificationsOn: Boolean,
    volumeAtZero: Boolean,
    version: String,
    onNotifications: () -> Unit,
    onGoal: (Int) -> Unit,
    onStyles: () -> Unit,
    onData: () -> Unit,
    onPrivacy: () -> Unit,
    onBack: () -> Unit,
) {
    val sampler = rememberSampler(player)
    val cues = choices.cues.copy(style = player.usable(choices.style))
    SystemBars(plainField)
    ListScreen(stringResource(R.string.settings), onBack) {
        if (!notificationsOn) {
            ArrowRow(
                stringResource(R.string.turn_on_notifications),
                IkuIcons.OpensOutside,
                note = stringResource(R.string.for_the_lock_screen),
                onClick = onNotifications,
            )
            Line()
        }
        StepRow(
            stringResource(R.string.weekly_goal),
            stringResource(R.string.weekly_goal_note),
            choices.goal, GOALS,
            pluralStringResource(R.plurals.days, choices.goal, choices.goal),
            stringResource(R.string.day_fewer), stringResource(R.string.day_more),
            onGoal,
        )
        Line()
        StepRow(
            stringResource(R.string.minutes_for_each_pace),
            stringResource(R.string.one_round_is, 2 * choices.paceMinutes),
            choices.paceMinutes, PACE_MINUTES,
            stringResource(R.string.min, choices.paceMinutes),
            stringResource(R.string.minute_less), stringResource(R.string.minute_more),
        ) { choices.paceMinutes = it }
        Line()
        PaceRow(stringResource(R.string.start_with), choices.first) { choices.first = it }
        Line()
        SwitchRow(stringResource(R.string.vibration), choices.vibration) { choices.vibration = it }
        Line()
        ArrowRow(
            stringResource(R.string.buzz_style),
            IkuIcons.NextPage,
            value = stringResource(cues.style.text.name),
            onClick = onStyles,
        )
        Line()
        SwitchRow(
            stringResource(R.string.sound),
            choices.sound,
            note = if (choices.sound && volumeAtZero) stringResource(R.string.volume_at_zero) else null,
        ) { choices.sound = it }
        Line()
        TryCards(cues, sampler, Modifier.padding(vertical = 20.dp))
        Line()
        ArrowRow(stringResource(R.string.your_data), IkuIcons.NextPage, onClick = onData)
        Line()
        ArrowRow(stringResource(R.string.privacy_policy), IkuIcons.OpensOutside, onClick = onPrivacy)
        Line()
        Text(
            stringResource(R.string.about, version),
            style = IkuText.small,
            color = ikuColors.softInk,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}
