package io.github.tardosakan.jobfinder.ui.feed

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.tardosakan.jobfinder.R
import io.github.tardosakan.jobfinder.data.sampleJobs
import io.github.tardosakan.jobfinder.model.Job
import io.github.tardosakan.jobfinder.model.Swipe
import io.github.tardosakan.jobfinder.ui.theme.JobFinderTheme
import kotlinx.coroutines.launch

/**
 * The Feed as cards: the first of [jobs] on top, the next one peeking out behind it, and
 * "Not for me" / Undo / "Interested" under them. Drag the top card: past [SWIPE_THRESHOLD]
 * of its width a release flies it out and decides it ([onDecide] with its id); a shorter
 * drag springs back. The buttons fly it out too. A tap opens it ([onJobClick]). Undo calls
 * [onUndo], and is off unless [canUndo]. With no jobs it draws nothing: the Feed's message
 * line says why (and its snackbar offers the Undo).
 */
@Composable
fun CardStack(
    jobs: List<Job>,
    onJobClick: (Long) -> Unit,
    onDecide: (Long, Swipe) -> Unit,
    modifier: Modifier = Modifier,
    canUndo: Boolean = false,
    onUndo: () -> Unit = {}
) {
    val top = jobs.firstOrNull() ?: return
    val next = jobs.getOrNull(1)
    // The top card of the last composition: after Undo it is the next card, which then
    // shrinks from full size instead of jumping (oldTopWentBehind).
    var previousTop by remember { mutableStateOf<Long?>(null) }
    val wentBehind = oldTopWentBehind(previousTop, next?.id)
    SideEffect { previousTop = top.id }
    val likeText = stringResource(R.string.detail_like)
    val passText = stringResource(R.string.detail_pass)
    // A new top card (the old one decided, or Undo put one back) is a new key: everything
    // remembered below starts fresh, so the card starts straight and in place.
    key(top.id) {
        // How far the top card is moved, in pixels (+ = right). The finger sets it while
        // dragging (snapTo); animateTo moves it on its own (spring back, fly out).
        val offset = remember { Animatable(0f) }
        // 1 while the card Undo covered is still full size, easing to 0 (its rest).
        val behind = remember { Animatable(if (wentBehind) 1f else 0f) }
        LaunchedEffect(Unit) { behind.animateTo(0f, tween(durationMillis = 250)) }
        // Flying out: drags and buttons are ignored, so a job is never decided twice.
        var leaving by remember { mutableStateOf(false) }
        var width by remember { mutableFloatStateOf(0f) }
        val scope = rememberCoroutineScope()
        val density = LocalDensity.current
        // Ticks follow the phone's own touch-feedback setting (no VIBRATE permission).
        val haptics = LocalHapticFeedback.current
        // Read through derivedStateOf: the card redraws its label only when the intent
        // changes, not on every pixel of the drag.
        val intent by remember { derivedStateOf { intentFor(offset.value / density.density) } }

        fun fly(swipe: Swipe) {
            if (leaving) return
            leaving = true
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            val side = if (swipe == Swipe.LIKE) 1f else -1f
            scope.launch {
                offset.animateTo(side * 1.5f * width, tween(durationMillis = 200))
                onDecide(top.id, swipe)
            }
        }

        fun settle() {
            val swipe = swipeOnRelease(offset.value, width)
            if (swipe != null) {
                fly(swipe)
            } else {
                scope.launch { offset.animateTo(0f, spring()) }
            }
        }

        Column(
            modifier = modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // A Box draws its children on top of each other: the last one is on top.
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (next != null) NextCard(next, offset, behind, width = { width })
                JobCard(
                    top,
                    onClick = { onJobClick(top.id) },
                    intent = intent,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .onSizeChanged { width = it.width.toFloat() }
                            // Before graphicsLayer: the finger is measured where the card
                            // stands, not on the moved card (that would halve each step).
                            .pointerInput(Unit) {
                                // Only sideways drags, and only past the touch slop: a tap
                                // still opens the card, a vertical drag still refreshes.
                                detectHorizontalDragGestures(
                                    onDragEnd = { if (!leaving) settle() },
                                    onDragCancel = {
                                        if (!leaving) {
                                            scope.launch {
                                                offset.animateTo(0f, spring())
                                            }
                                        }
                                    },
                                    onHorizontalDrag = { change, amount ->
                                        if (!leaving) {
                                            change.consume()
                                            // All inside the launch: queued steps run in
                                            // order, each from where the last one left the
                                            // card (none lost, one tick per crossing).
                                            scope.launch {
                                                val before = offset.value
                                                val after = before + amount
                                                // One tick each time the drag goes past the line.
                                                if (crossedThreshold(before, after, width)) {
                                                    haptics.performHapticFeedback(
                                                        HapticFeedbackType.GestureThresholdActivate
                                                    )
                                                }
                                                offset.snapTo(after)
                                            }
                                        }
                                    }
                                )
                            }
                            // Moves and tilts the drawn card, without measuring it again.
                            .graphicsLayer {
                                translationX = offset.value
                                rotationZ = tiltFor(offset.value / density.density)
                            }
                            // TalkBack: decide without dragging.
                            .decideActions(likeText, passText, ::fly)
                )
            }
            DecideBar(
                passText,
                likeText,
                canUndo = canUndo,
                onPass = { fly(Swipe.PASS) },
                onUndo = onUndo,
                onLike = { fly(Swipe.LIKE) }
            )
        }
    }
}

/**
 * The card behind the top one: only a picture (TalkBack skips it). At rest a little smaller,
 * and moved down so its bottom edge shows 8 dp below the top card's. It grows into place as
 * the top card is dragged ([offset] of the top card's [width]): full size from the deciding
 * line on, so the next top card doesn't jump; [behind] keeps it full size after an Undo.
 * Both are read only while drawing, so a drag doesn't compose it again.
 */
@Composable
private fun NextCard(
    job: Job,
    offset: Animatable<Float, *>,
    behind: Animatable<Float, *>,
    width: () -> Float
) {
    JobCard(
        job,
        onClick = null,
        modifier =
            Modifier
                .fillMaxSize()
                .clearAndSetSemantics {}
                .graphicsLayer {
                    val grown = maxOf(nextCardProgress(offset.value, width()), behind.value)
                    val scale = lerp(NEXT_CARD_SCALE, 1f, grown)
                    scaleX = scale
                    scaleY = scale
                    translationY = lerp(size.height * 0.025f + 8.dp.toPx(), 0f, grown)
                }
    )
}

/** TalkBack's two actions on the top card: [likeText] and [passText] give [fly] the swipe. */
private fun Modifier.decideActions(
    likeText: String,
    passText: String,
    fly: (Swipe) -> Unit
): Modifier = semantics {
    customActions =
        listOf(
            CustomAccessibilityAction(likeText) {
                fly(Swipe.LIKE)
                true
            },
            CustomAccessibilityAction(passText) {
                fly(Swipe.PASS)
                true
            }
        )
}

/** "Not for me" / Undo / "Interested" under the cards; Undo is off unless [canUndo]. */
@Composable
private fun DecideBar(
    passText: String,
    likeText: String,
    canUndo: Boolean,
    onPass: () -> Unit,
    onUndo: () -> Unit,
    onLike: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(onClick = onPass, modifier = Modifier.weight(1f)) {
            Text(passText)
        }
        // Always here, so the bar doesn't jump; off with nothing to undo.
        OutlinedIconButton(onClick = onUndo, enabled = canUndo) {
            Icon(
                painterResource(R.drawable.ic_undo),
                contentDescription = stringResource(R.string.notice_undo)
            )
        }
        Button(onClick = onLike, modifier = Modifier.weight(1f)) {
            Text(likeText)
        }
    }
}

@Composable
private fun PreviewStack(jobs: List<Job>) {
    JobFinderTheme {
        Surface {
            CardStack(jobs, onJobClick = {
            }, onDecide = { _, _ -> }, modifier = Modifier.fillMaxSize())
        }
    }
}

@Preview(name = "Stack", heightDp = 640)
@Composable
private fun CardStackPreview() {
    PreviewStack(sampleJobs)
}

@Preview(name = "Dark", heightDp = 640, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CardStackDarkPreview() {
    PreviewStack(sampleJobs)
}

@Preview(name = "The last card", heightDp = 640)
@Composable
private fun CardStackLastPreview() {
    PreviewStack(sampleJobs.take(1))
}
