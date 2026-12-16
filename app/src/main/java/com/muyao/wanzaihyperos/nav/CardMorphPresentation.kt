package com.muyao.wanzaihyperos.nav

import androidx.compose.ui.geometry.Rect

internal data class CardMorphFrame(val boundsInWindow: Rect, val radius: Float, val alpha: Float = 1f)

/** Retains the visible frame when the source disappears. Only navigation progress advances it. */
internal class CardMorphPresentation {
    private var last: CardMorphFrame? = null
    private var detached: CardMorphFrame? = null
    private var detachedAt = 0f

    fun frame(source: Rect, destination: Rect, radius: Float, progress: Float, valid: Boolean): CardMorphFrame {
        val p = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 1f
        if (!valid && detached == null) {
            detached = last ?: CardMorphFrame(destination, 0f)
            detachedAt = if (last == null) 1f else p
        }
        val anchor = detached
        val result = if (anchor == null) {
            CardMorphFrame(checkNotNull(interpolateHomeMorphBounds(source, destination, p)), radius * (1f - p))
        } else if (p <= detachedAt) {
            // Never travel toward a source that no longer exists; fade the retained frame in place.
            anchor.copy(alpha = if (detachedAt > 0f) p / detachedAt else 0f)
        } else {
            val phase = ((p - detachedAt) / (1f - detachedAt)).coerceIn(0f, 1f)
            CardMorphFrame(checkNotNull(interpolateHomeMorphBounds(anchor.boundsInWindow, destination, phase)),
                anchor.radius * (1f - phase), anchor.alpha)
        }
        last = result
        return result
    }
}
