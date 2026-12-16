package com.muyao.wanzaihyperos.ui.main.pages

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import io.github.neoruaa.glasmio.glass.render.LocalBackdropLuminanceSamplingEnabled
import com.muyao.wanzaihyperos.app.AppGraph
import com.muyao.wanzaihyperos.data.AppearanceSettings
import com.muyao.wanzaihyperos.data.HomeLayoutOrder
import com.muyao.wanzaihyperos.data.HomeQuickActionCatalog
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.components.WanzaiSegmentedControl
import com.muyao.wanzaihyperos.ui.components.WanzaiPaperPrimaryButton
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton
import com.muyao.wanzaihyperos.ui.design.GlobalPredictiveBack
import com.muyao.wanzaihyperos.ui.design.LocalThemeCustomization
import com.muyao.wanzaihyperos.ui.design.PillSwitch
import com.muyao.wanzaihyperos.ui.design.SecondaryScaffold
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.predictiveBackTransform
import com.muyao.wanzaihyperos.ui.design.rememberHaptics
import com.muyao.wanzaihyperos.ui.design.rememberHapticsEnabled
import com.muyao.wanzaihyperos.ui.design.rememberScrollProgress
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.runtime.SideEffect
import com.muyao.wanzaihyperos.ui.home.HomeLayoutDragState
import com.muyao.wanzaihyperos.ui.home.HomeLayoutDragTelemetry
import com.muyao.wanzaihyperos.ui.home.HomeLayoutEditing
import com.muyao.wanzaihyperos.ui.main.pages.redesign.SettingsGroupTitle
import io.github.neoruaa.glasmio.core.GlassColors
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTypography
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.glasmioGroupedListSeparator
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

private val GlassColors.onSurface: Color
    get() = content

private val GlassColors.onSurfaceVariantSummary: Color
    get() = secondaryContent

private val GlassColors.secondaryGroupedBackground: Color
    get() = groupedBackground

private val legacySectionModules = setOf("todos", "rollcall", "szty")

@kotlinx.serialization.Serializable
internal data class HomeLayoutDraft(
    val draft: AppearanceSettings,
    val undo: AppearanceSettings? = null,
    val preDrag: AppearanceSettings? = null,
) {
    fun checkpoint(): HomeLayoutDraft = preDrag?.let { copy(draft = it, preDrag = null) } ?: this

    fun finishDrag(cancelled: Boolean): HomeLayoutDraft {
        val start = preDrag ?: return this
        return if (cancelled) checkpoint() else copy(undo = if (draft != start) start else undo, preDrag = null)
    }
}

private val homeLayoutDraftSaver = Saver<HomeLayoutDraft, String>(
    save = { Json.encodeToString(it.checkpoint()) },
    restore = { Json.decodeFromString<HomeLayoutDraft>(it).checkpoint() },
)

private fun AppearanceSettings.isHomeLayoutSectionPlaced(id: String): Boolean =
    id in HomeLayoutOrder.defaults && id !in hiddenHomeSections && (id !in legacySectionModules || id in modules)

// The timeline can additionally be absent at runtime when there is no content.
internal fun AppearanceSettings.isHomeLayoutSectionVisible(id: String): Boolean =
    isHomeLayoutSectionPlaced(id) && (id != "timeline" || "courses" in modules)

internal fun AppearanceSettings.toggleHomeLayoutSection(id: String): AppearanceSettings = when {
    id !in HomeLayoutOrder.defaults -> this
    isHomeLayoutSectionVisible(id) -> copy(hiddenHomeSections = hiddenHomeSections + id)
    else -> copy(
        hiddenHomeSections = hiddenHomeSections - id,
        modules = when (id) {
            in legacySectionModules -> modules + id
            "timeline" -> modules + "courses"
            else -> modules
        },
    )
}

internal fun AppearanceSettings.moveHomeLayoutSection(id: String, delta: Int): AppearanceSettings {
    val order = HomeLayoutOrder.normalize(homeOrder)
    val from = order.indexOf(id)
    if (from < 0 || delta !in listOf(-1, 1)) return this
    val target = order.getOrNull(from + delta) ?: return this
    return copy(homeOrder = HomeLayoutOrder.move(order, id, target))
}

internal fun AppearanceSettings.toggleHomeQuickAction(id: String): AppearanceSettings {
    if (id !in HomeQuickActionCatalog.ids) return this
    val selected = HomeQuickActionCatalog.normalize(customization.homeQuickActions)
    val next = when {
        id in selected && selected.size > 1 -> selected - id
        id !in selected && selected.size < 8 -> selected + id
        else -> return this
    }
    return copy(customization = customization.copy(homeQuickActions = next))
}

/** Applying this editor must not replace wallpaper/theme settings changed elsewhere. */
internal fun AppearanceSettings.applyHomeLayoutDraft(draft: AppearanceSettings): AppearanceSettings = copy(
    homeOrder = draft.homeOrder,
    hiddenHomeSections = draft.hiddenHomeSections,
    modules = draft.modules,
    appsCollapsed = draft.appsCollapsed,
    density = draft.density,
    customization = customization.copy(
        homeTitle = draft.customization.homeTitle,
        cardOpacity = draft.customization.cardOpacity,
        displayScale = draft.customization.displayScale,
        textScale = draft.customization.textScale,
        homeQuickActions = draft.customization.homeQuickActions,
    ),
)

@Composable
internal fun HomeLayoutPage(
    graph: AppGraph,
    onClose: () -> Unit,
    onPredictiveClose: () -> Unit = onClose,
    enterSettled: Boolean = true,
) {
    var editor by rememberSaveable(stateSaver = homeLayoutDraftSaver) {
        mutableStateOf(HomeLayoutDraft(UiPrefs.appearanceSnapshot().validated()))
    }
    val startingAppearance = remember { UiPrefs.appearanceSnapshot().validated() }
    val draft = editor.draft
    SideEffect {
        if (HomeLayoutDragTelemetry.listener != null) {
            HomeLayoutDragTelemetry.emit("draft", "home", order = draft.homeOrder)
        }
    }
    val hasChanges = draft != startingAppearance
    val visibleCount = HomeLayoutOrder.defaults.count { draft.isHomeLayoutSectionVisible(it) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val dragState = remember { HomeLayoutDragState() }
    val dragging = dragState.id != null
    val canvasList = rememberLazyListState()
    val settingsList = rememberLazyListState()
    val canvasProgress by rememberScrollProgress(canvasList)
    val settingsProgress by rememberScrollProgress(settingsList)
    val haptics = rememberHaptics(enabled = rememberHapticsEnabled(LocalContext.current))
    var backProgress by remember { mutableStateOf(0f) }
    var backEdge by remember { mutableStateOf(0) }

    fun update(next: AppearanceSettings): Boolean {
        if (closing || dragState.id != null || next == editor.draft) return false
        editor = HomeLayoutDraft(draft = next, undo = editor.draft)
        return true
    }

    fun cancel() {
        if (closing) return
        closing = true
        onClose()
    }

    fun done() {
        if (closing || dragState.id != null) return
        closing = true
        UiPrefs.applyAppearance(UiPrefs.appearanceSnapshot().applyHomeLayoutDraft(editor.draft))
        onClose()
    }

    BackHandler(enabled = dragging) { }
    GlobalPredictiveBack(
        enabled = !dragging && !closing,
        completeToTwo = true,
        onProgress = { progress, edge -> if (!closing) { backProgress = progress; backEdge = edge } },
        onBack = {
            if (!closing) {
                closing = true
                onPredictiveClose()
            }
        },
    )
    SecondaryScaffold(
        title = AppI18n.s(R.string.i18n_main_0036),
        subtitle = if (hasChanges) AppI18n.f(R.string.i18n_main_0133, visibleCount, HomeLayoutOrder.defaults.size)
        else AppI18n.f(R.string.i18n_main_0134, visibleCount, HomeLayoutOrder.defaults.size),
        onBack = ::cancel,
        modifier = Modifier.fillMaxSize().predictiveBackTransform({ backProgress }, { backEdge }),
        scrollProgress = if (settingsOpen) settingsProgress else canvasProgress,
        topBarScrim = !settingsOpen,
        extraActions = {
            ToolbarText(AppI18n.s(R.string.i18n_main_0135), enabled = editor.undo != null && !dragging && !closing) {
                editor.undo?.let { previous -> editor = HomeLayoutDraft(previous) }
            }
            Spacer(Modifier.width(4.dp))
            WanzaiPaperPrimaryButton(
                text = AppI18n.s(R.string.i18n_main_0034), onClick = ::done, enabled = !closing && !dragging,
                modifier = Modifier.sizeIn(minWidth = 56.dp, minHeight = 48.dp),
            )
        },
    ) { padding ->
        val editing = HomeLayoutEditing(
            settings = draft,
            listState = canvasList,
            dragState = dragState,
            onMove = { from, to ->
                if (!closing) {
                    val next = editor.draft.copy(homeOrder = HomeLayoutOrder.move(editor.draft.homeOrder, from, to))
                    HomeLayoutDragTelemetry.emit("onMove", from, dragState.pointerY, dragState.direction, to, next.homeOrder)
                    if (dragState.id != null) editor = editor.copy(draft = next) else update(next)
                }
            },
            onToggle = { id -> update(editor.draft.toggleHomeLayoutSection(id)) },
            onDragStart = { editor = editor.copy(preDrag = editor.draft) },
            onDragEnd = { cancelled -> editor = editor.finishDrag(cancelled) },
            topInset = padding.calculateTopPadding() + 8.dp,
            bottomInset = padding.calculateBottomPadding() + 92.dp,
        )
        Box(Modifier.fillMaxSize()) {
            if (!settingsOpen) {
                val inheritedDensity = LocalDensity.current
                val inheritedCustomization = LocalThemeCustomization.current
                val previewDensity = Density(
                    inheritedDensity.density * draft.customization.displayScale / inheritedCustomization.displayScale,
                    inheritedDensity.fontScale * draft.customization.textScale / inheritedCustomization.textScale,
                )
                Box(Modifier.fillMaxSize().clipToBounds()) {
                    if (!enterSettled) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawRect(com.muyao.wanzaihyperos.ui.design.BackgroundPreset.of(draft.background).paper(draft.theme.equals("Dark", true)))
                        }
                        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(AppI18n.s(R.string.i18n_main_0136), color = GlasmioTheme.colors.secondaryContent)
                            Text(AppI18n.s(R.string.i18n_main_0137), color = GlasmioTheme.colors.secondaryContent, style = IosTypography.caption1)
                        }
                    } else {
                        CompositionLocalProvider(
                            LocalThemeCustomization provides draft.customization,
                            LocalDensity provides previewDensity,
                            LocalBackdropLuminanceSamplingEnabled provides false,
                        ) {
                            HomeSectionPage(
                                graph = graph,
                                onOpenJw = {}, onOpenTimetable = {}, onOpenTodos = {}, onOpenMessages = {},
                                onOpenRollcall = {}, onOpenAppearance = {}, onOpenSzty = {},
                                modifier = Modifier.fillMaxSize(),
                                layoutEditing = editing,
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    state = settingsList,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = padding.calculateTopPadding() + 12.dp,
                        bottom = padding.calculateBottomPadding() + 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    item(key = "overview") {
                        SettingsGroupTitle(AppI18n.s(R.string.i18n_main_0138))
                        GlasmioGroupedList(Modifier.fillMaxWidth()) {
                            Column {
                                Row(
                                    Modifier.fillMaxWidth()
                                        .glasmioGroupedListSeparator(GlasmioTheme.colors.separator, horizontalInset = 16.dp)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(AppI18n.s(R.string.i18n_main_0139), style = IosTypography.headline, color = GlasmioTheme.colors.content)
                                    Text(
                                        AppI18n.f(R.string.i18n_main_0140, visibleCount, HomeLayoutOrder.defaults.size),
                                        style = IosTypography.caption1,
                                        color = GlasmioTheme.colors.secondaryContent,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val nonDefaultLayout = HomeLayoutOrder.normalize(draft.homeOrder) != HomeLayoutOrder.defaults || draft.hiddenHomeSections.isNotEmpty()
                                    if (nonDefaultLayout) {
                                        WanzaiTextButton(AppI18n.s(R.string.i18n_main_0141), enabled = !dragging && !closing, onClick = {
                                            update(draft.copy(homeOrder = HomeLayoutOrder.defaults, hiddenHomeSections = emptySet()))
                                        })
                                    }
                                }
                                Column(
                                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    HomeLayoutOrder.normalize(draft.homeOrder).chunked(2).forEachIndexed { rowIndex, row ->
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            row.forEachIndexed { columnIndex, id ->
                                                val position = rowIndex * 2 + columnIndex
                                                val isVisible = draft.isHomeLayoutSectionVisible(id)
                                                Row(
                                                    Modifier.weight(1f)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(
                                                            if (isVisible) GlasmioTheme.colors.accent.copy(alpha = 0.08f)
                                                            else GlasmioTheme.colors.secondaryGroupedBackground.copy(alpha = 0.75f),
                                                        )
                                                        .clickable(enabled = !dragging && !closing, role = Role.Button) {
                                                            update(draft.toggleHomeLayoutSection(id))
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Text(
                                                        "0${position + 1}",
                                                        style = IosTypography.caption2,
                                                        color = if (isVisible) GlasmioTheme.colors.accent else GlasmioTheme.colors.tertiaryContent,
                                                    )
                                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            com.muyao.wanzaihyperos.ui.home.homeSectionLabel(id),
                                                            style = IosTypography.subheadline,
                                                            color = GlasmioTheme.colors.content,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            if (isVisible) AppI18n.s(R.string.i18n_auth_0011) else AppI18n.s(R.string.i18n_home_0008),
                                                            style = IosTypography.caption2,
                                                            color = if (isVisible) GlasmioTheme.colors.secondaryContent else GlasmioTheme.colors.tertiaryContent,
                                                        )
                                                    }
                                                }
                                            }
                                            if (row.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "quick-actions") {
                        SettingsGroupTitle(AppI18n.s(R.string.i18n_main_0142))
                        val selectedActions = HomeQuickActionCatalog.normalize(draft.customization.homeQuickActions)
                        GlasmioGroupedList(Modifier.fillMaxWidth()) {
                            Column {
                                Row(
                                    Modifier.fillMaxWidth()
                                        .glasmioGroupedListSeparator(GlasmioTheme.colors.separator, horizontalInset = 16.dp)
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(AppI18n.f(R.string.i18n_main_0143, selectedActions.size), style = IosTypography.subheadline,
                                        color = GlasmioTheme.colors.content, modifier = Modifier.weight(1f))
                                    if (selectedActions != HomeQuickActionCatalog.defaults) {
                                        WanzaiTextButton(AppI18n.s(R.string.i18n_main_0085), enabled = !dragging && !closing, onClick = {
                                            update(draft.copy(customization = draft.customization.copy(homeQuickActions = HomeQuickActionCatalog.defaults)))
                                        })
                                    }
                                }
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HomeQuickActionCatalog.items.chunked(2).forEach { row ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            row.forEach { action ->
                                                val index = selectedActions.indexOf(action.id)
                                                val selected = index >= 0
                                                val colors = GlasmioTheme.colors
                                                Column(
                                                    Modifier.weight(1f)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(if (selected) colors.accent.copy(alpha = 0.10f) else colors.groupedBackground)
                                                        .border(1.dp, if (selected) colors.accent.copy(alpha = 0.45f) else colors.separator.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                                        .toggleable(value = selected, enabled = !dragging && !closing, role = Role.Checkbox) {
                                                            if (!update(draft.toggleHomeQuickAction(action.id))) haptics.tick()
                                                        }
                                                        .semantics { stateDescription = if (selected) AppI18n.f(R.string.i18n_main_0144, index + 1) else AppI18n.s(R.string.i18n_main_0145) }
                                                        .padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                        Text(action.label, style = IosTypography.subheadline, color = if (selected) colors.accent else colors.content,
                                                            modifier = Modifier.weight(1f), maxLines = 1, softWrap = false)
                                                        if (selected) {
                                                            Text("0${index + 1}", style = IosTypography.caption1, color = colors.accent,
                                                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(colors.accent.copy(alpha = 0.12f))
                                                                    .padding(horizontal = 5.dp, vertical = 3.dp))
                                                        }
                                                    }
                                                    Text(action.description, style = IosTypography.caption1, color = colors.secondaryContent)
                                                    Text(action.badge, style = IosTypography.caption2, color = if (selected) colors.accent else colors.tertiaryContent)
                                                }
                                            }
                                        }
                                    }
                                    Text(AppI18n.s(R.string.i18n_main_0146),
                                        fontSize = Type.summary, color = GlasmioTheme.colors.secondaryContent)
                                }
                            }
                        }
                    }

                    item(key = "title-density") {
                        SettingsGroupTitle(AppI18n.s(R.string.i18n_main_0147))
                        GlasmioGroupedList(Modifier.fillMaxWidth()) {
                            Column {
                                Row(
                                    Modifier.fillMaxWidth()
                                        .glasmioGroupedListSeparator(GlasmioTheme.colors.separator, horizontalInset = 16.dp)
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(AppI18n.s(R.string.i18n_main_0148), style = IosTypography.body, color = GlasmioTheme.colors.content)
                                    BasicTextField(
                                        value = draft.customization.homeTitle,
                                        onValueChange = { input ->
                                            val filtered = input.filterNot(Char::isISOControl).take(24)
                                            update(draft.copy(customization = draft.customization.copy(homeTitle = filtered)))
                                        },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        textStyle = IosTypography.body.copy(color = GlasmioTheme.colors.content),
                                        cursorBrush = SolidColor(GlasmioTheme.colors.accent),
                                        decorationBox = { innerTextField ->
                                            Box {
                                                if (draft.customization.homeTitle.isEmpty()) {
                                                    Text(AppI18n.s(R.string.i18n_main_0149), style = IosTypography.body, color = GlasmioTheme.colors.tertiaryContent)
                                                }
                                                innerTextField()
                                            }
                                        },
                                    )
                                    if (draft.customization.homeTitle.isNotEmpty()) {
                                        WanzaiTextButton(AppI18n.s(R.string.i18n_ui_0013), enabled = !dragging && !closing, onClick = {
                                            update(draft.copy(customization = draft.customization.copy(homeTitle = "")))
                                        })
                                    }
                                }
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(AppI18n.s(R.string.i18n_main_0150), style = IosTypography.body, color = GlasmioTheme.colors.content)
                                        Text(AppI18n.s(R.string.i18n_main_0151), style = IosTypography.caption1, color = GlasmioTheme.colors.secondaryContent)
                                    }
                                    WanzaiSegmentedControl(
                                        items = listOf("comfortable" to AppI18n.s(R.string.i18n_data_0057), "compact" to AppI18n.s(R.string.i18n_data_0056)),
                                        selected = draft.density,
                                        onSelected = { update(draft.copy(density = it)) },
                                        enabled = !dragging && !closing,
                                        modifier = Modifier.width(148.dp),
                                        height = 44.dp,
                                    )
                                }
                            }
                        }
                    }

                    item(key = "appearance-scale") {
                        SettingsGroupTitle(AppI18n.s(R.string.i18n_main_0152))
                        GlasmioGroupedList(Modifier.fillMaxWidth()) {
                            Column {
                                LayoutSlider(
                                    AppI18n.s(R.string.i18n_main_0153),
                                    draft.customization.cardOpacity - 30,
                                    70,
                                    "${draft.customization.cardOpacity}%",
                                    Modifier.glasmioGroupedListSeparator(GlasmioTheme.colors.separator, horizontalInset = 16.dp),
                                ) { value ->
                                    update(draft.copy(customization = draft.customization.copy(cardOpacity = value + 30)))
                                }
                                LayoutSlider(
                                    AppI18n.s(R.string.i18n_main_0154),
                                    draft.customization.displayScale - 85,
                                    30,
                                    "${draft.customization.displayScale}%",
                                    Modifier.glasmioGroupedListSeparator(GlasmioTheme.colors.separator, horizontalInset = 16.dp),
                                ) { value ->
                                    update(draft.copy(customization = draft.customization.copy(displayScale = value + 85)))
                                }
                                LayoutSlider(
                                    AppI18n.s(R.string.i18n_main_0155),
                                    draft.customization.textScale - 85,
                                    45,
                                    "${draft.customization.textScale}%",
                                ) { value ->
                                    update(draft.copy(customization = draft.customization.copy(textScale = value + 85)))
                                }
                            }
                        }
                    }

                }
            }

            Box(
                Modifier.align(Alignment.BottomCenter)
                    .padding(start = 24.dp, end = 24.dp, bottom = padding.calculateBottomPadding() + 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                WanzaiSegmentedControl(
                    items = listOf(false to AppI18n.s(R.string.i18n_main_0156), true to AppI18n.s(R.string.i18n_main_0157)),
                    selected = settingsOpen,
                    onSelected = { settingsOpen = it },
                    enabled = !dragging && !closing,
                    modifier = Modifier.width(300.dp),
                    height = 48.dp,
                )
            }
        }
    }
}

@Composable
private fun ToolbarText(text: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = GlasmioTheme.colors
    Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = IosTypography.subheadline,
            maxLines = 1,
            color = if (enabled) colors.onSurface else colors.onSurfaceVariantSummary.copy(alpha = .38f),
        )
    }
}

@Composable
private fun LayoutSlider(
    title: String,
    value: Int,
    maximum: Int,
    valueLabel: String,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = IosTypography.body, color = GlasmioTheme.colors.content, modifier = Modifier.weight(1f))
            Text(valueLabel, style = IosTypography.caption1, color = GlasmioTheme.colors.secondaryContent)
        }
        ValueSlider(value, maximum, onChange = onChange)
    }
}
