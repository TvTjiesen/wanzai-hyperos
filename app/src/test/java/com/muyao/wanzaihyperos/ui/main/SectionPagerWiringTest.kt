package com.muyao.wanzaihyperos.ui.main

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class SectionPagerWiringTest {
    private fun source(name: String) = File("src/main/java/com/muyao/wanzaihyperos/ui/main/$name.kt").readText()

    @Test fun standardPagerIsTheOnlyPageMovementAndKeepsStableKeys() {
        val shell = source("WanzaiMainShell")
        assertEquals(1, Regex("\\bHorizontalPager\\(").findAll(shell).count())
        assertTrue(shell.contains("key = { MainSection.entries[it] }"))
        assertTrue(shell.contains("beyondViewportPageCount = 0"))
        assertTrue(shell.contains("val swipeEnabled = !overlaysVisible && customization.swipePages"))
        assertTrue(shell.contains("userScrollEnabled = swipeEnabled && !crossAxis"))
        for (old in listOf("AnimatedContent(", "swipePx", "swipeGen", "navDir", ".swipeToSwitchSection(", "delay(280)", "translationX =")) {
            assertFalse("Old movement still present: $old", shell.contains(old))
        }
    }

    @Test fun selectionCancelsEarlierJobAndPublishesOnlySettledCurrentIntent() {
        val shell = source("WanzaiMainShell")
        val select = shell.substringAfter("fun selectPage(target: Int)").substringBefore("DisposableEffect(Unit)")
        assertTrue(select.indexOf("selectionJob?.cancel()") < select.indexOf("selectionScope.launch"))
        assertTrue(select.contains("pagerState.animateScrollToPage(page, animationSpec = spring(dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy, stiffness = 420f))"))
        assertTrue(select.contains("pagerState.scrollToPage(page)"))
        assertTrue(select.contains("withContext(NonCancellable)"))
        assertTrue(select.contains("if (generation == selectionGeneration)"))
        assertTrue(select.contains("requestedPage = null"))
        val tap = shell.substringAfter("onSelect = { idx ->").substringBefore("backdrop =")
        assertTrue(tap.indexOf("uiState.selectedTab = idx") < tap.indexOf("selectPage(idx)"))
        assertTrue(shell.contains("!scrolling && pending == null && generation == selectionGeneration"))
        assertTrue(shell.contains("val pageOffset = ((pagerState.currentPage - s) + pagerState.currentPageOffsetFraction)"))
        assertTrue(shell.contains("softEdges && pagerState.isScrollInProgress && edgeFraction > 0.002f"))
        assertTrue(shell.contains("!motion.highContrast && motion.glassIsTranslucent"))
        assertTrue(shell.contains("(radiusStep / 16f) * 8f * density"))
        assertTrue(shell.contains("RoundedCornerShape((18f * edgeFraction).dp)"))
        assertTrue(shell.contains("if (distanceToEdge >= 3.0 * radius) return pixel"))
        assertTrue(shell.contains("renderEffect = if (!clip || edgeShader == null || radiusStep == 0)"))
        assertTrue(shell.contains("requestedPage == null && !pagerState.isScrollInProgress && pagerState.settledPage == settled"))
        assertTrue(shell.contains("uiState.selectedTab.coerceIn(0, maxIdx) == committedPage"))
        assertTrue(shell.contains("uiState.publishSettledTab(settled, revision)"))
        assertTrue(shell.contains("revision == uiState.tabRequestRevision && revision == consumedRequestRevision"))
        assertTrue(shell.contains("revision != consumedRequestRevision"))
        assertTrue(tap.indexOf("consumedRequestRevision = uiState.tabRequestRevision") < tap.indexOf("selectPage(idx)"))
        assertFalse(shell.contains("target != committedPage"))
        assertTrue(shell.contains("if (notifiedPage != settled)"))
        assertTrue(shell.contains("onDispose { selectionJob?.cancel() }"))
    }

    @Test fun nonAdjacentTabJumpNeverDimsOrFlashesHome() {
        val shell = source("WanzaiMainShell")
        assertFalse("回首页或跨页切换不再使用全屏暗化/缩放闪烁层", shell.contains("tabJumpReveal"))
        assertFalse("HorizontalPager 不得再做 0.35f 淡入闪烁", shell.contains("0.35f + 0.65f"))
    }

    @Test fun quickActionsKeepTabsAsTabsAndMorphOnlyRealSecondaryDestinations() {
        val dashboard = File("src/main/java/com/muyao/wanzaihyperos/ui/home/redesign/HomeDashboard.kt").readText()
        val home = File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt").readText()
        assertTrue(dashboard.contains("homeMorphSource(\n                                \"quick-${'$'}{action.id}\""))
        assertFalse(dashboard.contains("MorphTabSourceRegistry"))
        assertFalse(dashboard.contains("MorphTabShellOverlay"))
        assertFalse(dashboard.contains("quickActionMorphSource"))
        assertFalse(home.contains("quickMorphKeys"))
        assertFalse(home.contains("quickActionOrigins"))
        assertTrue(home.contains("onOpenTimetable = if (previewOnly) ({}) else onOpenTimetable"))
        assertTrue(home.contains("onOpenMessages = if (previewOnly) ({}) else onOpenMessages"))
        assertTrue(dashboard.contains("morphState?.prepare("))
        assertTrue(home.contains(".homeMorphSource(\"focus\", morphState"))
    }

    @Test fun everyCompletedTabGestureSubmitsIntentEvenOnCurrentTransitPage() {
        val navigation = File("../third_party/glasmio/glasmio-ui/src/main/java/io/github/neoruaa/glasmio/ui/GlassBottomBar.kt").readText()
        val release = navigation.substringAfter("onDragStopped = {").substringBefore("onDrag = {")
        assertTrue(release.contains("stableOnSelected(tabItemsState.value[target].key)"))
        assertFalse(release.contains("if (target != selectedIndexState.value)"))
        val cancel = navigation.substringAfter("onDragCancelled = {").substringBefore("onDragStopped = {")
        assertFalse(cancel.contains("stableOnSelected("))
        assertTrue(release.contains("val releasedTarget = gestureTarget.value"))
        assertTrue(release.contains("releasedTarget.fastRoundToInt()"))
        assertFalse(release.contains("val target = targetValue"))
        assertTrue(cancel.contains("gestureTarget.value = null"))
        val programmatic = navigation.substringAfter("LaunchedEffect(selectedIndex, dragAnimation, gestureActive)").substringBefore("val selectionFeedbackEnabled")
        assertTrue(programmatic.contains("if (!gestureActive &&"))
        assertFalse(programmatic.contains("stableOnSelected("))
        val drag = navigation.substringAfter("onDrag = { _, dragAmount ->").substringBefore("lensStyle = NativeControlLensStyle.TabBarIndicator")
        assertTrue(drag.contains("val currentTarget = gestureTarget.value ?: return@DampedDragAnimation"))
        assertTrue(drag.contains("gestureTarget.value = nextTarget"))
    }

    @Test fun pageChromeBackdropAndVisibilityRemainPerPageNotShared() {
        val shell = source("WanzaiMainShell")
        assertTrue(shell.contains("MainSection.entries.map { PageChrome() }"))
        assertTrue(shell.contains("LocalPageChrome provides pageChromes[s]"))
        assertTrue(shell.contains("LocalLargeTitle provides MainSection.entries[s].label"))
        assertTrue(shell.contains("LocalPageActive provides (s == pagerState.settledPage && !pagerState.isScrollInProgress &&"))
        assertTrue(shell.contains("(!overlaysVisible || returnFrameReady)"))
        assertTrue(shell.contains("val baseOverlaysVisible = secondaryStack.isNotEmpty() || navDepth > 1"))
        assertTrue("搜索关闭中保留源 ownership，但已收起时先恢复 backdrop/页面活跃态",
            shell.contains("LocalSearchMotion.current?.expanded == false") &&
                shell.contains("val returnFrameReady = searchActive &&"))
        assertTrue("搜索展开期间冻结底层、开始关闭即交还源页绘制",
            shell.contains("val freezeShellUnderOverlay = baseOverlaysVisible ||") &&
                shell.contains("LocalSearchMotion.current?.expanded == true"))
        assertTrue("次级路由覆盖主壳时必须同步暂停主壳 backdrop 录制与活跃态", shell.contains("secondaryStack.isNotEmpty() || navDepth > 1"))
        assertTrue("主壳覆盖或退场动效期间必须暂停 GPU 亮度回读以避免 setSurface 卡顿", shell.contains("LocalBackdropLuminanceSamplingEnabled provides luminanceSamplingEnabled"))
        assertTrue(shell.contains("LocalPageVisible provides (s == pagerState.settledPage &&"))
        assertTrue(shell.contains("(!overlaysVisible || returnFrameReady)"))
        assertTrue(shell.contains("val pageBackdrop = rememberLayerBackdrop()"))
        assertTrue(shell.contains("val recordEnabled = !recorderOff && isCurrent"))
        assertTrue(shell.contains("remember(pageBackdrop, recordEnabled) { mutableStateOf(false) }"))
        assertTrue(shell.contains("LaunchedEffect(pageBackdrop, recordEnabled)"))
        assertEquals(2, Regex("withFrameNanos \\{ \\}").findAll(shell).count())
        assertTrue(shell.contains("LaunchedEffect(s, pageBackdrop, isCurrent, recordEnabled, sampleReady.value)"))
        assertTrue(shell.contains("if (isCurrent && recordEnabled && sampleReady.value) activeBackdrop.value = pageBackdrop"))
        assertTrue(shell.contains(".then(if (recordEnabled)"))
        assertTrue(shell.contains("if (activeBackdrop.value === pageBackdrop) activeBackdrop.value = null"))
        assertEquals(1, Regex("\\bGlassNavBar\\(").findAll(shell).count())
        val home = File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt").readText()
        assertTrue(home.contains("homeUsesLightStatusIcons("))
        assertTrue(home.contains("chrome.sampledTopLuminance, statusCollapse"))
        val statusIcons = home.substringAfter("HomeStatusBarIcons(").substringBefore("val pageActive =")
        assertTrue("只有当前正常首页可写状态栏，布局 preview 与二级页顶层覆盖时不得抢占", statusIcons.contains("active = activeHome && !previewOnly && allowStatusBarIcons,"))
        assertTrue("次级路由覆盖主壳时必须交还状态栏明暗控制", shell.contains("allowStatusBarIcons = navDepth <= 1,"))
        val statusScope = home.substringAfter("private fun HomeStatusBarIcons(").substringBefore("private fun LightStatusBarIcons(")
        assertTrue("折叠动画状态仅在状态栏子组合消费", statusScope.contains("animateFloatAsState(chrome.progress") && statusScope.contains("LightStatusBarIcons("))
        assertFalse("返回状态栏明暗必须由真实首页亮度策略决定，不用固定白图标延时覆盖浅色首页", statusScope.contains("restoringAfterSearch") || statusScope.contains("light = if (restoringAfterSearch) true"))
        assertTrue(home.contains("DisposableEffect(light, window, active)"))
        assertTrue(home.contains("if (!active) return@DisposableEffect onDispose { }"))
        assertTrue("离场时应恢复先前状态栏外观", home.contains("onDispose { controller.isAppearanceLightStatusBars = previous }"))
    }

    @Test fun onlyTopmostOverlayStaysActiveWhileMainPagerIsBlocked() {
        val shell = source("WanzaiMainShell")
        assertTrue(shell.contains("LocalPageActive provides (secondaryStack.lastOrNull() == ShellSecondaryPage.Appearance)"))
        assertFalse(shell.contains("showAccessibility"))
        assertTrue(shell.contains("LocalPageActive provides (secondaryStack.lastOrNull() == ShellSecondaryPage.Periods)"))
        assertTrue(shell.contains("LocalPageActive provides (secondaryStack.lastOrNull() == ShellSecondaryPage.Reminders)"))
        assertTrue(shell.contains("val swipeEnabled = !overlaysVisible && customization.swipePages"))
        assertTrue(shell.contains("userScrollEnabled = swipeEnabled && !crossAxis"))
    }

    @Test fun heldBallConsumesBeforePagerMainWithoutPermanentRegion() {
        val ball = File("src/main/java/com/muyao/wanzaihyperos/ui/design/ai/AiBall.kt").readText()
        val gesture = ball.substringAfter("awaitEachGesture {").substringBefore("} finally")
        assertTrue(gesture.contains("awaitPointerEvent(PointerEventPass.Initial)"))
        // 动效 2 新策略：HOLD 判定先于认领/消费（滚动在此期间可正常接管）；
        // 确认长按后才 claim + consume，且消费先于 Main 传递（拖动小球不触发翻页）。
        assertTrue(gesture.indexOf("withTimeoutOrNull(AiBallDrag.HOLD_MS)") < gesture.indexOf("HorizontalDragZones.claimPointer"))
        assertTrue(gesture.indexOf("HorizontalDragZones.claimPointer") < gesture.indexOf("change.consume()"))
        assertTrue(gesture.indexOf("change.consume()") < gesture.indexOf("awaitPointerEvent(PointerEventPass.Main)"))
        assertTrue(gesture.contains("aiBallPressDecision("))
        assertTrue(gesture.contains("viewConfiguration.touchSlop"))
        assertTrue(ball.contains("HorizontalDragZones.releasePointers(captureOwner)"))
        assertFalse(ball.contains("HorizontalDragZones.set("))
        assertFalse(ball.contains("detectDragGestures"))
    }
}
