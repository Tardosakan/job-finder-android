package io.github.tardosakan.jobfinder.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.NavKey
import io.github.tardosakan.jobfinder.R

/** The bottom bar with the app's tabs, [current] marked; a tap gives its key to [onTab]. */
@Composable
fun TabBar(current: NavKey, onTab: (NavKey) -> Unit, modifier: Modifier = Modifier) {
    NavigationBar(modifier = modifier) {
        Tab(FeedKey, current, R.drawable.ic_feed, R.string.tab_feed, onTab)
        Tab(SavedKey, current, R.drawable.ic_saved, R.string.tab_saved, onTab)
    }
}

// RowScope: NavigationBarItem only works inside the bar's row.
@Composable
private fun RowScope.Tab(
    key: NavKey,
    current: NavKey,
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onTab: (NavKey) -> Unit
) {
    NavigationBarItem(
        selected = key == current,
        onClick = { onTab(key) },
        // The label says it; the icon is decoration for a screen reader.
        icon = { Icon(painterResource(icon), contentDescription = null) },
        label = { Text(stringResource(label)) }
    )
}
