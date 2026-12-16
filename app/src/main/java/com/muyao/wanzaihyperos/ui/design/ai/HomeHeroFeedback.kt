package com.muyao.wanzaihyperos.ui.design.ai

import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.metaOrNull
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/** Page-local event cursor. Mount/re-entry consumes existing revisions without replaying them. */
internal data class HomeFeedbackState(
    val initialized: Boolean = false,
    val wasActive: Boolean = false,
    val observedReading: Boolean = false,
    val resultRevision: Long = 0L,
    val errorRevision: Long = 0L,
    val successRevision: Long? = null,
    val response: AiBallResponse = AiBallResponse.None,
    val ticket: Long = 0L,
) {
    fun observe(next: HomeBallObservation, result: Long, error: Long, active: Boolean): HomeFeedbackState {
        val continuing = initialized && wasActive && active
        val success = continuing && observedReading && !next.reading &&
            next.phase == AiBallWorkPhase.Ready && result > resultRevision
        val failure = continuing && !next.reading && !next.waiting && next.failed && error > errorRevision
        val response = when {
            success -> AiBallResponse.Success
            failure -> AiBallResponse.Error
            !continuing || next.reading || next.waiting -> AiBallResponse.None
            else -> this.response
        }
        return copy(
            initialized = true, wasActive = active, observedReading = active && next.reading,
            resultRevision = result, errorRevision = error,
            successRevision = when {
                !continuing || next.phase != AiBallWorkPhase.Ready -> null
                success -> result
                else -> successRevision
            },
            response = response,
            ticket = ticket + if (success || failure) 1L else 0L,
        )
    }

    fun expire(revision: Long): HomeFeedbackState =
        if (successRevision == revision) copy(successRevision = null) else this
}

/** A source may report an error without claiming there is cached content to display. */
internal data class HomeFeedbackSource(
    val label: String,
    val reading: Boolean = false,
    val errorText: String? = null,
) {
    val failureDetail: String? get() = errorText?.let { "$label：$it" }

    fun detailUnlessReported(existing: String): String? = failureDetail?.takeUnless {
        existing.contains(label) && existing.contains(errorText.orEmpty())
    }

    companion object {
        fun of(label: String, state: ListState<*>, crawling: Boolean = false): HomeFeedbackSource {
            val meta = state.metaOrNull
            val error = when (state) {
                is ListState.Failed -> state.error.userText
                ListState.SessionExpired -> AppI18n.s(R.string.i18n_design_0065)
                else -> meta?.lastRefreshError?.userText
            }
            return HomeFeedbackSource(label, crawling || meta?.refreshing == true || meta?.loadingMore == true, error)
        }

        fun readingTitle(sources: List<HomeFeedbackSource>): String {
            val labels = sources.filter { it.reading }.map { it.label }.distinct()
            return if (labels.isEmpty()) AppI18n.s(R.string.i18n_design_0066) else AppI18n.f(R.string.i18n_design_0067, labels.joinToString("、"))
        }
    }
}

/** All translations are pixels. Density is applied once, only to the dp limits/lift. */
internal data class HomeHeroMotion private constructor(
    val xPx: Float = 0f,
    val yPx: Float = 0f,
    val contact: Float = 0f,
    private val density: Float = 1f,
) {
    val liftPx: Float get() = -1.5f * density * contact
    val cardXPx: Float get() = (xPx * .08f).coerceIn(-density, density)
    val cardYPx: Float get() = (-yPx * .04f + liftPx * .2f).coerceIn(-density, density)
    val dateXPx: Float get() = (-xPx * .08f).coerceIn(-density, density)
    val dateYPx: Float get() = (yPx * .03f + liftPx * .1f).coerceIn(-density, density)

    companion object {
        val Zero = HomeHeroMotion()

        fun fromPx(x: Float, y: Float, contact: Float, density: Float, enabled: Boolean, canMove: Boolean): HomeHeroMotion {
            if (!enabled || !canMove || !density.isFinite() || density <= 0f || !(12f * density).isFinite()) return Zero
            val (boundedX, boundedY) = AiBallDrag.limit(x, y, 12f * density)
            return HomeHeroMotion(boundedX, boundedY, contact.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f, density)
        }
    }
}
