package com.muyao.wanzaihyperos.ui.main.pages

import com.muyao.wanzaihyperos.data.AppearanceSettings
import com.muyao.wanzaihyperos.data.HomeLayoutOrder
import com.muyao.wanzaihyperos.data.HomeQuickActionCatalog
import com.muyao.wanzaihyperos.ui.TestI18nSource
import com.muyao.wanzaihyperos.ui.home.HomeLayoutDragItem
import com.muyao.wanzaihyperos.ui.home.HomeLayoutDragState
import com.muyao.wanzaihyperos.ui.home.HomeLayoutEditing
import androidx.compose.foundation.lazy.LazyListState
import com.muyao.wanzaihyperos.ui.home.homeLayoutDragTarget
import com.muyao.wanzaihyperos.ui.home.homeLayoutEdgeVelocity
import com.muyao.wanzaihyperos.ui.home.homeLayoutPointerY
import java.io.File
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutPageTest {
    private val source = TestI18nSource.resolveZhCn(File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeLayoutPage.kt").readText())
    private val homeSource = TestI18nSource.resolveZhCn(File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt").readText())
    private val editorSource = TestI18nSource.resolveZhCn(File("src/main/java/com/muyao/wanzaihyperos/ui/home/HomeLayoutEditor.kt").readText())

    @Test fun `full real home canvas is separate from settings scrolling`() {
        assertTrue(source.contains("HomeSectionPage("))
        assertTrue(source.contains("layoutEditing = editing"))
        assertTrue(source.contains("if (!settingsOpen)"))
        assertTrue(source.contains("Modifier.fillMaxSize().clipToBounds()"))
        assertTrue(source.contains("topInset = padding.calculateTopPadding() + 8.dp"))
        assertFalse(source.contains("Modifier.weight(1f).fillMaxWidth().clipToBounds()"))
        assertFalse(source.contains(".padding(padding)"))
        assertFalse(source.contains("heightIn(min = 560.dp, max = 820.dp)"))
        assertFalse(source.contains("height(3.dp)"))
        assertTrue(homeSource.contains("layoutEditing?.listState ?: homeListState"))
        assertTrue(homeSource.contains("Modifier.fillMaxSize().then(editorGestures)"))
        assertTrue(source.contains("LocalThemeCustomization provides draft.customization"))
        assertTrue(source.contains("LocalDensity provides previewDensity"))
        assertTrue(source.contains("enterSettled: Boolean = true"))
        assertTrue(source.contains("if (!enterSettled)"))
        assertTrue(source.contains("LocalBackdropLuminanceSamplingEnabled provides false"))
    }

    @Test fun `preview cannot refresh navigate or persist school week`() {
        assertTrue(homeSource.contains("val previewOnly = layoutEditing != null"))
        assertTrue(homeSource.contains("if (previewOnly || !activeHome || desktop) return@LaunchedEffect"))
        assertTrue(homeSource.indexOf("if (previewOnly || !activeHome || desktop)") < homeSource.indexOf("ensureBundledDefaultReady()"))
        assertTrue(homeSource.contains("if (!previewOnly && pageActive && entryGate.claim(\"home\", entryOwner))"))
        assertTrue(homeSource.contains("persist = !previewOnly"))
        assertTrue(homeSource.contains("onOpenTimetable = if (previewOnly) ({}) else onOpenTimetable"))
        assertTrue(homeSource.contains("onOpen = { if (!previewOnly)"))
        assertTrue(editorSource.contains("Modifier.matchParentSize().pointerInput(Unit)"))
        assertTrue(editorSource.contains("clearAndSetSemantics"))
    }

    @Test fun `draft only commits on Done and Cancel discards`() {
        assertTrue(source.contains("fun cancel()"))
        assertTrue(source.contains("UiPrefs.applyAppearance(UiPrefs.appearanceSnapshot().applyHomeLayoutDraft(editor.draft))"))
        assertEquals(1, Regex("UiPrefs\\.applyAppearance\\(").findAll(source).count())
        assertFalse(source.contains("onDispose { UiPrefs.applyAppearance"))
        assertFalse(source.contains("delay(200)"))
        assertTrue(source.contains("editor.undo?.let { previous -> editor = HomeLayoutDraft(previous) }"))
        assertTrue(source.contains("rememberSaveable(stateSaver = homeLayoutDraftSaver)"))
        assertTrue(source.contains("ValueSlider(value, maximum, onChange = onChange)"))
    }

    @Test fun `restoring disabled cards enables their required data while hiding retains it`() {
        for ((id, feature) in listOf("todos" to "todos", "rollcall" to "rollcall", "szty" to "szty", "timeline" to "courses")) {
            val initial = AppearanceSettings(modules = emptySet())
            assertFalse(initial.isHomeLayoutSectionVisible(id))
            val restored = initial.toggleHomeLayoutSection(id)
            assertEquals(setOf(feature), restored.modules)
            assertTrue(restored.isHomeLayoutSectionVisible(id))
            val hidden = restored.toggleHomeLayoutSection(id)
            assertEquals(setOf(feature), hidden.modules)
            assertFalse(hidden.isHomeLayoutSectionVisible(id))
            assertTrue(hidden.toggleHomeLayoutSection(id).isHomeLayoutSectionVisible(id))
        }
        val initial = AppearanceSettings(modules = emptySet())
        assertTrue(initial.isHomeLayoutSectionVisible("hero"))
        assertTrue(initial.isHomeLayoutSectionVisible("quick-actions"))
        assertFalse(initial.isHomeLayoutSectionVisible("unknown"))
        assertEquals(initial, initial.toggleHomeLayoutSection("unknown"))
    }

    @Test fun `runtime preview visibility follows hide and restore draft transitions`() {
        val list = LazyListState()
        val drag = HomeLayoutDragState()
        fun runtimeVisible(settings: AppearanceSettings, id: String): Boolean = HomeLayoutEditing(
            settings = settings, onMove = { _, _ -> }, onToggle = {}, listState = list, dragState = drag,
            onDragStart = {}, onDragEnd = {},
        ).visible(id)
        for (id in HomeLayoutOrder.defaults) {
            val initial = AppearanceSettings(modules = emptySet(), hiddenHomeSections = setOf(id))
            val restored = initial.toggleHomeLayoutSection(id)
            val hidden = restored.toggleHomeLayoutSection(id)
            assertFalse("hidden $id must not render business content", runtimeVisible(initial, id))
            assertTrue("restoring $id must immediately render its real content", runtimeVisible(restored, id))
            assertFalse("hiding $id must immediately remove real content", runtimeVisible(hidden, id))
            assertEquals(initial.homeOrder, hidden.homeOrder)
        }
    }

    @Test fun `move and visibility actions preserve deterministic ordering and valid settings`() {
        val initial = AppearanceSettings()
        val moved = initial.moveHomeLayoutSection("todos", -1).validated()
        assertEquals(listOf("hero", "todos", "quick-actions"), moved.homeOrder.take(3))
        assertEquals(initial.homeOrder, initial.moveHomeLayoutSection("hero", -1).homeOrder)
        assertEquals(HomeLayoutOrder.defaults, initial.toggleHomeLayoutSection("quick-actions").homeOrder)
    }

    @Test fun `quick actions keep at least one and at most eight while retaining selection order`() {
        var settings = AppearanceSettings()
        settings = settings.toggleHomeQuickAction("scan").validated()
        assertEquals(HomeQuickActionCatalog.defaults + "scan", settings.customization.homeQuickActions)
        settings = settings.toggleHomeQuickAction("jw").toggleHomeQuickAction("jw").validated()
        assertEquals(listOf("timetable", "messages", "appearance", "scan", "jw"), settings.customization.homeQuickActions)
        val single = settings.copy(customization = settings.customization.copy(homeQuickActions = listOf("apps")))
        assertEquals(single, single.toggleHomeQuickAction("apps"))
        val full = settings.copy(customization = settings.customization.copy(homeQuickActions = HomeQuickActionCatalog.items.take(8).map { it.id }))
        assertEquals(full, full.toggleHomeQuickAction("apps"))
        assertEquals(full, full.toggleHomeQuickAction("unknown"))
        assertEquals(7, full.toggleHomeQuickAction("jw").validated().customization.homeQuickActions.size)
    }

    @Test fun `quick action choices participate in undo recreation and layout-only commit`() {
        val original = AppearanceSettings()
        val next = original.toggleHomeQuickAction("scan")
        val editor = HomeLayoutDraft(next, undo = original)
        val restored = Json.decodeFromString<HomeLayoutDraft>(Json.encodeToString(editor.checkpoint()))
        assertEquals(next.customization.homeQuickActions, restored.draft.customization.homeQuickActions)
        assertEquals(HomeQuickActionCatalog.defaults, restored.undo?.customization?.homeQuickActions)
        val latest = original.copy(customization = original.customization.copy(glassQuality = "max", predictiveBack = false))
        val applied = latest.applyHomeLayoutDraft(restored.draft).validated()
        assertEquals(next.customization.homeQuickActions, applied.customization.homeQuickActions)
        assertEquals("max", applied.customization.glassQuality)
        assertFalse(applied.customization.predictiveBack)
    }

    @Test fun `drag cancellation restores draft without replacing previous undo`() {
        val original = AppearanceSettings()
        val changed = original.moveHomeLayoutSection("todos", 1)
        val priorUndo = original.copy(density = "compact")
        val active = HomeLayoutDraft(draft = changed, undo = priorUndo, preDrag = original)
        assertEquals(original, active.finishDrag(cancelled = true).draft)
        assertEquals(priorUndo, active.finishDrag(cancelled = true).undo)
        val completed = active.finishDrag(cancelled = false)
        assertEquals(original, completed.undo)
        assertEquals(changed, completed.draft)
        assertNull(completed.preDrag)
        assertEquals(priorUndo, active.copy(draft = original).finishDrag(cancelled = false).undo)
    }

    @Test fun `recreation stores the pre-gesture checkpoint and preserves undo`() {
        val original = AppearanceSettings()
        val active = HomeLayoutDraft(original.moveHomeLayoutSection("todos", 1), original.copy(density = "compact"), original)
        val restored = Json.decodeFromString<HomeLayoutDraft>(Json.encodeToString(active.checkpoint()))
        assertEquals(original, restored.draft)
        assertEquals(active.undo, restored.undo)
        assertNull(restored.preDrag)
    }

    @Test fun `apply layout preserves unrelated theme wallpaper and customization edits`() {
        val latest = AppearanceSettings(theme = "Dark", sky = "night", dim = 68, glass = "off")
            .let { it.copy(customization = it.customization.copy(accent = "rose", topBlur = 30)) }
        val draft = AppearanceSettings(density = "compact", hiddenHomeSections = setOf("rollcall"))
            .let { it.copy(customization = it.customization.copy(homeTitle = "我的校园", cardOpacity = 75)) }
        val applied = latest.applyHomeLayoutDraft(draft).validated()
        assertEquals(latest.theme, applied.theme)
        assertEquals(latest.sky, applied.sky)
        assertEquals(latest.dim, applied.dim)
        assertEquals(latest.glass, applied.glass)
        assertEquals(latest.customization.accent, applied.customization.accent)
        assertEquals(latest.customization.topBlur, applied.customization.topBlur)
        assertEquals("compact", applied.density)
        assertEquals(setOf("rollcall"), applied.hiddenHomeSections)
        assertEquals("我的校园", applied.customization.homeTitle)
        assertEquals(75, applied.customization.cardOpacity)
    }

    @Test fun `drag pointer uses padded list coordinates and stable grab offset`() {
        assertEquals(92f, homeLayoutPointerY(100f, 8), .001f)
        val state = HomeLayoutDragState()
        state.start("hero", 70f, 20f)
        state.moveTo(100f)
        assertEquals(50f, state.grabOffset, .001f)
        assertEquals(30f, state.direction, .001f)
        assertEquals(30f, state.pointerY - 20f - state.grabOffset, .001f)
        state.clear()
        assertNull(state.id)
    }

    @Test fun `reordering crosses target centre and cannot oscillate while pointer is stationary`() {
        val order = listOf("hero", "todos", "timeline")
        val items = listOf(HomeLayoutDragItem("hero", 0, 200), HomeLayoutDragItem("todos", 216, 80), HomeLayoutDragItem("timeline", 312, 300))
        assertNull(homeLayoutDragTarget(order, "hero", 255f, 20f, items))
        assertEquals("todos", homeLayoutDragTarget(order, "hero", 257f, 20f, items))
        val moved = listOf("todos", "hero", "timeline")
        val reflowed = listOf(HomeLayoutDragItem("todos", 0, 80), HomeLayoutDragItem("hero", 96, 200), HomeLayoutDragItem("timeline", 312, 300))
        assertNull(homeLayoutDragTarget(moved, "hero", 257f, 20f, reflowed))
        assertEquals("todos", homeLayoutDragTarget(moved, "hero", 39f, -20f, reflowed))
        assertNull(homeLayoutDragTarget(order, "hero", 500f, 0f, items))
    }

    @Test fun `edge velocity respects density bounds and short viewports`() {
        assertEquals(0f, homeLayoutEdgeVelocity(300f, -8, 600, 1f), .001f)
        assertEquals(-720f, homeLayoutEdgeVelocity(-8f, -8, 600, 1f), .001f)
        assertEquals(720f, homeLayoutEdgeVelocity(600f, -8, 600, 1f), .001f)
        assertEquals(1440f, homeLayoutEdgeVelocity(1200f, -16, 1200, 2f), .001f)
        assertEquals(0f, homeLayoutEdgeVelocity(0f, 0, 0, 1f), .001f)
        assertEquals(0f, homeLayoutEdgeVelocity(10f, 0, 20, 1f), .001f)
    }

    @Test fun `list owns drag checkpoint and accessibility alternatives remain available`() {
        assertTrue(editorSource.contains("awaitLongPressOrCancellation(down.id)"))
        assertTrue(editorSource.contains("latest.onDragStart()"))
        assertTrue(editorSource.contains("latest.onDragEnd(!completed)"))
        assertTrue(editorSource.contains("list.scrollBy(velocity * elapsed)"))
        assertTrue(editorSource.contains("list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)"))
        assertTrue(editorSource.contains("if (dragging) pinnable?.pin() else null"))
        assertTrue(editorSource.contains("onDispose { handle?.release() }"))
        assertTrue(editorSource.contains("CustomAccessibilityAction(\"上移\")"))
        assertTrue(editorSource.contains("CustomAccessibilityAction(\"下移\")"))
        assertTrue(editorSource.contains("sizeIn(minWidth = 48.dp, minHeight = 48.dp)"))
        assertFalse(editorSource.contains("detectDragGesturesAfterLongPress"))
        assertTrue(editorSource.contains("line.3.horizontal"))
        assertTrue(editorSource.contains("长按拖动排序"))
        assertFalse(editorSource.contains("chevron.up"))
        assertFalse(editorSource.contains("chevron.down"))
        assertFalse(editorSource.contains("CompactAction(\"上移"))
        assertFalse(editorSource.contains("CompactAction(\"下移"))
    }

    @Test fun `toolbar keeps Done clear of the tabs and secondary text neutral`() {
        val actions = source.substringAfter("extraActions = {").substringBefore("        },")
        assertTrue(actions.contains("ToolbarText(\"撤销\""))
        val spacer = actions.indexOf("Spacer(Modifier.width(4.dp))")
        assertTrue("完成按钮与分段切换之间要留出额外间隙", spacer >= 0)
        assertTrue("完成按钮在撤销间隙之后", spacer < actions.indexOf("Modifier.sizeIn(minWidth = 56.dp, minHeight = 48.dp)"))
        assertTrue(actions.contains("WanzaiPaperPrimaryButton("))
        assertTrue(actions.contains("text = \"完成\""))
        assertTrue(actions.contains("onClick = ::done"))
        assertTrue(actions.contains("enabled = !closing && !dragging"))
        val primary = java.io.File("src/main/java/com/muyao/wanzaihyperos/ui/components/WanzaiGlasmioControls.kt").readText(Charsets.UTF_8)
            .substringAfter("fun WanzaiPaperPrimaryButton(").substringBefore("/** Shared native lens")
        assertTrue("primary paper helper keeps button semantics", primary.contains("onClick = onClick") && primary.contains("enabled = enabled") && primary.contains("Role.Button"))
        assertFalse(actions.contains("WanzaiButton("))
        assertTrue(actions.contains("\"完成\""))
        val toolbarText = source.substringAfter("private fun ToolbarText(").substringBefore("@Composable")
        assertTrue(toolbarText.contains("colors.onSurface else colors.onSurfaceVariantSummary.copy(alpha = .38f)"))
        assertFalse("取消/撤销是次要操作，不能再用主色", toolbarText.contains("colors.primary"))
        assertTrue(source.contains("GlasmioGroupedList"))
        assertFalse(source.contains("OutlinedTextField"))
    }

    @Test fun `native quick action editor and segmented controls share the live draft`() {
        assertTrue(source.contains("SettingsGroupTitle(\"快捷入口自定义\")"))
        assertTrue(source.contains("HomeQuickActionCatalog.items.chunked(2)"))
        assertTrue(source.contains("draft.toggleHomeQuickAction(action.id)"))
        assertTrue(source.contains("haptics.tick()"))
        assertEquals(2, Regex("WanzaiSegmentedControl\\(").findAll(source).count())
        assertTrue(source.contains("GlobalPredictiveBack("))
        assertTrue(source.contains("enabled = !dragging && !closing"))
        assertTrue(source.contains("completeToTwo = true"))
        assertTrue(source.contains("BackHandler(enabled = dragging) { }"))
        assertTrue(source.contains("predictiveBackTransform({ backProgress }, { backEdge })"))
        assertTrue(homeSource.contains("layoutEditing?.settings?.customization?.homeQuickActions ?: LocalThemeCustomization.current.homeQuickActions"))
        assertFalse(source.contains("GlassSurface("))
        assertFalse(source.contains("GlasmioSegmentedControl("))
        val dashboard = File("src/main/java/com/muyao/wanzaihyperos/ui/home/redesign/HomeDashboard.kt").readText()
        assertEquals(1, Regex("GlassSurface\\(").findAll(dashboard).count())
        listOf("Timetable", "Jw", "Messages", "Appearance", "Scan", "Rollcall", "Todos", "Szty", "Search", "Tron", "Zhgy", "Apps").forEach {
            assertTrue("Missing native destination $it", dashboard.contains("onOpen$it"))
            assertTrue("Missing preview guard for $it", homeSource.contains("onOpen$it = if (previewOnly) ({}) else onOpen$it"))
        }
        assertTrue(dashboard.contains("HomeQuickActionCatalog.normalize(actions)"))
        assertTrue(dashboard.contains("maxWidth >= 304.dp && LocalDensity.current.fontScale < 1.3f"))
        assertTrue(dashboard.contains("repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }"))
        assertTrue(dashboard.contains("maxLines = 1, softWrap = false"))
    }

    @Test fun `route and shell predictive back share the global preference without a root handler`() {
        val root = File("src/main/java/com/muyao/wanzaihyperos/WanzaiRoot.kt").readText()
        val transitions = File("src/main/java/com/muyao/wanzaihyperos/nav/RouteTransitions.kt").readText()
        val back = File("src/main/java/com/muyao/wanzaihyperos/ui/design/PredictiveBack.kt").readText()
        val shell = File("src/main/java/com/muyao/wanzaihyperos/ui/main/WanzaiMainShell.kt").readText()
        assertTrue(root.contains("val predictiveBack = UiPrefs.themeCustomization.predictiveBack"))
        assertTrue(root.contains("remember(navTuning, motion.animationsEnabled, predictiveBack)"))
        assertEquals(2, Regex("predictiveBack = predictiveBack").findAll(root).count())
        assertFalse(root.substringBefore("entry<Route.Login>").contains("GlobalPredictiveBack("))
        val searchOverlay = root.substringAfter("SearchMotionHost(searchMotion)")
        assertFalse(searchOverlay.contains("GlobalPredictiveBack("))
        assertFalse(searchOverlay.contains("predictiveBackTransform("))
        val searchHost = File("src/main/java/com/muyao/wanzaihyperos/ui/search/SearchMotion.kt").readText()
        assertTrue(searchHost.contains("PredictiveBackHandler(enabled = !imeVisible && predictive)"))
        assertFalse(root.contains("delay(650)"))
        assertTrue(root.contains("!transitionScope.isRunning && transitionScope.relativeDepth == 0f"))
        assertFalse(transitions.contains("NavSwipeEdge.Right"))
        assertTrue(transitions.contains("applyPredictivePageTransform(scope"))
        assertTrue(transitions.contains("reducedMotionBackMotion()"))
        assertTrue(back.contains("predictive && rememberMotion().animationsEnabled"))
        assertTrue(back.contains("BackHandler(enabled = enabled && !tracking"))
        assertTrue(back.contains("PredictiveBackHandler(enabled = enabled && tracking)"))
        assertTrue(back.contains("catch (cancelled: CancellationException)"))
        assertTrue(back.contains("recovery.job = scope.launch"))
        assertTrue(back.contains("publish(0f, edge)"))
        assertTrue(shell.contains("enabled = secondaryStack.lastOrNull() == ShellSecondaryPage.Periods"))
        assertTrue(shell.contains("enabled = secondaryStack.lastOrNull() == ShellSecondaryPage.Reminders"))
        assertTrue(File("src/main/java/com/muyao/wanzaihyperos/ui/main/SettingsMotionPage.kt").readText().contains("rememberSecondaryScene("))
        assertFalse(shell.contains("predictiveBackTransform("))
    }

    @Test fun `embedded pages own local back while scanners and web history do not mask route previews`() {
        fun page(name: String) = File("src/main/java/com/muyao/wanzaihyperos/ui/$name.kt").readText()
        assertTrue(page("main/pages/TimetableSectionPage").contains("rememberLocalReveal("))
        assertFalse(page("main/pages/TimetableSectionPage").contains("predictiveBackTransform({ backProgress }, { backEdge })"))
        listOf("tronclass/CourseDetailPage", "tronclass/TronShellPage", "tronclass/TronResourcesPage").forEach {
            assertTrue(page(it).contains("GlobalPredictiveBack("))
            assertTrue(page(it).contains("predictiveBackTransform({ backProgress }, { backEdge })"))
        }
        assertTrue(page("tronclass/ScannerPage").contains("handleSystemBack = false"))
        assertTrue(page("tronclass/RollcallStationPage").contains("handleSystemBack = false"))
        assertTrue(page("tronclass/QrScannerPage").contains("if (handleSystemBack)"))
        assertTrue(page("tronclass/QrScannerPage").contains("GlobalPredictiveBack("))
        val web = page("web/WebShellPage")
        assertTrue(web.contains("GlobalPredictiveBack(enabled = canGoBack, predictive = false"))
        assertTrue(web.contains("!boundaryStopped && view.canGoBack()"))
        assertTrue(web.contains("publishWebAction { view.goBack() }"))
    }

    @Test fun `feedback row keeps the ball unclipped above its rounded background`() {
        val feedback = File("src/main/java/com/muyao/wanzaihyperos/ui/design/RefreshStatusCapsule.kt").readText()
        val rootLayout = feedback.substringAfter("Layout(").substringBefore("content = {")
        assertFalse(rootLayout.contains(".clip("))
        assertTrue(feedback.contains("Box(Modifier.zIndex(2f)) { ball() }"))
        assertTrue(feedback.contains("Box(Modifier.clip(RoundedCornerShape(24.dp)))"))
        assertTrue(feedback.contains(".background(fill, RoundedCornerShape(24.dp))"))
        assertTrue(feedback.contains("ballOnEnd: Boolean = false"))
    }

    @Test fun `home refresh status stays in the existing glass card shoulder`() {
        val home = TestI18nSource.resolveZhCn(File("src/main/java/com/muyao/wanzaihyperos/ui/main/pages/HomeSectionPage.kt").readText())
        val header = home.substringAfter("internal fun HomeSkyHeader(").substringBefore("internal fun FocusGlassCard(")
        assertFalse(header.contains("showRefreshToast"))
        assertFalse(header.contains("AiBallFeedbackRow"))
        assertFalse(header.contains("feedbackHeight"))
        val card = home.substringAfter("internal fun FocusGlassCard(")
        assertTrue(card.contains("homeObservation?.reading == true -> HomeFeedbackSource.readingTitle(homeSources)"))
        assertTrue(card.contains("failedRefreshVisible -> \"部分信息更新未成功\""))
        assertTrue(card.contains("statusTitle"))
        assertTrue(card.contains("retrievalGlow("))
        assertTrue(card.contains("val fetching = feedbackActive && homeObservation?.reading == true"))
        assertTrue(card.contains("active = fetching,"))
        assertTrue(card.contains("homeFeedbackEnabled && LocalPageActive.current && lifecycleStarted"))
        assertTrue(card.contains("Crossfade("))
        assertFalse(card.contains("AnimatedContent("))
        assertTrue(card.contains(".clipToBounds()"))
    }

    @Test fun `home ball follows a buoyant transform and reports real drag only`() {
        val ball = File("src/main/java/com/muyao/wanzaihyperos/ui/design/ai/AiBall.kt").readText()
        val transform = ball.substringAfter(".graphicsLayer {").substringBefore(".onGloballyPositioned { ballCoordinates")
        assertTrue(transform.contains("if (onMotion != null)"))
        assertFalse(transform.contains("presentation == AiBallPresentation.Home"))
        assertFalse(transform.contains("rotationZ"))
        assertTrue(transform.contains("translationY = currentHeroMotion().liftPx"))
        assertTrue(transform.contains("applyGlassDragScale("))
        assertTrue(transform.contains("pressProgress = if (moving) dragPress.value else 0f"))
        assertTrue(ball.contains("snapshotFlow { currentHeroMotion() }"))
        assertTrue(ball.contains("latestMotionReporter.value?.invoke(Offset.Zero, 0f)"))
        assertTrue(homeSource.contains("val ballMotion = remember { mutableStateOf(HomeHeroMotion.Zero) }"))
        assertTrue(homeSource.contains("val response = ballMotion.value"))
        assertTrue(homeSource.contains("val response = ballMotion?.value ?: HomeHeroMotion.Zero"))
    }
}
