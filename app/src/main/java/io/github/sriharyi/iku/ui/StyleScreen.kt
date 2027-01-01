package io.github.sriharyi.iku.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.BuzzStyle

/** Every buzz style, each with a button to feel it before choosing. */
@Composable
fun StyleScreen(
    style: BuzzStyle,
    onStyle: (BuzzStyle) -> Unit,
    onTry: (BuzzStyle) -> Unit,
    onDone: () -> Unit,
) = ListScreen(
    bottom = { MainButton(stringResource(R.string.done), Modifier.padding(top = 20.dp), onDone) },
) {
    Text(
        stringResource(R.string.styles_title),
        style = IkuText.title,
        modifier = Modifier
            .padding(top = 8.dp)
            .semantics { heading() },
    )
    Text(
        stringResource(R.string.styles_hint),
        style = IkuText.body,
        color = ikuColors.softInk,
        modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
    )
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BuzzStyle.entries.forEach { option ->
            val text = option.text
            val name = stringResource(text.name)
            val spokenTry = stringResource(R.string.style_try_spoken, name)
            OptionCard(
                title = name,
                note = stringResource(
                    R.string.style_both, stringResource(text.fast), stringResource(text.slow),
                ),
                selected = option == style,
                onClick = { onStyle(option) },
            ) {
                OutlinedButton(
                    onClick = { onTry(option) },
                    shape = ButtonShape,
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .semantics { contentDescription = spokenTry },
                ) {
                    Text(stringResource(R.string.style_try))
                }
            }
        }
    }
}
