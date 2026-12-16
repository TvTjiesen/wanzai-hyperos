package com.muyao.wanzaihyperos.ui.home

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs

internal data class HomeLayoutDragTelemetryEvent(
    val phase: String,
    val id: String?,
    val pointerY: Float,
    val direction: Float,
    val target: String?,
    val order: List<String>,
    val boundsTop: Float? = null,
)

internal object HomeLayoutDragTelemetry {
    @Volatile var listener: ((HomeLayoutDragTelemetryEvent) -> Unit)? = null

    fun emit(
        phase: String,
        id: String?,
        pointerY: Float = 0f,
        direction: Float = 0f,
        target: String? = null,
        order: List<String> = emptyList(),
        boundsTop: Float? = null,
    ) {
        listener?.invoke(HomeLayoutDragTelemetryEvent(phase, id, pointerY, direction, target, order, boundsTop))
    }
}

/** One gesture lives on the list, so moving a lazy item cannot cancel it. */
@Stable
internal class HomeLayoutDragState {
    var id by mutableStateOf<String?>(null)
        private set
    var pointerY by mutableFloatStateOf(0f)
        private set
    var grabOffset by mutableFloatStateOf(0f)
        private set
    var initialItemOffset by mutableFloatStateOf(0f)
        private set
    var direction by mutableFloatStateOf(0f)
        private set

    fun start(id: String, pointerY: Float, itemOffset: Float) {
        this.id = id
        this.pointerY = pointerY
        this.grabOffset = pointerY - itemOffset
        this.initialItemOffset = itemOffset
        this.direction = 0f
        HomeLayoutDragTelemetry.emit("start", id, pointerY, direction)
    }

    fun moveTo(y: Float) {
        val delta = y - pointerY
        if (abs(delta) >= 1f) direction = delta
        pointerY = y
    }

    fun scrolling(delta: Float) {
        if (delta != 0f) direction = delta
    }

    fun clear() {
        HomeLayoutDragTelemetry.emit("clear", id, pointerY, direction)
        id = null
        direction = 0f
    }
}

internal data class HomeLayoutDragItem(val id: String, val offset: Int, val size: Int)

internal fun homeLayoutPointerY(localY: Float, beforeContentPadding: Int): Float =
    localY - beforeContentPadding

/** Require crossing the target centre in the direction of travel, preventing swap-back jitter. */
internal fun homeLayoutDragTarget(
    order: List<String>,
    draggedId: String,
    pointerY: Float,
    direction: Float,
    items: List<HomeLayoutDragItem>,
): String? {
    val from = order.indexOf(draggedId)
    if (from < 0 || direction == 0f) return null
    return items.filter { item ->
        val target = order.indexOf(item.id)
        val middle = item.offset + item.size / 2f
        if (direction > 0f) target > from && pointerY >= middle
        else target in 0 until from && pointerY <= middle
    }.let { candidates ->
        if (direction > 0f) candidates.maxByOrNull { order.indexOf(it.id) }
        else candidates.minByOrNull { order.indexOf(it.id) }
    }?.id
}

/** Pixels per second; the frame loop supplies elapsed time so 60/120 Hz behave alike. */
internal fun homeLayoutEdgeVelocity(
    pointerY: Float,
    viewportStart: Int,
    viewportEnd: Int,
    density: Float,
): Float {
    val edge = minOf(64f * density, (viewportEnd - viewportStart) / 2f)
    if (edge <= 0f || density <= 0f) return 0f
    return when {
        pointerY < viewportStart + edge ->
            -((viewportStart + edge - pointerY) / edge).coerceIn(0f, 1f) * 720f * density
        pointerY > viewportEnd - edge ->
            ((pointerY - (viewportEnd - edge)) / edge).coerceIn(0f, 1f) * 720f * density
        else -> 0f
    }
}
