package io.github.sriharyi.iku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import io.github.sriharyi.iku.R
import java.time.LocalDate

/** Save a copy, restore one, or delete everything. */
@Composable
fun DataScreen(
    walks: Int,
    lastCopy: LocalDate?,
    message: String?,
    onSave: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    var asking by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(R.string.your_data)
    val restore = stringResource(R.string.restore_a_copy)
    val bar = @Composable { if (message != null) MessageBar(message, Modifier.padding(top = 12.dp)) }

    SystemBars(plainField)
    if (walks == 0) {
        NoWalksScreen(title, stringResource(R.string.data_empty), onBack) {
            bar()
            MainButton(restore, Modifier.padding(top = 12.dp), onRestore)
        }
        return
    }
    ListScreen(
        title, onBack,
        bottom = {
            bar()
            MainButton(stringResource(R.string.save_a_copy), Modifier.padding(top = 12.dp), onSave)
            SecondButton(restore, Modifier.padding(top = 12.dp), onRestore)
            QuietButton(
                stringResource(R.string.delete_everything),
                Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth(),
            ) { asking = true }
        },
    ) {
        BigCount(
            walks,
            pluralStringResource(R.plurals.walks_word, walks),
            pluralStringResource(R.plurals.walks_count, walks, walks),
        )
        Text(stringResource(R.string.about_copies), style = IkuText.body, modifier = Modifier.padding(top = 28.dp))
        Text(stringResource(R.string.about_restoring), style = IkuText.body, modifier = Modifier.padding(top = 12.dp))
        Text(
            if (lastCopy == null) {
                stringResource(R.string.no_copy_yet)
            } else {
                stringResource(R.string.last_copy, dayText(lastCopy, LocalDate.now()))
            },
            style = IkuText.small,
            color = ikuColors.softInk,
            modifier = Modifier.padding(top = 20.dp),
        )
    }
    if (asking) {
        DeleteDialog(walks, onCancel = { asking = false }) {
            asking = false
            onDelete()
        }
    }
}

@Composable
private fun DeleteDialog(walks: Int, onCancel: () -> Unit, onDelete: () -> Unit) = Dialog(
    onDismissRequest = onCancel,
    properties = DialogProperties(usePlatformDefaultWidth = false),
) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect { window?.setDimAmount(0.6f) }
    Column(
        modifier = Modifier
            .padding(24.dp)
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .background(ikuColors.dialog, RoundedCornerShape(28.dp))
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp),
    ) {
        Text(
            stringResource(R.string.delete_everything_question),
            style = IkuText.title,
            color = ikuColors.ink,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            pluralStringResource(R.plurals.delete_everything_what, walks, walks),
            style = IkuText.body,
            color = ikuColors.ink,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            stringResource(R.string.cannot_be_undone),
            style = IkuText.body,
            color = ikuColors.ink,
            modifier = Modifier.padding(top = 12.dp),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp)
                .offset(x = 12.dp),
        ) {
            QuietButton(stringResource(R.string.cancel), onClick = onCancel)
            QuietButton(stringResource(R.string.delete_everything), onClick = onDelete)
        }
    }
}
