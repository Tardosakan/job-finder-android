package io.github.tardosakan.jobfinder.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource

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
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        choices.forEachIndexed { index, choice ->
            SegmentedButton(
                selected = choice == selected,
                onClick = { onSelect(choice) },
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
                Text(label(choice))
            }
        }
    }
}
