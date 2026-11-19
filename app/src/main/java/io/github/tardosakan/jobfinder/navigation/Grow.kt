package io.github.tardosakan.jobfinder.navigation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/** How long Saved or Me takes to grow out of its icon (and to shrink back into it). */
const val GROW_MS = 400

/**
 * Opening: Material 3's "emphasized decelerate", as Google's own apps open a screen from
 * the thing that was tapped (a container transform): quick off the icon, settling gently
 * into place. The author asked on 2026-11-19 for motion "like well-known apps", in place
 * of the accelerating curve picked on 2026-11-16 (it landed hard at the end).
 */
val GrowOpenEasing: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/** Closing: Material 3's "emphasized accelerate": leaves its place gently, then goes quickly. */
val GrowCloseEasing: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

/** By this share of the grow the screen's content has faded in fully. */
private const val FADE_UNTIL = 0.3f

/**
 * How visible the growing screen is at [progress]: it fades in over the first 30 % (and
 * out over the last 30 % of a shrink), so the icon turns into the screen instead of a
 * cropped picture of it sliding out.
 */
fun growAlpha(progress: Float): Float = (progress / FADE_UNTIL).coerceIn(0f, 1f)

/**
 * The drawn icon inside its button: a square of [iconPx] in the middle of [button] (an
 * icon button's touch target is 48 dp, wider than the icon). [button] itself when the icon
 * is as big or bigger.
 */
fun iconRect(button: Rect, iconPx: Float): Rect {
    if (iconPx >= minOf(button.width, button.height)) return button
    val half = iconPx / 2f
    return Rect(
        button.center.x - half,
        button.center.y - half,
        button.center.x + half,
        button.center.y + half
    )
}

/** Up to this share of the grow the corners stay card-round; after it they square off. */
private const val ROUND_UNTIL = 0.8f

/**
 * Where the growing screen's edge is at [progress] (0 = the icon, 1 = the whole screen):
 * each side moves in a straight line from [origin] to [full]. With no [origin] (the icon
 * was never drawn) it grows from [full]'s top-right corner, where the icons are.
 */
fun growRect(origin: Rect?, full: Rect, progress: Float): Rect {
    val start = origin ?: Rect(Offset(full.right, full.top), Offset(full.right, full.top))
    return lerp(start, full, progress)
}

/**
 * The growing screen's corner radius at [progress]: from [originRadius] (round like the
 * icon) to [cardRadius] by 80 % of the way, then down to 0, so the screen ends square.
 */
fun growCorner(originRadius: Float, cardRadius: Float, progress: Float): Float =
    if (progress <= ROUND_UNTIL) {
        lerp(originRadius, cardRadius, progress / ROUND_UNTIL)
    } else {
        lerp(cardRadius, 0f, (progress - ROUND_UNTIL) / (1f - ROUND_UNTIL))
    }

/** The corner radius the growing screen keeps until 80 % of the way, like a card's. */
private val CARD_RADIUS = 28.dp

/** The soft shadow along the growing screen's edge. */
private val GROW_SHADOW = 8.dp

/**
 * Where the icons that open Saved and Me are on screen (in root coordinates, noted by
 * [originOf]), and how the current change of screen moves ([Motion], set by `AppNav`'s
 * transition specs before the screens draw).
 */
class IconOrigins {
    val origins = mutableStateMapOf<NavKey, Rect>()
    var motion by mutableStateOf(Motion.SLIDE)

    /** Saved or Me is growing or shrinking: [TapGuard] keeps taps from the Feed meanwhile. */
    var growing by mutableStateOf(false)
}

/** The app's [IconOrigins]; null outside `AppNav` (screen tests, previews): nothing grows. */
val LocalIconOrigins = staticCompositionLocalOf<IconOrigins?> { null }

/** The metadata key under which an entry keeps its own [NavKey], for [topKey]. */
const val TOP_KEY = "jobfinder.topKey"

/** The key of the screen on top of this scene, when its entry says it (see [TOP_KEY]). */
fun Scene<*>.topKey(): NavKey? = entries.lastOrNull()?.metadata?.get(TOP_KEY) as? NavKey

/**
 * Notes where this icon is, so [key]'s screen can grow out of it: the drawn icon of
 * [iconSize] in the middle of the button this is on, not the button's whole touch target.
 */
fun Modifier.originOf(key: NavKey, iconSize: Dp): Modifier = composed {
    val origins = LocalIconOrigins.current
    val iconPx = with(LocalDensity.current) { iconSize.toPx() }
    if (origins == null) {
        this
    } else {
        onGloballyPositioned { origins.origins[key] = iconRect(it.boundsInRoot(), iconPx) }
    }
}

/**
 * Over the whole app while Saved or Me grows or shrinks: takes every tap, so none reaches
 * the Feed showing beside the growing shape. Nothing outside `AppNav`.
 */
@Composable
fun TapGuard() {
    val origins = LocalIconOrigins.current ?: return
    if (!origins.growing) return
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent().changes.forEach { it.consume() }
            }
        }
    )
}

/**
 * Saved's or Me's whole screen, clipped to a rounded rectangle that grows from [key]'s
 * icon to the full screen as it opens (and shrinks back as it closes, or as the back
 * gesture moves), with a soft shadow on its edge. The progress is a child animation of
 * Navigation3's own transition, so a pop runs it backwards and the gesture seeks it. Only
 * while [IconOrigins.motion] is [Motion.GROW]; otherwise (and when done) it draws as is.
 */
@Composable
fun Modifier.growsFrom(key: NavKey): Modifier {
    val origins = LocalIconOrigins.current ?: return this
    val transition = LocalNavAnimatedContentScope.current.transition
    val progress by transition.animateFloat(
        transitionSpec = {
            when {
                origins.motion != Motion.GROW -> snap()
                targetState == EnterExitState.Visible -> tween(GROW_MS, easing = GrowOpenEasing)
                else -> tween(GROW_MS, easing = GrowCloseEasing)
            }
        },
        label = "grow"
    ) { if (it == EnterExitState.Visible) 1f else 0f }
    var place by remember { mutableStateOf(Offset.Zero) }
    // Noted for TapGuard; read through derivedStateOf, so only the start and end recompose.
    val growing by remember { derivedStateOf { origins.motion == Motion.GROW && progress < 1f } }
    LaunchedEffect(growing) { origins.growing = growing }
    DisposableEffect(Unit) { onDispose { origins.growing = false } }
    return this
        .onGloballyPositioned { place = it.positionInRoot() }
        .graphicsLayer {
            val growing = origins.motion == Motion.GROW && progress < 1f
            clip = growing
            alpha = if (growing) growAlpha(progress) else 1f
            shadowElevation = if (growing) GROW_SHADOW.toPx() else 0f
            shape = if (growing) {
                val origin = origins.origins[key]?.translate(-place)
                GrowShape(
                    growRect(origin, Rect(Offset.Zero, size), progress),
                    growCorner(
                        (origin?.width ?: 0f) / 2f,
                        CARD_RADIUS.toPx(),
                        progress
                    )
                )
            } else {
                RectangleShape
            }
        }
}

/** A rounded rectangle at [rect] (in the layer's own coordinates) with corners of [radius]. */
private class GrowShape(private val rect: Rect, private val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Rounded(RoundRect(rect, CornerRadius(radius)))
}
