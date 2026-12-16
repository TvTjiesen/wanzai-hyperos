package com.muyao.wanzaihyperos.ui.search

import androidx.compose.animation.core.FloatSpringSpec
import androidx.compose.ui.geometry.Rect
import com.muyao.wanzaihyperos.ui.SourceScan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchMotionTest {
    private val source = Rect(300f, 24f, 348f, 72f)
    private val page = Rect(0f, 0f, 360f, 800f)
    private fun code(name: String) = SourceScan.sources().first { it.first == name }.second

    @Test fun expansionAndReturnHaveExactSourceAndDestinationBounds() {
        assertEquals(source, searchMotionBounds(source, page, 0f))
        assertEquals(page, searchMotionBounds(source, page, 1f))
        assertEquals(Rect(150f, 12f, 354f, 436f), searchMotionBounds(source, page, .5f))
        assertEquals(source, searchMotionBounds(source, page, -1f))
        assertEquals(page, searchMotionBounds(source, page, 2f))
    }

    @Test fun reversedGeometryUsesSameContinuousPath() {
        for (step in 0..10) {
            val p = step / 10f
            val forward = searchMotionBounds(source, page, p)
            val reverse = searchMotionBounds(page, source, 1f - p)
            assertEquals(forward.left, reverse.left, .001f)
            assertEquals(forward.top, reverse.top, .001f)
            assertEquals(forward.right, reverse.right, .001f)
            assertEquals(forward.bottom, reverse.bottom, .001f)
        }
    }

    @Test fun noOriginAndDuplicateFinishAreSafe() {
        val state = SearchMotionState()
        assertFalse(state.openCaptured())
        state.close()
        state.finish()
        state.finish()
        assertFalse(state.expanded)
        assertEquals(null, state.origin)
        assertEquals(null, state.pendingFocus)
    }

    private val backdrop = object : io.github.neoruaa.glasmio.glass.render.Backdrop {
        override val isCoordinatesDependent = false
        override fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBackdrop(
            density: androidx.compose.ui.unit.Density,
            coordinates: androidx.compose.ui.layout.LayoutCoordinates?,
            layerBlock: (androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit)?,
        ) = Unit
    }

    @Test fun staleFinishCannotDismissReopenedSearchAndFocusRestoresOnce() {
        var restores = 0
        val state = SearchMotionState()
        fun open(): SearchOrigin {
            state.capture(SearchOrigin(source, backdrop, restoreFocus = { restores++ }))
            assertTrue(state.openCaptured())
            return state.origin!!
        }
        val old = open()
        state.close()
        val fresh = open()
        state.finish(expectedOrigin = old)
        assertTrue(state.origin === fresh)
        assertTrue(state.expanded)
        state.close()
        state.finish(expectedOrigin = fresh)
        state.finish()
        assertTrue(state.pendingFocus === fresh)
        state.restorePendingFocus()
        state.restorePendingFocus()
        assertEquals(1, restores)
    }

    @Test fun detachedSourceDoesNotReceiveFocusAfterClose() {
        var valid = true
        var restores = 0
        val state = SearchMotionState()
        state.capture(SearchOrigin(source, backdrop, isValid = { valid }, restoreFocus = { restores++ }))
        assertTrue(state.openCaptured())
        state.close()
        state.finish()
        valid = false
        state.restorePendingFocus()
        assertEquals(0, restores)
    }

    @Test fun originLeaseInvalidatesMovedDetachedOrOffscreenSources() {
        val lease = SearchSourceLease()
        lease.bounds = source
        lease.window = page
        assertFalse(lease.matches(source, page))
        lease.attached = true
        assertTrue(lease.matches(source, page))
        lease.bounds = Rect(299f, 24f, 347f, 72f)
        assertFalse(lease.matches(source, page))
        lease.bounds = Rect(-10f, 24f, 38f, 72f)
        assertFalse(lease.matches(lease.bounds, page))
    }

    @Test fun openAndCloseStateCanBeRetargetedWithoutReplacingOrigin() {
        val host = code("main/ui/search/SearchMotion.kt")
        assertTrue(host.contains("val target = if (open) 1f else 0f"))
        assertTrue(host.contains("progress.animateTo(target"))
        assertTrue(host.contains("expectedOrigin = source"))
        assertTrue(host.contains("owner.interrupt(progress.velocity)"))
        assertTrue(host.contains("owner.takeVelocity(progress.velocity)"))
        assertTrue(host.contains("presentation.frame(source.bounds, target"))
        assertTrue(host.contains("source.takeIf { restoreFocus && it.canReturn() && action == null }"))
        assertTrue(host.contains("searchPredictiveProgress"))
    }

    @Test fun keyboardHeightDoesNotInvalidateOriginButMovingWindowDoes() {
        assertFalse(searchWindowChanged(Rect.Zero, page))
        assertFalse(searchWindowChanged(page, Rect(0f, 0f, 360f, 480f)))
        assertTrue(searchWindowChanged(page, Rect(0f, 24f, 360f, 480f)))
        assertTrue(searchWindowChanged(page, Rect(0f, 0f, 800f, 360f)))
    }

    @Test fun closeInFlightConsumesBackBeforeClaimingAnimationOwner() {
        val handler = code("main/ui/search/SearchMotion.kt").substringAfter("PredictiveBackHandler(enabled")
        assertTrue(handler.indexOf("if (!state.expanded || !currentSession())") < handler.indexOf("val token = owner.claim()"))
        assertTrue(handler.substringBefore("val token = owner.claim()").contains("return@PredictiveBackHandler"))
    }

    @Test fun oldAnimationCannotOwnNewGestureOrDisposedHost() {
        val owner = SearchAnimationOwner()
        val old = owner.claim()
        assertTrue(owner.owns(old))
        val next = owner.claim()
        assertFalse(owner.owns(old))
        assertTrue(owner.owns(next))
        owner.alive = false
        assertFalse(owner.owns(next))
    }

    @Test fun predictiveMappingRejectsNonFiniteInputs() {
        assertEquals(.6f, searchPredictiveProgress(.6f, Float.NaN), .001f)
        assertEquals(.75f, searchPredictiveProgress(Float.NaN, .25f), .001f)
        assertEquals(0f, searchPredictiveProgress(-1f, .25f), .001f)
    }

    @Test fun predictiveProgressRetargetsFromCurrentPresentationAndCanResetOnCancel() {
        assertEquals(.45f, searchPredictiveProgress(.6f, .25f), .001f)
        assertEquals(.6f, searchPredictiveProgress(.6f, 0f), .001f)
        assertEquals(0f, searchPredictiveProgress(.6f, 1f), .001f)
    }

    @Test fun firstPredictiveEventIsContinuousEvenWhenItsProgressIsNonZero() {
        val presented = .37f
        val firstEvent = .42f
        assertEquals(presented, searchPredictiveProgress(presented, firstEvent, firstEvent), .001f)
        assertEquals(presented, searchPredictiveProgress(presented, .42f, .42f), .001f)
        assertEquals(0f, searchPredictiveProgress(presented, 1f, firstEvent), .001f)
    }

    @Test fun invalidSourceClosingKeepsLastWindowSpaceFrame() {
        val presentation = SearchPresentation()
        val shown = presentation.frame(source, page, .43f, valid = true, open = true)
        val movedWindow = Rect(20f, 30f, 380f, 830f)
        assertEquals(shown, presentation.frame(source, movedWindow, .43f, valid = false, open = false))
        assertEquals(shown, presentation.frame(source, movedWindow, 0f, valid = false, open = false))
        assertTrue(presentation.sourceLost)
    }

    @Test fun invalidSourceOpeningContinuesThenEarlyCloseFreezesCurrentFrame() {
        val presentation = SearchPresentation()
        val shown = presentation.frame(source, page, .4f, valid = true, open = true)
        assertEquals(shown, presentation.frame(source, page, .4f, valid = false, open = true))
        val halfway = presentation.frame(source, page, .7f, valid = false, open = true)
        assertEquals(searchMotionBounds(shown.boundsInWindow, page, .5f).left, halfway.boundsInWindow.left, .001f)
        assertEquals(halfway, presentation.frame(source, page, .7f, valid = false, open = false))
        assertEquals(halfway, presentation.frame(source, page, 0f, valid = false, open = false))
    }

    @Test fun invalidSourceOpeningReachesToolbarWithoutCornerJump() {
        val presentation = SearchPresentation()
        val bar = Rect(16f, source.top, source.right, source.bottom)
        val shown = presentation.frame(source, bar, .4f, valid = true, open = true)
        assertEquals(shown, presentation.frame(source, bar, .4f, valid = false, open = true))
        assertEquals(SearchFrame(bar, 24f), presentation.frame(source, bar, 1f, valid = false, open = true))
    }

    @Test fun toolbarGrowsLeftAtFixedHeightAndReversesBeforeResultsDisappear() {
        val bar = Rect(16f, source.top, source.right, source.bottom)
        val presentation = SearchPresentation()
        for (p in listOf(0f, .33f, .62f, 1f, .62f, .33f, 0f)) {
            val frame = presentation.frame(source, bar, p, valid = true, open = true)
            assertEquals(source.right, frame.boundsInWindow.right, .001f)
            assertEquals(48f, frame.boundsInWindow.height, .001f)
            assertEquals(24f, frame.radius, .001f)
            assertEquals(300f - 284f * p, frame.boundsInWindow.left, .001f)
        }
        assertEquals(0f, searchResultsReveal(.27f), .001f)
        assertEquals(0f, searchResultsReveal(.28f), .001f)
        assertEquals(.5f, searchResultsReveal(.45f), .001f)
        assertEquals(1f, searchResultsReveal(.62f), .001f)
        assertEquals(1f, searchResultsReveal(1f), .001f)
        assertEquals(0f, searchMaterialProgress(0f), .001f)
        assertEquals(1f, searchMaterialProgress(1f), .001f)
        assertTrue(searchMaterialProgress(.5f) in .7f.. .8f)
        for (p in listOf(0f, .25f, .5f, .75f, 1f)) {
            val material = searchMaterialProgress(p)
            val trackAlpha = 1f - material
            val glassAlpha = material
            assertEquals(1f, trackAlpha + glassAlpha, .001f)
        }
    }

    @Test fun reopenPreservesOriginCancelsNavigationAndNextSelectionRunsOnce() {
        val state = SearchMotionState()
        var actions = 0
        state.capture(SearchOrigin(source, backdrop, restoreFocus = { error("selection stole focus") }))
        assertTrue(state.openCaptured())
        val origin = state.origin
        state.close { actions++ }
        state.reopen()
        assertTrue(state.origin === origin && state.expanded)
        state.finish(expectedOrigin = origin)
        assertTrue(state.origin === origin && state.expanded)
        assertEquals(null, state.pendingAction)
        state.close { actions += 2 }
        state.close { actions++ }
        assertEquals(0, actions)
        state.finish()
        state.finish()
        assertEquals(2, actions)
        assertEquals(null, state.pendingFocus)
    }

    @Test fun predictiveReversalBeforeFirstEventIsResponsive() {
        assertEquals(.37f, searchPredictiveProgress(.37f, .42f, .42f), .001f)
        assertEquals(.685f, searchPredictiveProgress(.37f, .21f, .42f), .001f)
        assertEquals(1f, searchPredictiveProgress(.37f, 0f, .42f), .001f)
    }

    @Test fun reducedMotionOpacityIsNotMultipliedByCollapsedGeometry() {
        val host = code("main/ui/search/SearchMotion.kt")
        assertTrue(host.contains("alpha = if (!motion.canMove || appReduceMotion) fade.value"))
        assertTrue(host.contains("if (!motion.canMove || appReduceMotion) 1f"))
        assertTrue(host.contains("open -> SEARCH_OPEN_STIFFNESS"))
        assertTrue(host.contains("else -> SEARCH_CLOSE_STIFFNESS"))
        assertFalse(host.contains("alpha = fade.value *"))
        assertFalse(host.contains("if (open) fade.snapTo(0f)"))
        assertFalse(host.contains("searchFallbackTarget"))
    }

    @Test fun midFlightCloseAndReopenHandOffActualSpringVelocity() {
        fun spec(open: Boolean) = searchSpring(open).let { FloatSpringSpec(it.dampingRatio, it.stiffness, .001f) }
        val opening = spec(true)
        val closing = spec(false)
        val owner = SearchAnimationOwner()
        val t = 110_000_000L
        val p = opening.getValueFromNanos(t, 0f, 1f, 0f)
        owner.interrupt(opening.getVelocityFromNanos(t, 0f, 1f, 0f))
        val v = owner.takeVelocity(0f)
        assertTrue(p in 0.5f..0.95f && v > 0f)
        assertEquals(p, closing.getValueFromNanos(0L, p, 0f, v), .001f)
        assertEquals(v, closing.getVelocityFromNanos(0L, p, 0f, v), .001f)
        val q = closing.getValueFromNanos(t, p, 0f, v)
        val w = owner.takeVelocity(closing.getVelocityFromNanos(t, p, 0f, v))
        assertTrue(q > 0f && q < p && w < 0f)
        assertEquals(q, opening.getValueFromNanos(0L, q, 1f, w), .001f)
        assertEquals(w, opening.getVelocityFromNanos(0L, q, 1f, w), .001f)
        assertEquals(1f, opening.getValueFromNanos(600_000_000L, q, 1f, w), .001f)
    }

    @Test fun interruptedProgressRetainsPositionAndVelocityForReentry() {
        val owner = SearchAnimationOwner()
        val oldToken = owner.claim()
        val next = owner.interrupt(-2.4f)
        assertFalse(owner.owns(oldToken))
        assertTrue(owner.owns(next))
        assertEquals(-2.4f, owner.takeVelocity(0f), .001f)
        assertEquals(null, owner.releaseVelocity)
    }

    @Test fun hostKeepsPageAtUnitScaleAndOnlyMeasuresToolbarWidth() {
        val host = code("main/ui/search/SearchMotion.kt")
        assertTrue(host.contains("Animatable(0f)"))
        assertTrue(host.contains("child.place(full - width, 0)"))
        assertTrue(host.contains("GlasmioSearchToolbar("))
        assertFalse(host.contains("clipPath(path)"))
        assertTrue(host.contains("state.reopen()"))
        assertTrue(host.contains(".graphicsLayer {"))
        assertFalse(host.contains("scaleX ="))
        assertFalse(host.contains("focusGranted"))
        assertFalse(host.contains("GenericShape"))
        assertFalse(host.contains(".size(with(density)"))
        assertFalse(host.contains("scaleX = bounds.width"))
        assertFalse(host.contains("scaleY = bounds.height"))
        assertFalse(host.contains("GlobalPredictiveBack"))
        assertTrue(host.contains("PredictiveBackHandler"))
        assertTrue(host.contains("val recoveryToken = owner.interrupt(velocity)"))
        assertTrue(host.contains("settle(true, handoffVelocity, recoveryToken)"))
        assertTrue(host.contains("searchPredictiveProgress(start, event.progress, firstEvent)"))
        assertTrue(host.contains("owner.releaseVelocity = velocity"))
        assertTrue(host.contains("latestSystemAnimationsEnabled"))
        assertTrue(host.contains("tween(140)"))
        assertTrue(host.contains("MotionPrefs.systemAnimationsEnabled"))
        assertTrue(host.contains("!imeVisible && predictive"))
        assertFalse(host.contains("NavigationGlassMaterial.Clear"))
        assertFalse(host.contains("GlassSurface(backdrop = source.backdrop"))
        val toolbar = code("main/ui/search/SearchMotion.kt")
        assertFalse(toolbar.contains("background(colors.segmentedControlBackground"))
        assertTrue(toolbar.contains("modifier = movingBar.height(48.dp)"))
        assertFalse(toolbar.contains("graphicsLayer { alpha = materialProgress }"))
        assertFalse(toolbar.contains("ic_board_search"))
        assertTrue(toolbar.contains("fun searchSpring(open: Boolean"))
        assertFalse(toolbar.contains(".alpha((p / .08f)"))
        val page = code("main/ui/search/SearchPage.kt")
        assertTrue(page.contains("searchBackdropAlpha("))
        assertTrue(page.contains("background(background)"))
        assertFalse(page.contains("background.copy("))
    }

    @Test fun rootUsesActiveGraphAndDoesNotSlidePageBeforeClosingMorph() {
        val root = code("main/WanzaiRoot.kt")
        assertTrue(root.contains("SearchSourceContent(searchMotion)"))
        assertTrue(root.contains("graph = activeApp,"))
        assertTrue(root.contains("select { openApp(selected) }"))
        assertTrue(root.contains("select { handleSearchAction(action) }"))
        val page = code("main/ui/search/SearchPage.kt")
        assertTrue(page.indexOf("SearchToolbar(field") in 0 until page.indexOf("LazyColumn("))
        assertTrue(page.contains("if (requestInputFocus)"))
        assertTrue(page.contains("focusRequester.requestFocus()"))
        assertTrue(page.contains("keyboard?.show()"))
        assertTrue(root.contains("requestInputFocus = ready"))
        assertFalse(root.contains("modifier = Modifier.predictiveBackTransform({ backProgress }, { backEdge })"))
    }

    @Test fun buttonKeepsAppearanceAndCapturesValidatedBackdropAndFocus() {
        val button = code("main/ui/design/liquid/GlasmioSearchButton.kt")
        assertTrue(button.contains("boundsInWindow()"))
        assertTrue(button.contains("SearchOrigin("))
        assertTrue(button.contains("bounds, backdrop,"))
        assertTrue(button.contains("lease.matches(bounds, window)"))
        assertTrue(button.contains("focus.requestFocus()"))
    }

}
