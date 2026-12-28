package io.github.sriharyi.iku.ui

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.LoggedWalk

/** Every saved walk, newest first. The list only builds the rows on screen, as it can get long. */
@Composable
fun LogScreen(walks: List<LoggedWalk>, onDelete: (LoggedWalk) -> Unit, onDone: () -> Unit) = Column(
    modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .safeDrawingPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        modifier = Modifier
            .weight(1f)
            .widthIn(max = 480.dp)
            .fillMaxWidth(),
    ) {
        item {
            Text(
                stringResource(R.string.log_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .semantics { heading() },
            )
        }
        if (walks.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.log_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(walks, key = { it.startedAt }) { walk ->
            LogRow(walk, onDelete = { onDelete(walk) }, modifier = Modifier.animateItem())
        }
    }
    Column(
        Modifier
            .widthIn(max = 480.dp)
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
    ) {
        MainButton(stringResource(R.string.close), onDone)
    }
}

@Composable
private fun LogRow(walk: LoggedWalk, onDelete: () -> Unit, modifier: Modifier) = Column(modifier) {
    // Follows the phone's language and its 12 or 24-hour setting, and adds the year to older walks.
    val date = DateUtils.formatDateTime(
        LocalContext.current,
        walk.startedAt,
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY or
            DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL,
    )
    val spokenDelete = stringResource(R.string.delete_spoken, date)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                date,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                if (walk.endedEarly) {
                    stringResource(
                        R.string.log_early,
                        stringResource(R.string.minutes_of, walk.walkedMinutes, walk.plannedMinutes),
                    )
                } else {
                    stringResource(
                        R.string.done_summary,
                        stringResource(R.string.length_minutes, walk.walkedMinutes),
                        pluralStringResource(R.plurals.rounds, walk.rounds, walk.rounds),
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(
            onClick = onDelete,
            shape = ButtonShape,
            modifier = Modifier.semantics { contentDescription = spokenDelete },
        ) {
            Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
