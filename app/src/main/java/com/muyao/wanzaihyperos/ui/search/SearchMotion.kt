package com.muyao.wanzaihyperos.ui.search

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.CompositionLocalProvider
import kotlin.math.roundToInt
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import io.github.neoruaa.glasmio.ui.GlasmioSearchToolbar
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import com.muyao.wanzaihyperos.ui.design.Motion
import android.os.SystemClock
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import com.kyant.shapes.Capsule
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import io.github.neoruaa.glasmio.core.LocalGlassColors
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.glass.render.Backdrop
import kotlinx.coroutines.CancellationException
import com.muyao.wanzaihyperos.data.AppI18n

internal class SearchSourceLease {
    var attached by mutableStateOf(false)
    var bounds by mutableStateOf(Rect.Zero)
    var window by mutableStateOf(Rect.Zero)

    fun matches(capturedBounds: Rect, capturedWindow: Rect): Boolean =
        attached && capturedBounds.width > 0f && capturedBounds.height > 0f &&
            capturedWindow.width > 0f && capturedWindow.height > 0f &&
            capturedBounds == bounds && capturedWindow == window &&
            bounds.left >= window.left && bounds.top >= window.top &&
            bounds.right <= window.right && bounds.bottom <= window.bottom
}

internal data class SearchOrigin(
    val bounds: Rect,
    val backdrop: Backdrop,
    val isValid: () -> Boolean = { true },
    val returnAllowed: () -> Boolean = { true },
    val restoreFocus: () -> Unit,
) {
    fun canReturn(): Boolean = isValid() && returnAllowed()
}

internal class SearchMotionState {
    private var captured: SearchOrigin? = null
    var origin by mutableStateOf<SearchOrigin?>(null)
        private set
    var expanded by mutableStateOf(false)
        private set
    var pendingFocus by mutableStateOf<SearchOrigin?>(null)
        private set

    fun capture(origin: SearchOrigin) { captured = origin }
    fun openCaptured(returnAllowed: () -> Boolean = { true }): Boolean {
        val capturedSource = captured ?: return false
        captured = null
        val source = capturedSource.copy(returnAllowed = { capturedSource.returnAllowed() && returnAllowed() })
        if (!source.canReturn() || source.bounds.width <= 0f || source.bounds.height <= 0f) return false
        pendingFocus = null
        pendingAction = null
        origin = source
        expanded = true
        return true
    }
    var pendingAction: (() -> Unit)? = null
        private set

    fun close(action: (() -> Unit)? = null) {
        if (!expanded) return
        pendingAction = action
        expanded = false
    }

    fun reopen() {
        if (origin == null) return
        pendingAction = null
        expanded = true
    }
    fun finish(restoreFocus: Boolean = true, expectedOrigin: SearchOrigin? = origin) {
        if (expanded || origin !== expectedOrigin) return
        val source = origin ?: return
        origin = null
        expanded = false
        val action = pendingAction
        pendingAction = null
        pendingFocus = source.takeIf { restoreFocus && it.canReturn() && action == null }
        action?.invoke()
    }
    fun restorePendingFocus() {
        val source = pendingFocus
        pendingFocus = null
        if (origin == null && source?.canReturn() == true) source.restoreFocus()
    }
}

internal val LocalSearchMotion = staticCompositionLocalOf<SearchMotionState?> { null }

@Composable
internal fun SearchSourceContent(state: SearchMotionState, content: @Composable () -> Unit) {
    val covered = state.origin != null
    LaunchedEffect(state.pendingFocus) {
        if (state.pendingFocus != null) {
            withFrameNanos { }
            state.restorePendingFocus()
        }
    }
    Box(Modifier.fillMaxSize()
        .then(if (covered) Modifier.clearAndSetSemantics { } else Modifier)
        .focusProperties {
            canFocus = !covered
            onEnter = { if (covered) cancelFocusChange() }
        }.focusGroup()
        .onPreviewKeyEvent { covered }) { content() }
}

internal fun searchMotionBounds(source: Rect, destination: Rect, progress: Float): Rect {
    val p = progress.coerceIn(0f, 1f)
    fun mix(a: Float, b: Float) = a + (b - a) * p
    return Rect(mix(source.left, destination.left), mix(source.top, destination.top),
        mix(source.right, destination.right), mix(source.bottom, destination.bottom))
}

// GlasmioMessageContextMenu presentation, action and outside-dismiss springs.
private const val SEARCH_OPEN_STIFFNESS = 385.5314f
private const val SEARCH_ACTION_STIFFNESS = 322.2728f
private const val SEARCH_CLOSE_STIFFNESS = 246.7401f
private const val SEARCH_OPEN_DAMPING = .8f
private const val SEARCH_CLOSE_DAMPING = .85f
private val searchMaterialEase = FastOutSlowInEasing

internal fun searchSpring(open: Boolean, selecting: Boolean = false) = spring<Float>(
    dampingRatio = if (open) SEARCH_OPEN_DAMPING else SEARCH_CLOSE_DAMPING,
    stiffness = when {
        open -> SEARCH_OPEN_STIFFNESS
        selecting -> SEARCH_ACTION_STIFFNESS
        else -> SEARCH_CLOSE_STIFFNESS
    },
    visibilityThreshold = .001f,
)

internal fun searchMaterialProgress(progress: Float): Float =
    searchMaterialEase.transform(progress.coerceIn(0f, 1f))

internal fun searchBackdropAlpha(progress: Float): Float =
    searchMaterialEase.transform(((progress - .18f) / .48f).coerceIn(0f, 1f))

internal fun searchResultsReveal(progress: Float): Float =
    // Results begin staging with the toolbar rather than leaving an opaque blank page
    // through the first 70% of the morph; this keeps the underlying home from flashing white.
    ((progress - .28f) / .34f).coerceIn(0f, 1f)

internal data class SearchBarMotion(val top: Dp, val end: Dp, val progress: () -> Float)

internal class SearchAnimationOwner {
    var job: Job? = null
    var interactive = false
    var alive = true
    var releaseVelocity: Float? = null
    private var generation = 0

    fun interrupt(presentedVelocity: Float): Int {
        releaseVelocity = presentedVelocity.takeIf { it.isFinite() }?.coerceIn(-8f, 8f)
        return claim()
    }

    fun takeVelocity(fallback: Float): Float {
        val velocity = releaseVelocity ?: fallback
        releaseVelocity = null
        return velocity.takeIf { it.isFinite() }?.coerceIn(-8f, 8f) ?: 0f
    }

    fun claim(): Int = ++generation
    fun owns(token: Int): Boolean = alive && generation == token
}

internal fun searchWindowChanged(previous: Rect, current: Rect): Boolean =
    previous != Rect.Zero && (previous.width != current.width || previous.topLeft != current.topLeft)

internal fun searchPredictiveProgress(start: Float, back: Float, backStart: Float = 0f): Float {
    val current = if (start.isFinite()) start.coerceIn(0f, 1f) else 1f
    val first = if (backStart.isFinite()) backStart.coerceIn(0f, 1f) else 0f
    val value = if (back.isFinite()) back.coerceIn(0f, 1f) else first
    return if (value >= first) {
        val fraction = if (first >= 1f) 0f else (value - first) / (1f - first)
        current * (1f - fraction)
    } else {
        current + (1f - current) * (first - value) / first
    }
}

internal data class SearchFrame(val boundsInWindow: Rect, val radius: Float)

/** Draw-owned history, not Compose state: losing a source must not invent a new return target. */
internal class SearchPresentation {
    private var last: SearchFrame? = null
    private var fallback: SearchFrame? = null
    private var fallbackProgress = 0f
    val sourceLost: Boolean get() = fallback != null

    fun frame(source: Rect, window: Rect, progress: Float, valid: Boolean, open: Boolean): SearchFrame {
        val p = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 1f
        if (!valid && fallback == null) {
            fallback = last ?: SearchFrame(window, window.height * .5f)
            fallbackProgress = p
        }
        val base = fallback
        val result = if (base == null) {
            val bounds = searchMotionBounds(source, window, p)
            SearchFrame(bounds, bounds.height * .5f)
        } else if (!open) {
            last ?: base
        } else {
            val phase = if (fallbackProgress >= 1f) 1f else
                ((p - fallbackProgress) / (1f - fallbackProgress)).coerceIn(0f, 1f)
            val bounds = searchMotionBounds(base.boundsInWindow, window, phase)
            SearchFrame(bounds, bounds.height * .5f)
        }
        last = result
        return result
    }
}

@Composable
internal fun SearchToolbar(
    field: TextFieldValue,
    update: (TextFieldValue) -> Unit,
    focus: FocusRequester,
    close: () -> Unit,
    bar: SearchBarMotion?,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    // Only the bar remeasures. Its outer bounds, the result list and the IME anchor stay put.
    val p = bar?.progress?.invoke() ?: 1f
    val colors = LocalGlassColors.current
    val movingBar = Modifier.fillMaxWidth().layout { measurable, constraints ->
        val full = constraints.maxWidth
        val start = 48.dp.roundToPx().coerceAtMost(full)
        val width = (start + (full - start) * p).roundToInt()
        val child = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(full, child.height) { child.place(full - width, 0) }
    }
    Box(
        modifier = Modifier.fillMaxWidth().height(48.dp).padding(start = 16.dp, end = bar?.end ?: 16.dp)
            .clickable(interactionSource = null, indication = null) {
                if (focus.requestFocus()) keyboard?.show()
            },
    ) {
        GlasmioSearchToolbar(
            query = field, onQueryChange = update, onSearch = { keyboard?.hide() },
            onCancel = close, cancelLabel = AppI18n.s(R.string.i18n_search_0001), placeholder = AppI18n.s(R.string.i18n_search_0002),
            focusRequester = focus, autoFocus = false, morphProgress = p,
            modifier = movingBar.height(48.dp),
        )
    }
}

/** Only this host owns reveal, reversal and completion. */
@Composable
internal fun SearchMotionHost(
    state: SearchMotionState,
    content: @Composable (Boolean, SearchBarMotion, () -> Unit, (() -> Unit) -> Unit) -> Unit,
) {
    val source = state.origin ?: return
    val motion = rememberMotion()
    val scope = rememberCoroutineScope()
    val progress = remember(source) { Animatable(0f) }
    val fade = remember(source) { Animatable(if (motion.canMove) 1f else 0f) }
    val presentation = remember(source) { SearchPresentation() }
    val owner = remember(source) { SearchAnimationOwner() }
    var windowBounds by remember(source) { mutableStateOf(Rect.Zero) }
    var geometryInvalid by remember(source) { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val signature = configuration.screenWidthDp to configuration.orientation
    val originalSignature = remember(source) { signature }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val canReturn = source.canReturn() && !geometryInvalid && signature == originalSignature
    val latestCanReturn by rememberUpdatedState(canReturn)
    val latestMove by rememberUpdatedState(motion.canMove)
    val systemAnimationsEnabled = com.muyao.wanzaihyperos.ui.design.MotionPrefs.systemAnimationsEnabled
    val latestSystemAnimationsEnabled by rememberUpdatedState(systemAnimationsEnabled)
    val appReduceMotion = com.muyao.wanzaihyperos.data.UiPrefs.reduceMotion
    val latestAppReduceMotion by rememberUpdatedState(appReduceMotion)
    val expanded = state.expanded
    val currentSession: () -> Boolean = { owner.alive && state.origin === source }

    suspend fun settle(open: Boolean, velocity: Float, token: Int) {
        if (!currentSession() || !owner.owns(token)) return
        if (!latestSystemAnimationsEnabled) {
            progress.snapTo(if (open) 1f else 0f)
            fade.snapTo(if (open) 1f else 0f)
        } else if (latestAppReduceMotion) {
            progress.snapTo(if (open) 1f else 0f)
            fade.animateTo(if (open) 1f else 0f, tween(140))
        } else if ((!latestCanReturn || presentation.sourceLost) && !open) {
            // Keep the last drawn window-space boundary while fading; never shrink to stale coordinates.
            fade.animateTo(0f, tween(Motion.FAST_MS))
        } else {
            val target = if (open) 1f else 0f
            if (latestMove) progress.animateTo(target,
                searchSpring(open, selecting = state.pendingAction != null),
                initialVelocity = velocity.takeIf { it.isFinite() }?.coerceIn(-8f, 8f) ?: 0f)
            else progress.animateTo(target, tween(Motion.FAST_MS))
        }
        currentCoroutineContext().ensureActive()
        if (!currentSession() || !owner.owns(token)) return
        if (!open && !state.expanded) state.finish(restoreFocus = latestCanReturn, expectedOrigin = source)
    }

    fun dismiss(action: (() -> Unit)? = null) {
        if (currentSession() && state.expanded) {
            keyboard?.hide()
            focusManager.clearFocus(force = true)
            // Let the target effect cancel the spring. A close/reopen in a single frame
            // may be coalesced and must not leave a cancelled animation at half width.
            if (owner.interactive) owner.interrupt(progress.velocity)
            owner.interactive = false
            state.close(action)
        }
    }
    val close: () -> Unit = { dismiss() }
    DisposableEffect(source) {
        onDispose { owner.alive = false; owner.job?.cancel(); keyboard?.hide() }
    }
    LaunchedEffect(source, expanded, motion.canMove, systemAnimationsEnabled, canReturn, appReduceMotion) {
        if (owner.interactive || !currentSession()) return@LaunchedEffect
        if (expanded && motion.canMove && !appReduceMotion) fade.snapTo(1f)
        val token = owner.claim()
        val velocity = owner.takeVelocity(progress.velocity)
        owner.job?.cancel()
        if (owner.owns(token) && currentSession()) {
            owner.job = scope.launch { settle(expanded, velocity, token) }
        }
    }

    val predictive = com.muyao.wanzaihyperos.data.UiPrefs.themeCustomization.predictiveBack && motion.canMove
    // IME owns its first Back. Once it is gone the search host owns the entire reverse path.
    BackHandler(enabled = !imeVisible && !predictive, onBack = close)
    PredictiveBackHandler(enabled = !imeVisible && predictive) { events ->
        // Keep Back consumed during exit without cancelling its only completion owner.
        if (!state.expanded || !currentSession()) {
            events.collect { }
            return@PredictiveBackHandler
        }
        val velocityBeforeGesture = progress.velocity.takeIf { it.isFinite() }?.coerceIn(-8f, 8f) ?: 0f
        val interruptedJob = owner.job
        val token = owner.claim()
        owner.interactive = true
        interruptedJob?.cancel()
        val start = progress.value
        var previous = start
        var previousTime = SystemClock.uptimeMillis()
        var velocity = velocityBeforeGesture
        try {
            interruptedJob?.join()
            if (!owner.owns(token) || !currentSession()) return@PredictiveBackHandler
            var backStart: Float? = null
            events.collect { event ->
                if (owner.owns(token) && currentSession() && state.expanded) {
                    val firstEvent = backStart ?: event.progress.coerceIn(0f, 1f).also { backStart = it }
                    val value = searchPredictiveProgress(start, event.progress, firstEvent)
                    val now = SystemClock.uptimeMillis()
                    val dt = now - previousTime
                    if (dt > 0) velocity = ((value - previous) * 1000f / dt).coerceIn(-8f, 8f)
                    previous = value; previousTime = now
                    progress.snapTo(value)
                }
            }
            if (owner.owns(token)) owner.interactive = false
            if (owner.owns(token) && currentSession() && state.expanded) {
                keyboard?.hide(); focusManager.clearFocus(force = true)
                owner.releaseVelocity = velocity
                // The expanded effect owns completion without a second page translation.
                state.close()
            }
        } catch (cancelled: CancellationException) {
            if (owner.owns(token)) owner.interactive = false
            if (owner.owns(token) && currentSession() && state.expanded) {
                // Recovery must outlive the cancelled gesture coroutine, but not its composition.
                val recoveryToken = owner.interrupt(velocity)
                val handoffVelocity = owner.takeVelocity(0f)
                owner.job = scope.launch { settle(true, handoffVelocity, recoveryToken) }
            }
            throw cancelled
        }
    }
    Box(Modifier.fillMaxSize().semantics { paneTitle = AppI18n.s(R.string.i18n_search_0003) }.onGloballyPositioned {
        val current = it.boundsInWindow()
        if (searchWindowChanged(windowBounds, current)) geometryInvalid = true
        // Ignore height-only IME resizing when validating the captured source.
        windowBounds = current
    }) {
        Box(Modifier.fillMaxSize().clearAndSetSemantics { }.focusProperties { canFocus = false }
            .clickable(interactionSource = null, indication = null, onClick = close))
        if (windowBounds.width > 0f) {
            val origin = source.bounds.translate(-windowBounds.topLeft)
            val inset = with(density) { 16.dp.toPx() }
            val top = with(density) { origin.top.coerceAtLeast(0f).toDp() }
            val end = with(density) { (windowBounds.width - origin.right).coerceAtLeast(0f).toDp() }
            val target = Rect(windowBounds.left + inset, source.bounds.top, source.bounds.right, source.bounds.bottom)
            val bar = remember(source, target, top, end, canReturn, motion.canMove, appReduceMotion) {
                SearchBarMotion(top, end) {
                    if (!motion.canMove || appReduceMotion) 1f else {
                        val frame = presentation.frame(source.bounds, target, progress.value, canReturn, state.expanded)
                        ((source.bounds.left - frame.boundsInWindow.left) /
                            (source.bounds.left - target.left).coerceAtLeast(1f)).coerceIn(0f, 1f)
                    }
                }
            }
            Box(Modifier.fillMaxSize().graphicsLayer {
                alpha = if (!motion.canMove || appReduceMotion) fade.value
                    else if (presentation.sourceLost || !canReturn) fade.value else 1f
            }) {
                CompositionLocalProvider(com.muyao.wanzaihyperos.nav.LocalMorphNavTracker provides null) {
                    content(expanded, bar, close, { action -> dismiss(action) })
                }
            }
            // Do not let an invisible result intercept a tap intended to dismiss search.
            val coverResults by remember(bar, expanded) { derivedStateOf { !expanded || bar.progress() < .55f } }
            if (!expanded) {
                // A tap on the shrinking editor reopens search instead of just waking the IME.
                Box(Modifier.fillMaxWidth().padding(top = top).height(48.dp).clearAndSetSemantics { }
                    .clickable(interactionSource = null, indication = null, onClick = state::reopen))
            }
            if (coverResults) {
                Box(Modifier.fillMaxSize().padding(top = top + 48.dp).clearAndSetSemantics { }
                    .clickable(interactionSource = null, indication = null, onClick = close))
            }
            if (canReturn) {
                val anchor = Modifier.offset { IntOffset(origin.left.roundToInt(), origin.top.roundToInt()) }.size(48.dp)
                // The source remains tappable while the toolbar's cancel control is still narrow.
                Box(anchor.clearAndSetSemantics { }.clickable(interactionSource = null, indication = null) {
                    if (state.expanded) close() else state.reopen()
                })
            }
        }
    }
}
