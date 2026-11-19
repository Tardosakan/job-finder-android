package io.github.tardosakan.jobfinder.navigation

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** How long the menu takes to slide in, and out (out is quicker, as Telegram's). */
const val MENU_OPEN_MS = 280
const val MENU_CLOSE_MS = 220

/** The menu's share of the width: the rest shows the Feed, dimmed, at the left edge. */
private const val MENU_WIDTH = 0.82f

/** How dark the Feed gets behind the open menu. */
private const val SCRIM_ALPHA = 0.45f

/**
 * Me as a side menu, as Telegram's (the author's pick, 2026-11-19): it slides in from the
 * right edge, the side Me's picture is on, over the Feed, which stays visible at the left,
 * dimmed. A tap on that strip calls [onClose] (its [closeLabel] for TalkBack). Slides in
 * decelerating and out accelerating (Material's standard curves); nothing is drawn while
 * closed.
 */
@Composable
fun BoxScope.SideMenu(
    open: Boolean,
    onClose: () -> Unit,
    closeLabel: String,
    content: @Composable () -> Unit
) {
    val transition = updateTransition(open, label = "side menu")
    val shown by transition.animateFloat(
        transitionSpec = {
            if (targetState) {
                tween(MENU_OPEN_MS, easing = LinearOutSlowInEasing)
            } else {
                tween(MENU_CLOSE_MS, easing = FastOutLinearInEasing)
            }
        },
        label = "shown"
    ) { if (it) 1f else 0f }
    if (!open && !transition.isRunning) return
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = shown }
            .background(Color.Black.copy(alpha = SCRIM_ALPHA))
            .semantics { contentDescription = closeLabel }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            )
    )
    Box(
        Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .fillMaxWidth(MENU_WIDTH)
            .graphicsLayer {
                translationX = size.width * (1f - shown)
                shadowElevation = 16.dp.toPx() * shown
            }
    ) { content() }
}
