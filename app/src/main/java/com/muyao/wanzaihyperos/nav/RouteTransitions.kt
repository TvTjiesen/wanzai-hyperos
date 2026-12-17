// SPDX-License-Identifier: Apache-2.0 | Original work by TvTjiesen (https://github.com/TvTjiesen/wanzai-hyperos) — retain attribution on reuse.
package com.muyao.wanzaihyperos.nav

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.ui.main.pages.motionRevealRect
import com.muyao.wanzaihyperos.ui.main.pages.motionSourceVisible
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import kotlin.math.abs
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.NavSwipeEdge
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.navDirectionalTransition
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition

/**
 * Depth-aware route transitions for secondary destinations in Miuix NavDisplay.
 *
 * `relativeDepth = animatedTop - entryIndex`:
 * - incoming top page: `-1 -> 0`, covered page underneath: `0 -> +1`
 * - popping top page: `0 -> -1`, revealed page underneath: `+1 -> 0`
 *
 * @param motionMs Duration for programmatic depth transitions. Values `<= 0` map to
 *   [REDUCED_FADE_MS] pure alpha rather than falling back to library default slides.
 * @param reducedMotion Disables spatial translation/springs and uses [REDUCED_FADE_MS] pure alpha.
 */
fun wanzaiRouteTransitions(
    motionMs: Int,
    reducedMotion: Boolean = false,
    predictiveBack: Boolean = true,
): NavTransition {
    val ms = routeMotionMs(motionMs, reducedMotion)
    val slide = if (reducedMotion || motionMs <= 0) 0f else 1f
    // Use velocity-preserving springs for gesture commit/cancel so fast predictive-back flicks
    // never brake to zero velocity (which Tween + FastOutSlowInEasing caused).
    val motion = if (slide > 0f) {
        NavMotion(
            commit = NavSettleSpec.Spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = ROUTE_CLOSE_STIFFNESS,
                clampOvershoot = true,
            ),
            cancel = NavSettleSpec.Spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = ROUTE_CANCEL_STIFFNESS,
                clampOvershoot = true,
            ),
            programmatic = NavSettleSpec.Tween(ms, FastOutSlowInEasing),
        )
    } else {
        NavMotion(
            NavSettleSpec.Tween(ms, FastOutSlowInEasing),
            NavSettleSpec.Tween(ms, FastOutSlowInEasing),
            NavSettleSpec.Tween(ms, FastOutSlowInEasing),
        )
    }
    return navDirectionalTransition(
        // Push: incoming slides in from right; covered shifts left with parallax.
        wanzaiPageTransition(sign = 1f, motion = motion, slide = slide, predictiveBack = predictiveBack),
        wanzaiPageTransition(sign = -1f, motion = motion, slide = slide,
            predictiveBack = predictiveBack),
        wanzaiPredictivePageTransition(predictiveBack, motion, slide),
    )
}

private const val ROUTE_CLOSE_STIFFNESS = 760f
private const val ROUTE_CANCEL_STIFFNESS = 780f

private val MORPH_WIDGET_CORNER_SHAPE = RoundedCornerShape(28.dp)

internal const val MORPH_OPEN_DAMPING = 0.90f
internal const val MORPH_OPEN_STIFFNESS = 340f
internal const val MORPH_CLOSE_DAMPING = 0.94f
internal const val MORPH_CLOSE_STIFFNESS = 440f
internal const val MORPH_CANCEL_STIFFNESS = 500f
private const val MORPH_CONTENT_IN_START = 0.10f
private const val MORPH_CONTENT_IN_END = 0.52f
private const val MORPH_CONTENT_OUT_START = 0.35f
private const val MORPH_CONTENT_OUT_END = 0.80f

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun morphShellAlpha(progress: Float, closing: Boolean, fallbackAlpha: Float = 1f): Float {
    val p = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 1f
    val handoff = if (closing) smoothstep(0f, 0.08f, p) else 1f - smoothstep(0f, 0.08f, p) * 0.08f
    return fallbackAlpha * handoff
}

internal fun morphContentAlpha(progress: Float, closing: Boolean): Float {
    val p = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 1f
    return if (closing) 1f - smoothstep(MORPH_CONTENT_OUT_START, MORPH_CONTENT_OUT_END, 1f - p)
    else smoothstep(MORPH_CONTENT_IN_START, MORPH_CONTENT_IN_END, p)
}

internal fun morphContentScale(progress: Float, closing: Boolean): Float = 1f

internal fun morphCornerRadius(sourceRadius: Float, progress: Float, closing: Boolean, density: Float): Float {
    val p = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 1f
    val targetRadius = 28f * density
    val eased = smoothstep(0f, 1f, p)
    return sourceRadius + (targetRadius - sourceRadius) * eased
}

internal fun morphDisplayRadius(frameRadius: Float, sourceRadius: Float, progress: Float, validSource: Boolean): Float {
    if (!validSource || sourceRadius <= 0f || !progress.isFinite()) return frameRadius
    val p = progress.coerceIn(0f, 1f)
    return sourceRadius * kotlin.math.sqrt(1f - p)
}

internal fun morphForegroundScale(progress: Float, closing: Boolean): Float = 1f

internal val LocalMorphContentAlpha = compositionLocalOf<(() -> Float)?> { null }
internal val LocalMorphContentScale = compositionLocalOf<(() -> Float)?> { null }

internal class MorphNavTracker(
    val state: HomeMorphState,
    val currentTopRoute: () -> Any?,
)

internal val LocalMorphNavTracker = staticCompositionLocalOf<MorphNavTracker?> { null }

internal class MorphForegroundPhaseState {
    var closingPhase = false
}

/** Source and visible viewport are window-local; destination is already NavDisplay-local. */
internal fun homeMorphBounds(
    sourceInWindow: Rect,
    visibleViewportInWindow: Rect,
    hostOriginInWindow: Offset?,
    destinationInHost: Rect,
    progress: Float,
): Rect? {
    if (hostOriginInWindow == null || hostOriginInWindow == Offset.Unspecified ||
        !hostOriginInWindow.x.isFinite() || !hostOriginInWindow.y.isFinite()
    ) return null
    if (!motionSourceVisible(sourceInWindow, visibleViewportInWindow)) return null
    val sourceInHost = sourceInWindow.translate(-hostOriginInWindow.x, -hostOriginInWindow.y)
    return interpolateHomeMorphBounds(sourceInHost, destinationInHost, progress)
}

internal fun interpolateHomeMorphBounds(source: Rect, destination: Rect, progress: Float): Rect? {
    if (!validMorphRect(source) || !validMorphRect(destination) || !progress.isFinite()) return null
    return motionRevealRect(source, destination, progress)
}

private fun validMorphRect(rect: Rect): Boolean =
    rect.left.isFinite() && rect.top.isFinite() && rect.right.isFinite() && rect.bottom.isFinite() &&
        rect.width.isFinite() && rect.height.isFinite() && rect.width > 0f && rect.height > 0f

/** Immutable per-frame shape value: replacing it invalidates the graphics-layer outline. */
internal data class HomeMorphClipShape(
    val bounds: Rect,
    val cornerRadius: Float,
    val continuous: Boolean = false,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val clipped = Rect(
            bounds.left.coerceIn(0f, size.width),
            bounds.top.coerceIn(0f, size.height),
            bounds.right.coerceIn(0f, size.width),
            bounds.bottom.coerceIn(0f, size.height),
        )
        val radius = cornerRadius.coerceAtLeast(0f).coerceAtMost(minOf(clipped.width, clipped.height) / 2f)
        return if (radius == 0f) {
            Outline.Rectangle(clipped)
        } else {
            // Hardware-accelerated rounded rect outline avoids per-frame CPU path tessellation.
            Outline.Rounded(RoundRect(clipped, CornerRadius(radius, radius)))
        }
    }
}

internal fun homeWidgetStartScale(source: Rect, destination: Rect): Float {
    if (!validMorphRect(source) || !validMorphRect(destination)) return 0.86f
    val ratio = minOf(source.width / destination.width, source.height / destination.height)
    return (ratio * 0.45f + 0.48f).coerceIn(0.76f, 0.90f)
}

/**
 * HyperOS widget-launch transition: isotropic scale + source-center glide + continuous rounded
 * corners on a single physical spring (no double-easing, no empty bottom-rect crop flash).
 */
internal fun homeRouteTransitions(
    state: HomeMorphState,
    fallback: NavTransition,
    reducedMotion: Boolean,
    activeRoute: Any?,
    hostOriginInWindow: () -> Offset?,
    predictiveBack: Boolean = true,
): NavTransition {
    val origin = state.resolveFor(activeRoute) ?: return fallback
    if (!origin.isValid()) return fallback
    val open = NavSettleSpec.Spring(MORPH_OPEN_DAMPING, MORPH_OPEN_STIFFNESS, clampOvershoot = false)
    val close = NavSettleSpec.Spring(MORPH_CLOSE_DAMPING, MORPH_CLOSE_STIFFNESS, clampOvershoot = false)
    val cancel = NavSettleSpec.Spring(MORPH_CLOSE_DAMPING, MORPH_CANCEL_STIFFNESS, clampOvershoot = false)
    fun transition(isPop: Boolean) = navGraphicsTransition(
        opaqueDepth = 1f,
        dismissDirection = if (predictiveBack) NavSwipeDirection.LeftToRight else NavSwipeDirection.None,
        motion = if (reducedMotion) reducedMotionBackMotion() else NavMotion(
            commit = close,
            cancel = cancel,
            programmatic = if (isPop) close else open,
        ),
        scrim = { 0f },
    ) { scope ->
        resetRouteLayer()
        if (!scope.relativeDepth.isFinite()) return@navGraphicsTransition
        // Covered underlying Home screen gently zooms forward in HyperOS desktop depth
        // (1.00 -> 1.03 keeps all 4 edges outside the viewport: zero white borders, zero saveLayerAlpha).
        if (scope.relativeDepth > 0f) {
            if (!reducedMotion) {
                val cover = scope.relativeDepth.coerceIn(0f, 1f)
                val backScale = androidx.compose.ui.util.lerp(1f, 1.03f, cover)
                scaleX = backScale
                scaleY = backScale
            }
            return@navGraphicsTransition
        }
        val width = scope.layoutSize.width.toFloat().coerceAtLeast(1f)
        val height = scope.layoutSize.height.toFloat().coerceAtLeast(1f)
        val destination = Rect(0f, 0f, width, height)
        val host = hostOriginInWindow()
        val rawProgress = (1f + scope.relativeDepth).coerceIn(0f, 1f)
        val p = if (reducedMotion) rawProgress else morphTransformProgress(
            scope.relativeDepth, isPop, scope.gesture != null,
        )
        if (reducedMotion || host == null || host == Offset.Unspecified || !host.x.isFinite() || !host.y.isFinite() ||
            !origin.isValid() || !motionSourceVisible(origin.bounds, origin.viewport)
        ) {
            alpha = rawProgress
            return@navGraphicsTransition
        }
        val source = origin.bounds.translate(-host.x, -host.y)
        val rect = interpolateHomeMorphBounds(source, destination, p)
        if (rect == null) {
            alpha = rawProgress
            return@navGraphicsTransition
        }
        val sourceRadius = origin.corners.radiusPx(source, density).takeIf { it > 0f } ?: (26f * density)
        val displayRadius = morphDisplayRadius(32f * density, sourceRadius, p, validSource = true)
        // Authentic HyperOS desktop widget launch: top-anchored isotropic content scale + glide
        // coupled to the exact screen-space container rect & capsule/card corner morph in 1 GPU layer.
        val s = maxOf(rect.width / width, rect.height / height).coerceIn(0.42f, 1f)
        val localW = (rect.width / s).coerceIn(1f, width)
        val localH = (rect.height / s).coerceIn(1f, height)
        val localClip = Rect(
            left = (width - localW) * 0.5f,
            top = 0f,
            right = (width + localW) * 0.5f,
            bottom = localH,
        )
        scaleX = s
        scaleY = s
        transformOrigin = TransformOrigin(0.5f, 0f)
        translationX = rect.center.x - width * 0.5f
        translationY = rect.top
        shape = HomeMorphClipShape(bounds = localClip, cornerRadius = displayRadius / s)
        clip = p < 0.995f
        // Open stays opaque (alpha = 1f) so the whole page never triggers saveLayerAlpha bitmap uploads;
        // Close dissolves cleanly only in the final landing tail.
        alpha = if (isPop && rawProgress < 0.14f) (rawProgress / 0.14f).coerceIn(0f, 1f) else 1f
    }
    val pop = transition(true)
    return navDirectionalTransition(transition(false), pop, pop)
}

internal fun homeDetailProgress(depth: Float): Float? {
    if (!depth.isFinite() || depth > 0f) return null
    return (1f + depth).coerceIn(0f, 1f)
}

internal fun morphTransformProgress(depth: Float, isPop: Boolean, isGesture: Boolean): Float {
    if (!depth.isFinite() || depth > 0f) return if (isPop) 0f else 1f
    // Use Miuix's physical spring progress directly without double-easing.
    return (1f + depth).coerceIn(0f, 1f)
}

private fun reducedMotionBackMotion(): NavMotion = NavMotion(
    NavSettleSpec.Tween(REDUCED_FADE_MS, FastOutSlowInEasing),
    NavSettleSpec.Tween(REDUCED_FADE_MS, FastOutSlowInEasing),
    NavSettleSpec.Tween(REDUCED_FADE_MS, FastOutSlowInEasing),
)

/** NavDisplay owns the event stream and cancellation; only its predictivePop branch follows it. */
private fun wanzaiPredictivePageTransition(followGesture: Boolean, motion: NavMotion, slide: Float = 1f): NavTransition =
    navGraphicsTransition(opaqueDepth = 1f, motion = motion, scrim = { 0f }, dismissDirection = if (followGesture) NavSwipeDirection.LeftToRight else NavSwipeDirection.None) { scope ->
        applyPredictivePageTransform(scope, followGesture, slide)
    }

private fun GraphicsLayerScope.resetRouteLayer() {
    translationX = 0f
    translationY = 0f
    scaleX = 1f
    scaleY = 1f
    transformOrigin = TransformOrigin.Center
    alpha = 1f
    clip = false
    shape = RectangleShape
}

private fun GraphicsLayerScope.applyPredictivePageTransform(scope: NavTransitionScope, followGesture: Boolean, slide: Float) {
    resetRouteLayer()
    if (!scope.relativeDepth.isFinite()) return
    val top = scope.relativeDepth <= 0f
    if (!followGesture) {
        // This branch is ordinary pop (or predictive-back disabled): preserve visible content and fade it on settle.
        val p = abs(scope.relativeDepth).coerceIn(0f, 1f)
        alpha = if (top) (1f - p).coerceIn(0f, 1f) else 1f
    } else {
        val p = if (top) (-scope.relativeDepth).coerceIn(0f, 1f) else scope.relativeDepth.coerceIn(0f, 1f)
        if (top) {
            translationX = kotlin.math.round(scope.layoutSize.width * p * slide)
            alpha = if (slide > 0f) 1f else (1f - p).coerceIn(0f, 1f)
        } else {
            translationX = kotlin.math.round(-scope.layoutSize.width * COVERED_PARALLAX * p * slide)
        }
    }
}

/** Duration for reduced-motion alpha-only transitions. */
internal const val REDUCED_FADE_MS = 140

/**
 * Selects the route duration, including reduced-motion fallback.
 * When animations are disabled, never fall back to the library's default slide duration.
 */
internal fun routeMotionMs(motionMs: Int, reducedMotion: Boolean): Int =
    if (reducedMotion || motionMs <= 0) REDUCED_FADE_MS else motionMs

private const val COVERED_PARALLAX = 0.25f

private fun wanzaiPageTransition(sign: Float, motion: NavMotion, slide: Float = 1f, predictiveBack: Boolean = true): NavTransition =
    navGraphicsTransition(
        opaqueDepth = 1f,
        motion = motion,
        dismissDirection = if (predictiveBack && slide > 0f) NavSwipeDirection.LeftToRight else NavSwipeDirection.None,
    ) { scope ->
        if (scope.gesture != null) {
            applyPredictivePageTransform(scope, predictiveBack, slide)
            return@navGraphicsTransition
        }
        resetRouteLayer()
        if (!scope.relativeDepth.isFinite()) return@navGraphicsTransition
        val width = scope.layoutSize.width.toFloat()
        val depth = abs(scope.relativeDepth).coerceIn(0f, 1f)
        val leaving = if (sign > 0f) scope.relativeDepth >= 0f else scope.relativeDepth <= 0f
        if (leaving) {
            // Forward cover shifts bottom left with parallax; back pop slides top all the way out right.
            alpha = if (slide == 0f && sign < 0f) (1f - depth).coerceIn(0f, 1f) else 1f
            translationX = kotlin.math.round(width * depth * slide * (if (sign < 0f) 1f else -COVERED_PARALLAX))
            scaleX = 1f
            scaleY = 1f
        } else {
            // Forward push slides top in from the right (+width -> 0); back pop restores covered page from parallax.
            alpha = if (slide > 0f) 1f else (1f - depth).coerceIn(0f, 1f)
            translationX = kotlin.math.round(width * depth * slide * (if (sign > 0f) 1f else -COVERED_PARALLAX))
            scaleX = 1f
            scaleY = 1f
        }
    }
