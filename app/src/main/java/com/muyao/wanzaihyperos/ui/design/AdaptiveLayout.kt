package com.muyao.wanzaihyperos.ui.design

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect

/** A density-independent rectangle used to describe a fold/hinge. */
data class DpRect(val left: Dp, val top: Dp, val right: Dp, val bottom: Dp) {
    val width: Dp get() = right - left
    val height: Dp get() = bottom - top
}

enum class WanzaiFormFactor { COMPACT, FOLD_DUO, TABLET }

data class WanzaiWindowLayout(
    val formFactor: WanzaiFormFactor,
    val widthDp: Dp,
    val heightDp: Dp,
    val hingeBoundsDp: DpRect? = null,
    val isSeparatingHinge: Boolean = false,
    val paneGapDp: Dp = 16.dp,
    val dockMaxWidthDp: Dp = 480.dp,
    val useNavigationRail: Boolean = false,
    val contentMaxWidthDp: Dp = 720.dp,
)

fun computeWanzaiWindowLayout(
    widthDp: Dp,
    heightDp: Dp = 0.dp,
    hingeBoundsDp: DpRect? = null,
    isSeparatingHinge: Boolean = false,
    bookOrTabletopUnfolded: Boolean = false,
): WanzaiWindowLayout {
    val formFactor = when {
        widthDp < 600.dp -> WanzaiFormFactor.COMPACT
        widthDp < 840.dp -> WanzaiFormFactor.FOLD_DUO
        else -> WanzaiFormFactor.TABLET
    }
    val duo = formFactor != WanzaiFormFactor.COMPACT || bookOrTabletopUnfolded || isSeparatingHinge
    val hingeGap = if (isSeparatingHinge && hingeBoundsDp != null) hingeBoundsDp.width else 16.dp
    return WanzaiWindowLayout(
        formFactor = if (duo && formFactor == WanzaiFormFactor.COMPACT) WanzaiFormFactor.FOLD_DUO else formFactor,
        widthDp = widthDp,
        heightDp = heightDp,
        hingeBoundsDp = hingeBoundsDp,
        isSeparatingHinge = isSeparatingHinge,
        paneGapDp = hingeGap,
        dockMaxWidthDp = if (formFactor == WanzaiFormFactor.FOLD_DUO || duo && widthDp < 840.dp) 520.dp else 560.dp,
        useNavigationRail = formFactor == WanzaiFormFactor.TABLET,
        contentMaxWidthDp = if (formFactor == WanzaiFormFactor.TABLET) 1200.dp else 720.dp,
    )
}

val LocalWanzaiWindowLayout = compositionLocalOf { computeWanzaiWindowLayout(360.dp, 800.dp) }

@Composable
fun ProvideWanzaiWindowLayout(content: @Composable () -> Unit) {
    val context = LocalContext.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fallback = remember(maxWidth, maxHeight) { computeWanzaiWindowLayout(maxWidth, maxHeight) }
        var hinge by remember { mutableStateOf<Triple<DpRect?, Boolean, Boolean>?>(null) }
        val activity = context as? Activity
        LaunchedEffect(activity) {
            if (activity == null) return@LaunchedEffect
            WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity)
                .catch { emit(androidx.window.layout.WindowLayoutInfo(emptyList())) }
                .collect { info ->
                    val fold = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
                    val density = activity.resources.displayMetrics.density
                    fun px(value: Int) = (value / density).dp
                    val rect = fold?.bounds?.let { DpRect(px(it.left), px(it.top), px(it.right), px(it.bottom)) }
                    hinge = Triple(rect, fold?.isSeparating == true, fold?.state == FoldingFeature.State.HALF_OPENED)
                }
        }
        val layout = hinge?.let { (rect, separating, halfOpened) ->
            computeWanzaiWindowLayout(maxWidth, maxHeight, rect, separating, halfOpened)
        } ?: fallback
        CompositionLocalProvider(LocalWanzaiWindowLayout provides layout, content = content)
    }
}

@Composable
fun AdaptiveTwoPane(
    modifier: Modifier = Modifier,
    layout: WanzaiWindowLayout = LocalWanzaiWindowLayout.current,
    primary: @Composable () -> Unit,
    secondary: @Composable () -> Unit,
) {
    if (layout.formFactor == WanzaiFormFactor.COMPACT) {
        Box(modifier.fillMaxSize()) { primary() }
        return
    }
    Row(modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(layout.paneGapDp)) {
        Box(Modifier.weight(if (layout.hingeBoundsDp == null) .42f else 1f)) { primary() }
        Box(Modifier.weight(if (layout.hingeBoundsDp == null) .58f else 1f)) { secondary() }
    }
}

@Composable
fun AdaptiveBentoColumns(
    modifier: Modifier = Modifier,
    layout: WanzaiWindowLayout = LocalWanzaiWindowLayout.current,
    content: @Composable (columns: Int) -> Unit,
) {
    Box(modifier.fillMaxWidth()) { content(if (layout.formFactor == WanzaiFormFactor.COMPACT) 1 else 2) }
}
