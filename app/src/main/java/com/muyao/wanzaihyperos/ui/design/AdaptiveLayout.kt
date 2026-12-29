package com.muyao.wanzaihyperos.ui.design

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect

/** A density-independent rectangle used to describe a fold/hinge. */
data class DpRect(val left: Dp, val top: Dp, val right: Dp, val bottom: Dp) {
    val width: Dp get() = right - left
    val height: Dp get() = bottom - top
}

enum class WanzaiFormFactor { COMPACT, PASSPORT, FOLD_INNER, TABLET, FOLD_DUO }
enum class WindowPosture { FLAT, BOOK, TABLETOP }
enum class NavigationPlacement { FLOATING_BOTTOM, FLOATING_START, FLOATING_END }
enum class PaneArrangement { SINGLE, SIDE_BY_SIDE, STACKED }
enum class FoldAxis { VERTICAL, HORIZONTAL }

data class FoldRegion(
    val boundsPx: IntRect,
    val axis: FoldAxis,
    val separating: Boolean,
    val fullyOccluding: Boolean,
    val halfOpened: Boolean,
)
data class PaneInsets(val start: Dp = 0.dp, val top: Dp = 0.dp, val end: Dp = 0.dp, val bottom: Dp = 0.dp)
data class WanzaiContentInsets(
    val primary: PaneInsets = PaneInsets(),
    val secondary: PaneInsets? = null,
    val useBottomNavigation: Boolean = true,
)
val LocalWanzaiContentInsets = compositionLocalOf { WanzaiContentInsets() }

data class WanzaiWindowLayout(
    val formFactor: WanzaiFormFactor,
    val posture: WindowPosture,
    val windowPx: IntRect,
    val safeBoundsPx: IntRect,
    val widthDp: Dp,
    val heightDp: Dp,
    val folds: List<FoldRegion>,
    val reservedRegionsPx: List<IntRect>,
    val navigation: NavigationPlacement,
    val navigationBoundsPx: IntRect?,
    val arrangement: PaneArrangement,
    val primaryPanePx: IntRect,
    val secondaryPanePx: IntRect?,
    val dockMaxWidthDp: Dp,
    val paneGapDp: Dp,
    val contentMaxWidthDp: Dp,
    val geometryRevision: Long,
    val hingeBoundsDp: DpRect? = null,
) {
    val useNavigationRail get() = navigation != NavigationPlacement.FLOATING_BOTTOM
    val isDualPane get() = secondaryPanePx != null
    val isCompactRail get() = formFactor == WanzaiFormFactor.PASSPORT
    val railWidthDp get() = if (isCompactRail) 58.dp else 64.dp
    val isSeparatingHinge get() = folds.any { it.separating }
}

private fun IntRect.intersectsFold(other: IntRect): Boolean =
    left <= other.right && right >= other.left && top <= other.bottom && bottom >= other.top &&
        (width > 0 || height > 0)
private fun IntRect.widthDp(density: Float) = width / density
private fun IntRect.heightDp(density: Float) = height / density
private fun IntRect.valid() = right > left && bottom > top

fun computeWanzaiWindowLayoutPx(
    windowPx: IntRect,
    density: Float,
    folds: List<FoldRegion> = emptyList(),
    safeBoundsPx: IntRect = windowPx,
    geometryRevision: Long = 0L,
): WanzaiWindowLayout {
    val d = density.coerceAtLeast(0.1f)
    val widthDp = (safeBoundsPx.width / d).dp; val heightDp = (safeBoundsPx.height / d).dp
    val validFolds = folds.filter { it.boundsPx.intersectsFold(safeBoundsPx) }
    val fold = validFolds.firstOrNull()
    val reserved = validFolds.map { f ->
        val b = f.boundsPx
        val expand = (8f * d).toInt()
        if (f.axis == FoldAxis.VERTICAL) IntRect((b.left - expand).coerceAtLeast(safeBoundsPx.left), b.top, (b.right + expand).coerceAtMost(safeBoundsPx.right), b.bottom)
        else IntRect(b.left, (b.top - expand).coerceAtLeast(safeBoundsPx.top), b.right, (b.bottom + expand).coerceAtMost(safeBoundsPx.bottom))
    }
    fun single(region: IntRect = safeBoundsPx) = WanzaiWindowLayout(
        formFactor = WanzaiFormFactor.COMPACT, posture = WindowPosture.FLAT, windowPx = windowPx, safeBoundsPx = safeBoundsPx,
        widthDp = widthDp, heightDp = heightDp, folds = validFolds, reservedRegionsPx = reserved, navigation = NavigationPlacement.FLOATING_BOTTOM,
        navigationBoundsPx = null, arrangement = PaneArrangement.SINGLE, primaryPanePx = region, secondaryPanePx = null,
        dockMaxWidthDp = 480.dp, paneGapDp = 16.dp, contentMaxWidthDp = 720.dp, geometryRevision = geometryRevision,
        hingeBoundsDp = fold?.boundsPx?.let { DpRect((it.left / d).dp, (it.top / d).dp, (it.right / d).dp, (it.bottom / d).dp) }
    )
    if (fold != null) {
        val b = fold.boundsPx
        val isHorizontalFold = fold.axis == FoldAxis.HORIZONTAL
        // Tabletop (STACKED) ONLY when physically half-opened with a horizontal fold.
        // A FLAT horizontal fold in portrait (e.g. 1672x2364 unfolded portrait) must stay a clean
        // single continuous canvas with the right-hand rail—never split with a giant void!
        if (isHorizontalFold && !fold.halfOpened) {
            return single(safeBoundsPx).copy(
                formFactor = WanzaiFormFactor.FOLD_INNER,
                posture = WindowPosture.FLAT,
                navigation = NavigationPlacement.FLOATING_END,
                arrangement = PaneArrangement.SINGLE,
                dockMaxWidthDp = 520.dp,
                paneGapDp = 16.dp,
                contentMaxWidthDp = 1200.dp,
            )
        }
        val tabletop = isHorizontalFold && fold.halfOpened
        val posture = if (tabletop) WindowPosture.TABLETOP else WindowPosture.BOOK
        val leftRegion = IntRect(safeBoundsPx.left, safeBoundsPx.top, (b.left - (8*d).toInt()).coerceAtLeast(safeBoundsPx.left), safeBoundsPx.bottom)
        val rightRegion = IntRect((b.right + (8*d).toInt()).coerceAtMost(safeBoundsPx.right), safeBoundsPx.top, safeBoundsPx.right, safeBoundsPx.bottom)
        val topRegion = IntRect(safeBoundsPx.left, safeBoundsPx.top, safeBoundsPx.right, (b.top - (8*d).toInt()).coerceAtLeast(safeBoundsPx.top))
        val bottomRegion = IntRect(safeBoundsPx.left, (b.bottom + (8*d).toInt()).coerceAtMost(safeBoundsPx.bottom), safeBoundsPx.right, safeBoundsPx.bottom)
        val a = if (tabletop) topRegion else leftRegion; val z = if (tabletop) bottomRegion else rightRegion
        val enough = a.valid() && z.valid() && (if (tabletop) a.heightDp(d) >= 240 && z.heightDp(d) >= 240 else a.widthDp(d) >= 260 && z.widthDp(d) >= 260)
        if (!enough) return single(safeBoundsPx).copy(
            formFactor = WanzaiFormFactor.FOLD_INNER,
            posture = posture,
            navigation = NavigationPlacement.FLOATING_END,
            folds = validFolds,
            reservedRegionsPx = reserved,
        )
        return single(a).copy(
            formFactor = WanzaiFormFactor.FOLD_INNER,
            posture = posture,
            navigation = NavigationPlacement.FLOATING_END,
            arrangement = if (tabletop) PaneArrangement.STACKED else PaneArrangement.SIDE_BY_SIDE,
            primaryPanePx = a,
            secondaryPanePx = z,
            dockMaxWidthDp = 520.dp,
            paneGapDp = 20.dp,
            contentMaxWidthDp = 1200.dp,
        )
    }
    // Wide-short Passport outer screen (e.g. Xiaomi 18 Fold 424.7dp x 622.5dp, ratio >= 0.65):
    // iPhone Duo right-anchored compact Glasmio liquid glass rail to preserve vertical reading height.
    val ratio = widthDp.value / heightDp.value.coerceAtLeast(1f)
    if (widthDp >= 380.dp && heightDp <= 700.dp && ratio >= .65f && widthDp < 840.dp) {
        return single(safeBoundsPx).copy(
            formFactor = WanzaiFormFactor.PASSPORT,
            navigation = NavigationPlacement.FLOATING_END,
            arrangement = PaneArrangement.SINGLE,
            dockMaxWidthDp = 520.dp,
            contentMaxWidthDp = 720.dp,
        )
    }
    if (widthDp >= 840.dp || (widthDp >= 600.dp && widthDp > heightDp)) {
        val gap = (12 * d).toInt(); val split = (safeBoundsPx.width * .45f).toInt()
        val a = IntRect(safeBoundsPx.left, safeBoundsPx.top, safeBoundsPx.left + split - gap / 2, safeBoundsPx.bottom)
        val z = IntRect(a.right + gap, safeBoundsPx.top, safeBoundsPx.right, safeBoundsPx.bottom)
        if (a.widthDp(d) >= 260 && z.widthDp(d) >= 300) {
            return single(a).copy(
                formFactor = WanzaiFormFactor.TABLET,
                navigation = NavigationPlacement.FLOATING_END,
                arrangement = PaneArrangement.SIDE_BY_SIDE,
                primaryPanePx = a,
                secondaryPanePx = z,
                paneGapDp = 20.dp,
                contentMaxWidthDp = 1200.dp,
            )
        }
    }
    if (widthDp >= 600.dp) {
        return single(safeBoundsPx).copy(
            formFactor = WanzaiFormFactor.FOLD_INNER,
            navigation = NavigationPlacement.FLOATING_END,
            arrangement = PaneArrangement.SINGLE,
            dockMaxWidthDp = 520.dp,
            contentMaxWidthDp = 1200.dp,
        )
    }
    return single()
}

fun computeWanzaiWindowLayout(widthDp: Dp, heightDp: Dp = 0.dp, hingeBoundsDp: DpRect? = null, isSeparatingHinge: Boolean = false, bookOrTabletopUnfolded: Boolean = false): WanzaiWindowLayout {
    val d = 1f
    val window = IntRect(0, 0, widthDp.value.toInt(), heightDp.value.toInt())
    val folds = hingeBoundsDp?.let { listOf(FoldRegion(IntRect(it.left.value.toInt(), it.top.value.toInt(), it.right.value.toInt(), it.bottom.value.toInt()), if (it.width >= it.height) FoldAxis.HORIZONTAL else FoldAxis.VERTICAL, isSeparatingHinge, true, bookOrTabletopUnfolded)) } ?: emptyList()
    return computeWanzaiWindowLayoutPx(window, d, folds, window)
}

val LocalWanzaiWindowLayout = compositionLocalOf { computeWanzaiWindowLayout(360.dp, 800.dp) }

@Composable
fun ProvideWanzaiWindowLayout(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val activity = remember(context) { var c = context; while (c is ContextWrapper && c !is Activity) c = c.baseContext; c as? Activity }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        var rootPx by remember { mutableStateOf(IntRect.Zero) }
        var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        var folds by remember { mutableStateOf(emptyList<FoldRegion>()) }
        var revision by remember { mutableStateOf(0L) }
        LaunchedEffect(activity, density) {
            if (activity == null) return@LaunchedEffect
            WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).catch { emit(androidx.window.layout.WindowLayoutInfo(emptyList())) }.collect { info ->
                val next = info.displayFeatures.filterIsInstance<FoldingFeature>().map { f ->
                    val b = f.bounds; val local = IntRect((b.left - origin.x).toInt(), (b.top - origin.y).toInt(), (b.right - origin.x).toInt(), (b.bottom - origin.y).toInt())
                    FoldRegion(local, if (b.width() >= b.height()) FoldAxis.HORIZONTAL else FoldAxis.VERTICAL, f.isSeparating, f.occlusionType == FoldingFeature.OcclusionType.FULL, f.state == FoldingFeature.State.HALF_OPENED)
                }
                if (next != folds) { folds = next; revision++ }
            }
        }
        val initialPx = IntRect(0, 0, constraints.maxWidth.coerceAtLeast(0), constraints.maxHeight.coerceAtLeast(0))
        val effectiveRootPx = if (rootPx.width > 0 && rootPx.height > 0) rootPx else initialPx
        val layout = remember(effectiveRootPx, density.density, folds, revision) {
            computeWanzaiWindowLayoutPx(effectiveRootPx, density.density, folds, effectiveRootPx, revision)
        }
        val insets = remember(layout) { computeWanzaiContentInsets(layout, 56.dp) }
        CompositionLocalProvider(LocalWanzaiWindowLayout provides layout, LocalWanzaiContentInsets provides insets) {
            Box(Modifier.fillMaxSize().onGloballyPositioned { c ->
                val p = c.positionInWindow(); origin = p; val next = IntRect(0, 0, c.size.width, c.size.height); if (next != rootPx) { rootPx = next; revision++ }
            }) { content() }
        }
    }
}

fun computeWanzaiContentInsets(layout: WanzaiWindowLayout, navBarHeightDp: Dp): WanzaiContentInsets =
    when (layout.navigation) {
        NavigationPlacement.FLOATING_END -> {
            val railInset = layout.railWidthDp + 14.dp
            val primaryEnd = if (layout.arrangement == PaneArrangement.SIDE_BY_SIDE) 0.dp else railInset
            WanzaiContentInsets(
                primary = PaneInsets(end = primaryEnd, bottom = 16.dp),
                secondary = layout.secondaryPanePx?.let { PaneInsets(end = railInset, bottom = 16.dp) },
                useBottomNavigation = false,
            )
        }
        NavigationPlacement.FLOATING_START -> {
            val railInset = layout.railWidthDp + 20.dp
            val secondaryStart = if (layout.arrangement == PaneArrangement.STACKED) railInset else 0.dp
            WanzaiContentInsets(
                primary = PaneInsets(start = railInset, bottom = 16.dp),
                secondary = layout.secondaryPanePx?.let { PaneInsets(start = secondaryStart, bottom = 16.dp) },
                useBottomNavigation = false,
            )
        }
        NavigationPlacement.FLOATING_BOTTOM -> WanzaiContentInsets(
            primary = PaneInsets(bottom = navBarHeightDp),
            secondary = null,
            useBottomNavigation = true,
        )
    }

@Composable
fun AdaptiveBentoColumns(modifier: Modifier = Modifier, layout: WanzaiWindowLayout = LocalWanzaiWindowLayout.current, content: @Composable (columns: Int) -> Unit) { Box(modifier.fillMaxWidth()) { content(if (layout.isDualPane) 2 else 1) } }
