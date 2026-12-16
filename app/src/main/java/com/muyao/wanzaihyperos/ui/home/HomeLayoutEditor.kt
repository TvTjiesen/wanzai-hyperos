package com.muyao.wanzaihyperos.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.muyao.wanzaihyperos.data.AppearanceSettings
import com.muyao.wanzaihyperos.data.HomeLayoutOrder
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.GlassColors
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.icons.SfIcon
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

private val GlassColors.secondaryGroupedBackground: androidx.compose.ui.graphics.Color
    get() = groupedBackground

/** Static snapshot cache per HomeLayout section so drag-reordering & scrolling move
 *  lightweight bitmaps instead of live sky/glass/AiBall subtrees. */
private object HomeLayoutBlockSnapshotCache {
    private val map = LinkedHashMap<String, Pair<String, ImageBitmap>>()

    fun get(id: String, key: String): ImageBitmap? =
        map[id]?.takeIf { it.first == key }?.second

    fun put(id: String, key: String, bitmap: ImageBitmap) {
        map[id] = key to bitmap
    }
}

private fun homeLayoutBlockSnapshotKey(id: String, s: AppearanceSettings): String =
    "$id:${s.density}:${s.theme}:${s.background}:${s.container}:${s.sky}:${s.dim}:${s.soft}:" +
        "${s.customization.cardOpacity}:${s.customization.homeTitle}:${s.customization.homeQuickActions}:" +
        "${s.customization.accentHex}:${s.customization.displayScale}:${s.customization.textScale}:${s.modules.sorted()}"

class HomeLayoutEditing internal constructor(
    val settings: AppearanceSettings,
    val onMove: (String, String) -> Unit,
    val onToggle: (String) -> Unit,
    internal val listState: LazyListState,
    internal val dragState: HomeLayoutDragState,
    internal val onDragStart: () -> Unit,
    internal val onDragEnd: (cancelled: Boolean) -> Unit,
    val topInset: Dp = 8.dp,
    val bottomInset: Dp = 24.dp,
) {
    fun visible(id: String): Boolean = id !in settings.hiddenHomeSections && when (id) {
        "todos", "rollcall", "szty" -> id in settings.modules
        "timeline" -> "courses" in settings.modules
        else -> true
    }
}

internal fun homeSectionLabel(id: String): String = when (id) {
    "hero" -> AppI18n.s(R.string.i18n_home_0001)
    "quick-actions" -> AppI18n.s(R.string.i18n_home_0002)
    "todos" -> AppI18n.s(R.string.i18n_data_0060)
    "rollcall" -> AppI18n.s(R.string.i18n_data_0059)
    "szty" -> AppI18n.s(R.string.i18n_data_0061)
    "timeline" -> AppI18n.s(R.string.i18n_home_0003)
    else -> id
}

/** The list owns both hit testing and the gesture across lazy-item moves/disposal. */
@Composable
internal fun homeLayoutEditorGestures(editing: HomeLayoutEditing?): Modifier {
    if (editing == null) return Modifier
    val latest by rememberUpdatedState(editing)
    val list = editing.listState
    val dragState = editing.dragState
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density

    LaunchedEffect(dragState.id, list, density) {
        val id = dragState.id ?: return@LaunchedEffect
        var previousFrame = withFrameNanos { it }
        while (dragState.id == id) {
            val frame = withFrameNanos { it }
            val elapsed = ((frame - previousFrame) / 1_000_000_000f).coerceIn(0f, .05f)
            previousFrame = frame
            val info = list.layoutInfo
            val velocity = homeLayoutEdgeVelocity(dragState.pointerY, info.viewportStartOffset, info.viewportEndOffset, density)
            if (velocity != 0f) dragState.scrolling(list.scrollBy(velocity * elapsed))
            val items = list.layoutInfo.visibleItemsInfo.filter { it.key in HomeLayoutOrder.defaults }
                .map { HomeLayoutDragItem(it.key as String, it.offset, it.size) }
            val target = homeLayoutDragTarget(
                HomeLayoutOrder.normalize(latest.settings.homeOrder), id,
                dragState.pointerY, dragState.direction, items,
            )
            if (target != null) {
                HomeLayoutDragTelemetry.emit(
                    "target", id, dragState.pointerY, dragState.direction, target,
                    latest.settings.homeOrder,
                )
                // Preserve viewport indices instead of following the dragged key after reordering.
                list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
                latest.onMove(id, target)
            }
        }
    }
    return Modifier.pointerInput(list, dragState) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (dragState.id != null) return@awaitEachGesture
            val info = list.layoutInfo
            val downY = homeLayoutPointerY(down.position.y, info.beforeContentPadding)
            val item = info.visibleItemsInfo.firstOrNull {
                it.key in HomeLayoutOrder.defaults && downY >= it.offset && downY < it.offset + it.size
            } ?: return@awaitEachGesture
            val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
            val current = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == item.key } ?: return@awaitEachGesture
            longPress.consume()
            latest.onDragStart()
            dragState.start(
                item.key as String,
                homeLayoutPointerY(longPress.position.y, list.layoutInfo.beforeContentPadding),
                current.offset.toFloat(),
            )
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            var completed = false
            try {
                // Consume the active pointer in Initial pass. The child LazyColumn's scroll
                // detector otherwise sees a fast first MOVE first and cancels Main-pass drag().
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == longPress.id } ?: break
                    if (change.isConsumed) break
                    if (change.changedToUpIgnoreConsumed()) {
                        change.consume()
                        completed = true
                        break
                    }
                    if (!change.pressed) break
                    dragState.moveTo(homeLayoutPointerY(change.position.y, list.layoutInfo.beforeContentPadding))
                    change.consume()
                }
            } finally {
                dragState.clear()
                latest.onDragEnd(!completed)
            }
        }
    }
}

/** Real homepage content with one compact editing toolbar; hidden blocks retain their slots. */
@Composable
internal fun HomeLayoutEditableBlock(
    id: String,
    editing: HomeLayoutEditing?,
    list: LazyListState,
    content: @Composable () -> Unit,
) {
    if (editing == null) { content(); return }
    val order = HomeLayoutOrder.normalize(editing.settings.homeOrder)
    val position = order.indexOf(id)
    val visible = editing.visible(id)
    val dragging = editing.dragState.id == id
    val idle = editing.dragState.id == null
    val pinnable = LocalPinnableContainer.current
    DisposableEffect(dragging, pinnable) {
        val handle = if (dragging) pinnable?.pin() else null
        onDispose { handle?.release() }
    }
    val colors = GlasmioTheme.colors
    val status = when {
        id in editing.settings.hiddenHomeSections -> AppI18n.f(R.string.i18n_home_0004, position + 1)
        id in setOf("todos", "rollcall", "szty") && id !in editing.settings.modules -> AppI18n.s(R.string.i18n_home_0005)
        id == "timeline" && "courses" !in editing.settings.modules -> AppI18n.s(R.string.i18n_home_0006)
        id == "timeline" -> AppI18n.s(R.string.i18n_home_0007)
        else -> null
    }
    fun moveBy(delta: Int): Boolean {
        if (!idle) return false
        val target = order.getOrNull(position + delta) ?: return false
        editing.onMove(id, target)
        return true
    }
    val visibilityAction = if (visible) AppI18n.s(R.string.i18n_home_0008) else AppI18n.s(R.string.i18n_home_0009)
    val scale by animateFloatAsState(
        targetValue = if (dragging) 1.02f else 1f,
        label = "home-layout-drag-scale",
    )
    Column(
        Modifier.fillMaxWidth()
            .onGloballyPositioned { coordinates ->
                if (HomeLayoutDragTelemetry.listener != null) {
                    HomeLayoutDragTelemetry.emit(
                        "layout", id, order = order,
                        boundsTop = coordinates.positionInWindow().y,
                    )
                }
            }
            .graphicsLayer {
                val state = editing.dragState
                val itemOffset = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }?.offset?.toFloat()
                    ?: state.initialItemOffset
                translationY = if (state.id == id) state.pointerY - itemOffset - state.grabOffset else 0f
                scaleX = scale
                scaleY = scale
                shadowElevation = if (dragging) 14.dp.toPx() else 0f
                shape = RoundedCornerShape(24.dp)
            }
            .zIndex(if (dragging) 1f else 0f)
            .then(if (dragging) Modifier.border(1.5.dp, GlasmioTheme.colors.accent, RoundedCornerShape(24.dp)) else Modifier)
            .semantics {
                stateDescription = AppI18n.f(R.string.i18n_home_0010, position + 1, order.size) + (status?.let { "，$it" } ?: "")
                customActions = buildList {
                    if (position > 0) add(CustomAccessibilityAction(AppI18n.s(R.string.i18n_home_0011)) { moveBy(-1) })
                    if (position < order.lastIndex) add(CustomAccessibilityAction(AppI18n.s(R.string.i18n_home_0012)) { moveBy(1) })
                    add(CustomAccessibilityAction(visibilityAction) { if (idle) { editing.onToggle(id); true } else false })
                }
            },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (visible) {
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.elevatedBackground.copy(alpha = 0.90f))
                    .border(1.dp, colors.separator.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(start = 2.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics { contentDescription = AppI18n.f(R.string.i18n_home_0013, homeSectionLabel(id)) },
                    contentAlignment = Alignment.Center,
                ) {
                    SfIcon("line.3.horizontal", null, size = 14.dp, tint = colors.accent)
                }
                Text(
                    text = "0${position + 1}",
                    style = IosTypography.caption2,
                    color = colors.accent,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(colors.accent.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
                Column(
                    Modifier.weight(1f).padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = homeSectionLabel(id),
                        style = IosTypography.subheadline,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.content,
                        maxLines = 1,
                    )
                    Text(status ?: AppI18n.s(R.string.i18n_home_0014), style = IosTypography.caption2, color = colors.secondaryContent, maxLines = 1)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CompactAction("$visibilityAction${homeSectionLabel(id)}", idle, { editing.onToggle(id) }, horizontal = 8.dp) {
                        Text(
                            visibilityAction,
                            style = IosTypography.caption1,
                            color = if (idle) colors.accent else colors.tertiaryContent,
                            maxLines = 1,
                        )
                    }
                }
            }
            val snapKey = remember(id, editing.settings) { homeLayoutBlockSnapshotKey(id, editing.settings) }
            var cachedBitmap by remember(id) { mutableStateOf(HomeLayoutBlockSnapshotCache.get(id, snapKey)) }
            var cachedKey by remember(id) { mutableStateOf(if (cachedBitmap != null) snapKey else null) }
            val needsCapture = idle && (cachedBitmap == null || cachedKey != snapKey)
            val captureLayer = rememberGraphicsLayer()
            LaunchedEffect(needsCapture, snapKey) {
                if (!needsCapture) return@LaunchedEffect
                withFrameNanos { }
                withFrameNanos { }
                val bmp = runCatching { captureLayer.toImageBitmap() }.getOrNull()
                if (bmp != null && bmp.width > 0 && bmp.height > 0) {
                    HomeLayoutBlockSnapshotCache.put(id, snapKey, bmp)
                    cachedBitmap = bmp
                    cachedKey = snapKey
                }
            }
            Box(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().clearAndSetSemantics { }) {
                    if (needsCapture) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .drawWithContent {
                                    captureLayer.record { this@drawWithContent.drawContent() }
                                    if (cachedBitmap == null) drawLayer(captureLayer)
                                },
                        ) { content() }
                    }
                    val staticBmp = cachedBitmap
                    if (staticBmp != null) {
                        Image(
                            bitmap = staticBmp,
                            contentDescription = null,
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                // A non-consuming sibling blocks card actions while allowing the list's long press.
                Box(Modifier.matchParentSize().pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent() }
                })
            }
        } else {
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.secondaryGroupedBackground.copy(alpha = 0.78f))
                    .border(1.dp, colors.separator.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(start = 2.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics { contentDescription = AppI18n.f(R.string.i18n_home_0013, homeSectionLabel(id)) },
                    contentAlignment = Alignment.Center,
                ) {
                    SfIcon("line.3.horizontal", null, size = 13.dp, tint = colors.tertiaryContent)
                }
                Text(
                    text = "0${position + 1}",
                    style = IosTypography.caption2,
                    color = colors.tertiaryContent,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(colors.secondaryGroupedBackground)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
                Column(
                    Modifier.weight(1f).padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(homeSectionLabel(id), style = IosTypography.subheadline, fontWeight = FontWeight.Medium, color = colors.secondaryContent, maxLines = 1)
                    Text(status.orEmpty(), style = IosTypography.caption2, color = colors.tertiaryContent, maxLines = 1)
                }
                Box(
                    Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.accent.copy(alpha = 0.14f))
                        .clickable(enabled = idle, role = Role.Button, onClickLabel = AppI18n.f(R.string.i18n_home_0015, homeSectionLabel(id))) { editing.onToggle(id) }
                        .semantics { contentDescription = AppI18n.f(R.string.i18n_home_0015, homeSectionLabel(id)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(AppI18n.s(R.string.i18n_home_0009), style = IosTypography.caption1, fontWeight = FontWeight.SemiBold, color = colors.accent)
                }
            }
        }
    }
}

/**
 * 卡片行内的紧凑操作位。
 *
 * 排版上收得很紧（视觉高度约 36dp），但**触摸目标仍是 48dp**：
 * 外框用 sizeIn 撑到 48dp 下限（等同 minimumInteractiveComponentSize 的效果），内容居中，
 * 隐藏/显示操作与排序手柄共用最小触区，读屏调序由卡片的 customActions 提供。
 */
@Composable
private fun CompactAction(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    horizontal: Dp = 6.dp,
    content: @Composable () -> Unit,
) = key(label) {
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.padding(horizontal = horizontal), contentAlignment = Alignment.Center) { content() }
    }
}
