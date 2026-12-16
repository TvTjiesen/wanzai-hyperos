package com.muyao.wanzaihyperos.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import com.muyao.wanzaihyperos.ui.design.MotionSourceLease
import com.muyao.wanzaihyperos.ui.design.MotionSourceStamp
import com.muyao.wanzaihyperos.ui.design.rememberMotionSourceStamp

/** A single-use click capture: other entrances to the same route never inherit home geometry. */
class HomeMorphState {
    private val sources = mutableMapOf<String, () -> HomeRouteOrigin?>()
    private var pending: HomeRouteOrigin? = null
    private var pendingBall: HomeRouteOrigin? = null
    private var armedPress: HomeRouteOrigin? = null
    private var armedPressKey: String? = null
    private var armedPressAtMs: Long = 0L
    internal var ballOrigin by mutableStateOf<HomeRouteOrigin?>(null)
        private set
    internal var ballTargetBounds by mutableStateOf<Rect?>(null)
        private set
    internal val ballFlightAnim = Animatable(0f)
    internal var ballFlightInProgress by mutableStateOf(false)
        private set
    internal var ballReturning by mutableStateOf(false)
        private set
    internal var origin by mutableStateOf<HomeRouteOrigin?>(null)
        private set
    internal var target by mutableStateOf<Any?>(null)
        private set
    internal var lastMorphKey by mutableStateOf<String?>(null)
        private set

    internal fun setVisualSource(key: String, origin: HomeRouteOrigin?) {
        if (origin == null) return
        lastMorphKey = key
        this.origin = origin
    }

    internal fun clearVisualSource(key: String) {
        if (lastMorphKey == key) lastMorphKey = null
    }

    internal val isBallHiddenOnHome: Boolean get() = ballFlightInProgress
    internal val isBallFlying: Boolean
        get() = ballOrigin != null && ballFlightInProgress && (ballFlightAnim.value < 0.996f || ballReturning)

    internal fun setBallReturning(returning: Boolean) { ballReturning = returning }
    internal fun finishBallReturn() { ballFlightInProgress = false; ballReturning = false }

    internal fun reportBallTarget(bounds: Rect?) {
        if (bounds == null || !bounds.left.isFinite() || !bounds.top.isFinite() || bounds.width <= 0f || bounds.height <= 0f) return
        // Lock the first settled resting slot per flight so page scroll/re-layout never yanks the ball mid-air.
        if (ballTargetBounds == null) {
            ballTargetBounds = bounds
        }
    }

    private fun HomeRouteOrigin?.validBallOnly(): HomeRouteOrigin? {
        val candidate = this?.takeIf { it.isValid() } ?: return null
        val w = candidate.bounds.width
        val h = candidate.bounds.height
        return candidate.takeIf { w > 0f && h > 0f && w / h in 0.7f..1.4f }
    }

    internal fun register(key: String, capture: () -> HomeRouteOrigin?) { sources[key] = capture }
    internal fun unregister(key: String, capture: () -> HomeRouteOrigin?) { if (sources[key] === capture) sources.remove(key) }
    fun prepare(key: String) {
        lastMorphKey = key
        pending = sources[key]?.invoke()
        if ((key == "rollcall" || key == "quick-rollcall") && pendingBall == null) pendingBall = sources["home-ball"]?.invoke()
    }

    internal fun armPress(key: String) {
        // The sign-in button is an action inside the course hero; its route morph
        // must use the enclosing hero card while ball flight keeps its own source.
        val sourceKey = if (key == "focus-rollcall") "focus" else key
        val captured = sources[sourceKey]?.invoke()?.takeIf { it.isValid() } ?: return
        armedPress = captured
        armedPressKey = key
        armedPressAtMs = System.currentTimeMillis()
        lastMorphKey = key
        if (key == "focus-rollcall" || key == "rollcall" || key == "quick-rollcall") pendingBall = sources["home-ball"]?.invoke()
    }

    fun peekArmedBounds(key: String): Rect? = if (armedPressKey == key) {
        armedPress?.takeIf { System.currentTimeMillis() - armedPressAtMs <= 2500L && it.isValid() }?.bounds
    } else null

    fun consumeArmedBounds(key: String): Rect? {
        if (armedPressKey != key) return null
        val fresh = armedPress?.takeIf { System.currentTimeMillis() - armedPressAtMs <= 2500L && it.isValid() }
        armedPress = null
        armedPressKey = null
        return fresh?.bounds
    }

    fun clearPending() { pending = null; armedPress = null; armedPressKey = null; lastMorphKey = null }
    fun prepareBall() { pendingBall = sources["home-ball"]?.invoke() }
    fun prepareBall(bounds: Rect) { pendingBall = HomeRouteOrigin(bounds, Rect.Zero) { true } }
    fun originBounds(key: String): Rect? = sources[key]?.invoke()?.takeIf { it.isValid() }?.bounds

    fun open(route: String) {
        origin = null
        target = null
        val freshArmed = armedPress?.takeIf { System.currentTimeMillis() - armedPressAtMs <= 2500L && it.isValid() }
        val captured = (pending ?: freshArmed)?.takeIf { it.isValid() }
        pending = null
        armedPress = null
        armedPressKey = null
        if (captured != null) origin = captured
        target = route.takeIf { captured != null }
        val validBall = if (route == "Route.Rollcall") (pendingBall ?: sources["home-ball"]?.invoke()).validBallOnly() else null
        ballOrigin = validBall
        ballFlightInProgress = validBall != null
        ballReturning = false
        ballTargetBounds = null
        pendingBall = null
    }

    internal fun resolveFor(activeRoute: Any?): HomeRouteOrigin? = origin?.takeIf { matches(activeRoute) }

    private fun routeKeyOf(route: Any): String {
        val raw = route.toString()
        val head = raw.substringBefore('(')
        return if (head.startsWith("Route.")) head else "Route.$head"
    }

    internal fun matchesActiveRoute(route: Any?): Boolean {
        val expected = target as? String ?: return false
        val value = route ?: return false
        val actual = value.toString()
        return when (expected) {
            "Route.TodoBoard" -> value == Route.TodoBoard
            "Route.Rollcall" -> value is Route.Rollcall
            "Route.Szty" -> value == Route.Szty
            else -> actual == expected || actual.startsWith("$expected(") || routeKeyOf(value) == expected
        }
    }

    internal fun matches(route: Any?): Boolean {
        val actual = route?.toString() ?: return false
        return matchesActiveRoute(route) || (actual == "Route.Main" && (target as? String)?.startsWith("Route.") == true)
    }

    internal fun settled() {
        origin = null
        target = null
        lastMorphKey = null
        ballOrigin = null
        ballTargetBounds = null
        ballFlightInProgress = false
        ballReturning = false
        armedPress = null
        armedPressKey = null
    }
}

internal data class HomeMorphCorners(
    val radiusDp: Float = 0f,
    val continuous: Boolean = false,
    val capsule: Boolean = false,
) {
    fun radiusPx(source: Rect, density: Float): Float =
        if (capsule) minOf(source.width, source.height) * .5f else radiusDp * density
}

internal class HomeRouteOrigin(
    val bounds: Rect,
    val viewport: Rect,
    val corners: HomeMorphCorners = HomeMorphCorners(),
    val isValid: () -> Boolean,
)

/** Reuse the existing geometry lease checks (window, orientation, density, clipping, attachment). */
@Composable
internal fun Modifier.homeMorphSource(
    key: String,
    state: HomeMorphState?,
    armOnPress: Boolean = false,
    corners: HomeMorphCorners = HomeMorphCorners(),
): Modifier {
    if (state == null) return this
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val stamp = rememberMotionSourceStamp()
    val capture = remember(state, key, stamp, corners) {
        {
            val now: MotionSourceStamp = stamp()
            MotionSourceLease.capture({ coordinates }, now)?.let { lease ->
                HomeRouteOrigin(lease.bounds, now.viewport, corners) { lease.matches(stamp()) }
            }
        }
    }
    DisposableEffect(state, key, capture) {
        state.register(key, capture)
        onDispose { state.unregister(key, capture) }
    }
    return onGloballyPositioned { coordinates = it }
        .then(
            if (!armOnPress) Modifier else Modifier.pointerInput(state, key) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    state.armPress(key)
                }
            },
        )
}
