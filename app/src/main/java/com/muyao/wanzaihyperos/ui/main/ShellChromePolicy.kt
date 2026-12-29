// SPDX-License-Identifier: Apache-2.0 | Original work by TvTjiesen (https://github.com/TvTjiesen/wanzai-hyperos) — retain attribution on reuse.
package com.muyao.wanzaihyperos.ui.main

/**
 * Unified presentation ownership for each page inside [WanzaiMainShell].
 * Only the settled page owns chrome (title, top veil, search, active lifecycle).
 */
data class PagePresentation(
    val section: MainSection,
    val active: Boolean,
    val visible: Boolean,
    val ownsChrome: Boolean,
    val isTransitioning: Boolean,
)

/**
 * Pure policy functions for shell backdrop recording, chrome ownership, and page activity.
 */
object ShellChromePolicy {

    /**
     * Computes whether the single full-bleed shell backdrop recorder should record frames.
     */
    fun shouldRecordShellBackdrop(
        usesBackdrop: Boolean,
        recorderOff: Boolean,
    ): Boolean = usesBackdrop && !recorderOff

    /**
     * Computes whether a specific section page is business-active and owns chrome.
     */
    fun pagePresentation(
        section: MainSection,
        navigation: SectionNavigationState,
        isPagerScrolling: Boolean,
        overlaysVisible: Boolean,
        returnFrameReady: Boolean,
        currentPagerPage: Int,
        pagerOffsetFraction: Float,
    ): PagePresentation {
        val isSettled = section == navigation.settled
        val isIdle = navigation.pending == null && !isPagerScrolling
        val ownsChrome = isSettled
        val active = isSettled && isIdle && (!overlaysVisible || returnFrameReady)
        val distance = kotlin.math.abs(section.ordinal - (currentPagerPage + pagerOffsetFraction))
        val visible = isSettled || distance < 1.05f
        return PagePresentation(
            section = section,
            active = active,
            visible = visible,
            ownsChrome = ownsChrome,
            isTransitioning = !isIdle,
        )
    }

    /**
     * Only truly blocking overlays freeze the main shell; an embedded Settings detail pane
     * in dual-pane mode must NOT freeze the left settings list or main shell.
     */
    fun hasBlockingOverlay(
        secondaryStackNotEmpty: Boolean,
        embedSecondaryInDetailPane: Boolean,
        navDepth: Int,
        navTransitionRunning: Boolean,
    ): Boolean {
        val blockingSecondary = secondaryStackNotEmpty && !embedSecondaryInDetailPane
        return blockingSecondary || navDepth > 1 || navTransitionRunning
    }
}
