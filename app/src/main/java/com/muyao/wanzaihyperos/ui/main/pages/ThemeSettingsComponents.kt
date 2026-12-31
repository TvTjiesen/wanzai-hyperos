package com.muyao.wanzaihyperos.ui.main.pages

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.neoruaa.glasmio.glass.glasmioMenuAnchor
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.ui.components.WanzaiSegmentedControl
import com.muyao.wanzaihyperos.ui.design.*
import io.github.neoruaa.glasmio.core.GlassQuality
import kotlinx.coroutines.flow.collect
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

private val LocalThemeSectionTransition = compositionLocalOf { false }

@Composable
private fun Transition<Boolean>.sectionProgress(label: String): State<Float> {
    val animate = rememberMotion().canMove
    return animateFloat(
        transitionSpec = { if (animate) spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow) else snap() },
        label = label,
    ) { if (it) 1f else 0f }
}

@Composable
internal fun ThemeExpandableSection(
    title: String, summary: String, icon: SettingIcon, expanded: Boolean, enabled: Boolean,
    toggle: () -> Unit, content: @Composable ColumnScope.() -> Unit,
) {
    val transition = updateTransition(expanded, label = "ThemeSection")
    val progress = transition.sectionProgress("ThemeSectionProgress")
    Column(Modifier.fillMaxWidth()) {
        ThemeExpandableHeader(title, summary, icon, expanded, enabled, toggle, progress)
        if (expanded || transition.currentState || transition.isRunning) {
            val accessibility = if (expanded) Modifier else Modifier.semantics { hideFromAccessibility() }
            val surface = MiuixTheme.colorScheme.surface
            val staticBackdrop = remember { io.github.neoruaa.glasmio.glass.render.backdrops.emptyBackdrop() }
            CompositionLocalProvider(
                io.github.neoruaa.glasmio.glass.LocalBlurBackdrop provides staticBackdrop,
                io.github.neoruaa.glasmio.glass.LocalGlassBackdrop provides staticBackdrop,
            ) {
            CompositionLocalProvider(LocalThemeSectionTransition provides true) {
                Column(Modifier.fillMaxWidth().then(accessibility)
                    .clip(RoundedCornerShape(bottomStart = Dims.cardCorner, bottomEnd = Dims.cardCorner))
                    .background(surface)
                    .clipToBounds()
                    .graphicsLayer {
                        val p = progress.value.coerceIn(0f, 1f)
                        alpha = p
                        translationY = -10.dp.toPx() * (1f - p)
                    }
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minHeight = 0))
                        val height = (placeable.height * progress.value.coerceIn(0f, 1f)).roundToInt()
                        layout(placeable.width, constraints.constrainHeight(height)) { placeable.placeRelative(0, 0) }
                    }, content = content)
            }
            }
        }
    }
}

@Composable
private fun ThemeExpandableHeader(
    title: String, summary: String, icon: SettingIcon, expanded: Boolean, enabled: Boolean,
    toggle: () -> Unit, progress: State<Float>,
) {
    val shape = remember(progress) { ThemeSectionHeaderShape(progress) }
    AppearanceSectionHeader(title, summary, icon, expanded, enabled, toggle, shape = shape)
}

/** Reads animated progress only when Compose resolves the clip outline, not during composition. */
private class ThemeSectionHeaderShape(private val progress: State<Float>) : Shape {
    override fun createOutline(size: Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: Density): Outline {
        val top = with(density) { Dims.cardCorner.toPx() }
        val bottom = top * (1f - progress.value.coerceIn(0f, 1f))
        return Outline.Rounded(
            androidx.compose.ui.geometry.RoundRect(
                left = 0f, top = 0f, right = size.width, bottom = size.height,
                topLeftCornerRadius = androidx.compose.ui.geometry.CornerRadius(top),
                topRightCornerRadius = androidx.compose.ui.geometry.CornerRadius(top),
                bottomRightCornerRadius = androidx.compose.ui.geometry.CornerRadius(bottom),
                bottomLeftCornerRadius = androidx.compose.ui.geometry.CornerRadius(bottom),
            )
        )
    }
}

@Composable
internal fun Modifier.themeSegment(last: Boolean): Modifier {
    val surface = MiuixTheme.colorScheme.surface
    val inExpandedSection = LocalThemeSectionTransition.current
    // 卡面圆角只走统一 token：原来这里写死 24dp，与外观页其它卡面的 Dims.cardCorner(18dp)
    // 在同一屏里相差 6dp，相邻两个 item 的边一眼能看出错开；CornerTierTest 不扫本文件，抓不到。
    val corner = Dims.cardCorner
    if (!inExpandedSection) {
        // 不挂在 ThemeExpandableSection 里的段落（「概览」「首页布局」）以前直接 return this，
        // 内容就裸铺在页面底色上：既没有卡面，左右边缘也和下面的折叠卡对不齐。
        // 补 clip：另一分支有 clipToBounds()，这里若只画底色不裁，将来内容溢出会「底色圆角、
        // 内容直角」地穿帮。
        val shape = RoundedCornerShape(corner)
        return clip(shape).background(surface, shape)
    }
    val divider = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.45f)
    return Modifier.drawBehind {
        if (!last) {
            val stroke = 0.5.dp.toPx()
            drawLine(divider, Offset(16.dp.toPx(), size.height - stroke),
                Offset(size.width - 16.dp.toPx(), size.height - stroke), stroke)
        }
    }
}

@Composable
internal fun ThemeSettingSegment(last: Boolean = false, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().themeSegment(last).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

/** Preview detents locally while dragging; persist only the settled choice. */

@Composable
internal fun ThemeOptionMenu(
    title: String, selected: String, enabled: Boolean, options: List<String>, onSelect: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val motion = rememberMotion()
    io.github.neoruaa.glasmio.ui.GlasmioMenu(
        expanded = open && enabled,
        onExpandedChange = { open = it && enabled },
        itemCount = options.size,
        modifier = Modifier.fillMaxWidth(),
        morphFromAnchor = motion.canMove && !motion.highContrast,
        reduceMotion = !motion.canMove || motion.highContrast,
        anchor = { toggle ->
            SettingRow(
                icon = SettingIcon.Screen, tint = MiuixTheme.colorScheme.onSurface,
                title = title, subtitle = selected, onClick = toggle.takeIf { enabled },
                // 与折叠卡标题同一处理：尾件是固定宽度的箭头，窄屏／大字号下掉到副标题
                // 下面会变成左对齐的孤零零一只箭头（业主报的「展开箭头偏左」）。
                trailingInline = true,
            )
        },
    ) { childBackdrop, close ->
        options.forEachIndexed { index, label ->
            io.github.neoruaa.glasmio.ui.GlasmioMenuItem(
                title = label, systemName = if (label == selected) "checkmark" else null,
                backdrop = childBackdrop,
                onClick = { onSelect(index); close() },
            )
        }
    }
}

@Composable
internal fun ThemePagerMenu(
    selected: String, enabled: Boolean, options: List<String>, onSelect: (Int) -> Unit,
) {
    val motion = rememberMotion()
    if (!motion.canMove || motion.highContrast || options.size != 4) {
        ThemeOptionMenu(AppI18n.s(R.string.i18n_main_0376), selected, enabled, options, onSelect)
        return
    }
    var open by remember { mutableStateOf(false) }
    val source = io.github.neoruaa.glasmio.glass.rememberGlasmioMenuAnchorState()
    Box(Modifier.fillMaxWidth().glasmioMenuAnchor(source)) {
        SettingRow(icon = SettingIcon.Screen, tint = MiuixTheme.colorScheme.onSurface,
            title = AppI18n.s(R.string.i18n_main_0376), subtitle = selected, onClick = { open = true }.takeIf { enabled },
            trailingInline = true)
    }
    if (open) {
        val choices = options.take(3).mapIndexed { index, label ->
            io.github.neoruaa.glasmio.ui.GlasmioCascadingMenuItem(title = label,
                systemName = if (label == selected) "checkmark" else null,
                onClick = { onSelect(index) })
        }
        io.github.neoruaa.glasmio.ui.GlasmioCascadingMenu(
            anchorBounds = source.bounds, menuAnchorState = source,
            title = AppI18n.s(R.string.i18n_main_0376), expandedDescription = AppI18n.s(R.string.i18n_main_0377), collapsedDescription = selected,
            onDismiss = { open = false },
            items = listOf(
                io.github.neoruaa.glasmio.ui.GlasmioCascadingMenuItem(title = AppI18n.s(R.string.i18n_main_0378),
                    subtitle = selected.takeIf { it != options.last() }, children = choices),
                io.github.neoruaa.glasmio.ui.GlasmioCascadingMenuItem(title = options.last(),
                    systemName = if (selected == options.last()) "checkmark" else null,
                    onClick = { onSelect(3) }),
            ),
        )
    }
}

internal fun themePreviewAspect(widthDp: Int, heightDp: Int): Float =
    (widthDp.toFloat() / heightDp).takeIf { it.isFinite() && it > 0f }?.coerceIn(.42f, .62f) ?: .46f

internal fun themePreviewWidth(availableDp: Float): Float = minOf(availableDp * .57f, 252f)

@Composable
internal fun PhoneThemePreview(
    modifier: Modifier = Modifier,
    elevated: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val configuration = LocalConfiguration.current
    val windowLayout = com.muyao.wanzaihyperos.ui.design.LocalWanzaiWindowLayout.current
    val snapshot = com.muyao.wanzaihyperos.ui.home.HomePreviewSnapshotStore.bitmap.value
    val snapshotAspect = snapshot?.takeIf { it.width > 0 && it.height > 0 }
        ?.let { it.width.toFloat() / it.height }
    val windowAspect = (configuration.screenWidthDp.toFloat() / configuration.screenHeightDp.coerceAtLeast(1))
        .takeIf { it.isFinite() && it > 0f } ?: .46f
    val wideOrFoldable = windowLayout.isDualPane ||
        windowLayout.useNavigationRail ||
        configuration.screenWidthDp >= 560 ||
        (snapshotAspect != null && snapshotAspect > 0.72f)
    val aspect = if (wideOrFoldable) {
        (snapshotAspect ?: windowAspect).coerceIn(.62f, 1.65f)
    } else {
        themePreviewAspect(configuration.screenWidthDp, configuration.screenHeightDp)
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val width = when {
            wideOrFoldable && aspect >= 1f -> minOf(maxWidth.value * .84f, 440f, 290f * aspect).dp
            wideOrFoldable -> minOf(maxWidth.value * .64f, 276f, 360f * aspect).dp
            else -> themePreviewWidth(maxWidth.value).dp
        }
        val outerRadius = if (wideOrFoldable && aspect >= 1f) 24.dp else width * 0.148f
        val innerRadius = (outerRadius - 5.dp).coerceAtLeast(16.dp)
        val shell = RoundedCornerShape(outerRadius)
        Box(modifier.width(width).height(width / aspect)
            .then(if (elevated) Modifier.shadow(22.dp, shell) else Modifier)
            .background(Brush.verticalGradient(listOf(Color(0xFF242428), Color(0xFF141417))), shell)
            .border(1.dp, Color.White.copy(alpha = .12f), shell)
            .padding(5.dp)) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(innerRadius)), content = content)
        }
    }
}

@Composable
internal fun ThemeBackGesture(
    predictive: Boolean,
    completeToTwo: Boolean = true,
    onBack: () -> Unit,
    onEdge: (Int) -> Unit = {},
    onProgress: (Float) -> Unit,
) {
    val latestEdge by rememberUpdatedState(onEdge)
    val latestProgress by rememberUpdatedState(onProgress)
    GlobalPredictiveBack(
        enabled = true,
        predictive = predictive,
        completeToTwo = completeToTwo,
        onProgress = { progress, edge ->
            latestEdge(edge)
            latestProgress(progress)
        },
        onBack = onBack,
    )
}

@Composable
internal fun Modifier.themeSwipeDismiss(enabled: Boolean, onBack: () -> Unit): Modifier =
    themeSwipeDismiss(enabled, completeToTwo = true, onProgress = { _, _ -> }, onBack = onBack)

@Composable
internal fun Modifier.themeSwipeDismiss(
    enabled: Boolean,
    completeToTwo: Boolean = true,
    onProgress: (progress: Float, swipeEdge: Int) -> Unit,
    onBack: () -> Unit,
): Modifier = predictiveBackEdgeGesture(
    enabled = enabled,
    completeToTwo = completeToTwo,
    onProgress = onProgress,
    onBack = onBack,
)
