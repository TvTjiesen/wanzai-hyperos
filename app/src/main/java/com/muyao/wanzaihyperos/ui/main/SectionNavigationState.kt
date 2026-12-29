// SPDX-License-Identifier: Apache-2.0 | Original work by TvTjiesen (https://github.com/TvTjiesen/wanzai-hyperos) — retain attribution on reuse.
package com.muyao.wanzaihyperos.ui.main

/**
 * Origin of a tab navigation event for telemetry, idempotency, and gesture arbitration.
 */
enum class NavigationOrigin {
    BAR,
    RAIL,
    SWIPE,
    CROSS_AXIS,
    BACK,
    EXTERNAL,
    RESTORE,
}

/**
 * Single programmatic tab navigation request. Latest-wins by monotonically increasing [id].
 */
data class TabRequest(
    val id: Long,
    val target: MainSection,
    val origin: NavigationOrigin,
)

/**
 * Navigation phase for the main shell pager.
 */
enum class NavigationPhase {
    IDLE,
    PROGRAMMATIC,
    DRAGGING,
}

/**
 * Single source of truth for main-section selection.
 *
 * - [settled]: Business-committed page (owns PageChrome, title, search, active lifecycle).
 * - [pending]: Active programmatic target if a tap/external request is in flight.
 * - [selected]: Immediate highlight target for bottom bar / navigation rail.
 */
data class SectionNavigationState(
    val settled: MainSection = MainSection.Home,
    val pending: TabRequest? = null,
    val phase: NavigationPhase = NavigationPhase.IDLE,
    val generation: Long = 0L,
) {
    val selected: MainSection
        get() = pending?.target ?: settled

    val settledIndex: Int
        get() = settled.ordinal

    val selectedIndex: Int
        get() = selected.ordinal

    val isTransitioning: Boolean
        get() = phase != NavigationPhase.IDLE || pending != null
}

sealed interface SectionNavigationEvent {
    data class Request(val target: MainSection, val origin: NavigationOrigin) : SectionNavigationEvent
    data class ProgrammaticSettled(val requestId: Long, val landed: MainSection) : SectionNavigationEvent
    data class ProgrammaticCancelled(val requestId: Long) : SectionNavigationEvent
    data object GestureStarted : SectionNavigationEvent
    data class GestureSettled(val landed: MainSection) : SectionNavigationEvent
    data object GeometryChanged : SectionNavigationEvent
    data class Restore(val section: MainSection) : SectionNavigationEvent
}

data class SectionNavigationTransition(
    val state: SectionNavigationState,
    val startProgrammatic: TabRequest? = null,
    val committedChange: MainSection? = null,
)

/**
 * Pure, deterministic state machine reducer for main-section navigation.
 *
 * Guarantees:
 * 1. Tapping the already-settled tab while idle is idempotent (no duplicate animation/commit).
 * 2. Rapid consecutive taps follow latest-wins; stale request completions/cancellations are ignored.
 * 3. User gesture takeover cancels any in-flight programmatic request without committing stale targets.
 * 4. Geometry changes (fold/unfold/rotation) preserve [settled] when idle, keep [pending] when programmatic,
 *    and exit stale drag state back to [settled] without spurious commits.
 */
fun reduceSectionNavigation(
    current: SectionNavigationState,
    event: SectionNavigationEvent,
): SectionNavigationTransition = when (event) {
    is SectionNavigationEvent.Request -> {
        val isRedundantIdle = current.phase == NavigationPhase.IDLE &&
            current.pending == null &&
            current.settled == event.target
        val isRedundantPending = current.pending?.target == event.target &&
            current.phase == NavigationPhase.PROGRAMMATIC
        if (isRedundantIdle || isRedundantPending) {
            SectionNavigationTransition(state = current)
        } else {
            val nextId = current.generation + 1L
            val req = TabRequest(id = nextId, target = event.target, origin = event.origin)
            SectionNavigationTransition(
                state = current.copy(
                    pending = req,
                    phase = NavigationPhase.PROGRAMMATIC,
                    generation = nextId,
                ),
                startProgrammatic = req,
            )
        }
    }

    is SectionNavigationEvent.ProgrammaticSettled -> {
        val activeReq = current.pending
        if (activeReq == null || activeReq.id != event.requestId) {
            SectionNavigationTransition(state = current)
        } else {
            val changed = if (event.landed != current.settled) event.landed else null
            SectionNavigationTransition(
                state = current.copy(
                    settled = event.landed,
                    pending = null,
                    phase = NavigationPhase.IDLE,
                ),
                committedChange = changed,
            )
        }
    }

    is SectionNavigationEvent.ProgrammaticCancelled -> {
        val activeReq = current.pending
        if (activeReq == null || activeReq.id != event.requestId) {
            SectionNavigationTransition(state = current)
        } else {
            SectionNavigationTransition(
                state = current.copy(
                    pending = null,
                    phase = if (current.phase == NavigationPhase.DRAGGING) {
                        NavigationPhase.DRAGGING
                    } else {
                        NavigationPhase.IDLE
                    },
                ),
            )
        }
    }

    SectionNavigationEvent.GestureStarted -> {
        SectionNavigationTransition(
            state = current.copy(
                pending = null,
                phase = NavigationPhase.DRAGGING,
            ),
        )
    }

    is SectionNavigationEvent.GestureSettled -> {
        if (current.phase != NavigationPhase.DRAGGING) {
            SectionNavigationTransition(state = current)
        } else {
            val changed = if (event.landed != current.settled) event.landed else null
            SectionNavigationTransition(
                state = current.copy(
                    settled = event.landed,
                    pending = null,
                    phase = NavigationPhase.IDLE,
                ),
                committedChange = changed,
            )
        }
    }

    SectionNavigationEvent.GeometryChanged -> {
        when (current.phase) {
            NavigationPhase.IDLE -> SectionNavigationTransition(state = current)
            NavigationPhase.PROGRAMMATIC -> SectionNavigationTransition(
                state = current,
                startProgrammatic = current.pending,
            )
            NavigationPhase.DRAGGING -> SectionNavigationTransition(
                state = current.copy(
                    pending = null,
                    phase = NavigationPhase.IDLE,
                ),
            )
        }
    }

    is SectionNavigationEvent.Restore -> {
        SectionNavigationTransition(
            state = SectionNavigationState(
                settled = event.section,
                pending = null,
                phase = NavigationPhase.IDLE,
                generation = current.generation,
            ),
        )
    }
}
