package io.github.tardosakan.jobfinder.ui

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A pill of two or more halves, the chosen one filled, each with its icon and label, as the
 * web's `.jf-switch` (the Feed's Cards | List, Me's Dark | Light). A tap on one calls
 * [onSelect] with it. [icon] gives each choice's drawable (`null`: none), [label] its text.
 *
 * `<T>` makes it work for any kind of choice: the Feed passes `FeedView`s, Me `ThemeChoice`s.
 */
@Composable
fun <T> ChoiceSwitch(
    choices: List<T>,
    selected: T,
    icon: (T) -> Int?,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    // One height for all: a label on two lines would make only its own part taller.
    SingleChoiceSegmentedButtonRow(modifier = modifier.height(IntrinsicSize.Max)) {
        choices.forEachIndexed { index, choice ->
            SegmentedButton(
                selected = choice == selected,
                onClick = { onSelect(choice) },
                modifier = Modifier.fillMaxHeight(),
                // Four or more: less room at the sides and smaller words, so none is broken.
                contentPadding =
                    if (choices.size > 3) {
                        PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    } else {
                        SegmentedButtonDefaults.ContentPadding
                    },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = choices.size),
                // Our icon in every half, instead of the default check mark on the chosen one.
                icon = {
                    icon(choice)?.let {
                        Icon(
                            painterResource(it),
                            contentDescription = null,
                            modifier = Modifier.size(SegmentedButtonDefaults.IconSize)
                        )
                    }
                }
            ) {
                Text(
                    label(choice),
                    textAlign = TextAlign.Center,
                    fontSize = if (choices.size > 3) 14.sp else TextUnit.Unspecified
                )
            }
        }
    }
}
