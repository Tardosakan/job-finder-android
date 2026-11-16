package io.github.tardosakan.jobfinder.navigation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/** How long Saved or Me takes to grow out of its icon (and to shrink back into it); 600 ms
 * felt slow once the start was gentle (the author, 2026-11-16). */
const val GROW_MS = 450

/**
 * Starts gently and speeds up to the end (a strong accelerate curve), opening and
 * closing alike. The author's pick after trying it on the phone (2026-11-16): first the
 * emphasized curve rushed the start, then the standard one felt better but should ramp up,
 * then the ramp should be stronger: the same gentle start, and the last quarter of the time
 * covers about 60 % of the way.
 */
val GrowEasing: Easing = CubicBezierEasing(0.3f, 0.1f, 0.9f, 0.2f)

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
}

/** The app's [IconOrigins]; null outside `AppNav` (screen tests, previews): nothing grows. */
val LocalIconOrigins = staticCompositionLocalOf<IconOrigins?> { null }

/** The metadata key under which an entry keeps its own [NavKey], for [topKey]. */
const val TOP_KEY = "jobfinder.topKey"

/** The key of the screen on top of this scene, when its entry says it (see [TOP_KEY]). */
fun Scene<*>.topKey(): NavKey? = entries.lastOrNull()?.metadata?.get(TOP_KEY) as? NavKey

/** Notes where this icon is, so [key]'s screen can grow out of it. */
fun Modifier.originOf(key: NavKey): Modifier = composed {
    val origins = LocalIconOrigins.current
    if (origins == null) {
        this
    } else {
        onGloballyPositioned { origins.origins[key] = it.boundsInRoot() }
    }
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
            if (origins.motion == Motion.GROW) tween(GROW_MS, easing = GrowEasing) else snap()
        },
        label = "grow"
    ) { if (it == EnterExitState.Visible) 1f else 0f }
    var place by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { place = it.positionInRoot() }
        .graphicsLayer {
            val growing = origins.motion == Motion.GROW && progress < 1f
            clip = growing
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
