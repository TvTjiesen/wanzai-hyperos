package com.muyao.wanzaihyperos.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.app.AppGraph
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.PortalApp
import com.muyao.wanzaihyperos.data.portal.toUiApp
import com.muyao.wanzaihyperos.net.shortErrorText
import com.muyao.wanzaihyperos.ui.common.PageState
import com.muyao.wanzaihyperos.ui.common.StatePlaceholder
import com.muyao.wanzaihyperos.ui.design.AppCard
import com.muyao.wanzaihyperos.ui.design.InlineRefreshToast
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.pressScaleFeedback
import com.muyao.wanzaihyperos.ui.main.pages.portalSourceBadge
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.data.AppI18n

@Composable
internal fun SearchPage(
    graph: AppGraph,
    onBack: () -> Unit,
    onOpenApp: (PortalApp) -> Unit,
    modifier: Modifier = Modifier,
    requestInputFocus: Boolean = true,
    barMotion: SearchBarMotion? = null,
    onAction: (UnifiedSearchAction) -> Unit = { action ->
        if (action is UnifiedSearchAction.OpenPortalApp) onOpenApp(action.app)
    },
) {
    val colors = MiuixTheme.colorScheme
    val listState = rememberLazyListState()
    var field by remember { mutableStateOf(TextFieldValue()) }
    val query = field.text
    val keyboard = LocalSoftwareKeyboardController.current
    var selectedCategory by remember { mutableStateOf<SearchCategory?>(null) }
    val focusRequester = remember { FocusRequester() }
    var retryTick by remember { mutableIntStateOf(0) }

    val searchState by graph.search.state.collectAsState()
    val catalogState by graph.catalog.state.collectAsState()
    val jwTimetableState by graph.jwTimetable.state.collectAsState()
    val jwCrawling by graph.jwTimetable.isCrawling
    val coursesState by graph.courses.state.collectAsState()
    val todoBoardState by graph.todoBoard.state.collectAsState()
    val broadcastsState by graph.broadcasts.state.collectAsState()
    val messagesState by graph.messages.messages.collectAsState()
    val newsState by graph.news.news.collectAsState()
    val noticesState by graph.notices.state.collectAsState()
    val lecturesState by graph.lectures.state.collectAsState()

    val catalogApps = remember(catalogState) {
        ((catalogState as? ListState.Content)?.items ?: emptyList())
            .flatMap { it.apps }
            .distinctBy { it.id }
            .map { it.toUiApp() }
    }
    val remoteApps = remember(searchState) {
        ((searchState as? ListState.Content)?.items ?: emptyList())
            .map { it.toUiApp() }
    }
    val scheduleSlots = remember(jwTimetableState, jwCrawling) {
        val slots = (jwTimetableState as? ListState.Content)?.items?.firstOrNull()?.slots.orEmpty()
        val verdict = com.muyao.wanzaihyperos.data.schedule.jwVerdictOf(jwTimetableState, jwCrawling, slots.isNotEmpty())
        com.muyao.wanzaihyperos.data.schedule.pickSlots(slots, verdict).slots
    }
    val courses = remember(coursesState) {
        (coursesState as? ListState.Content)?.items.orEmpty()
    }
    val todoBoard = remember(todoBoardState) {
        (todoBoardState as? ListState.Content)?.items?.firstOrNull()
    }
    val broadcasts = remember(broadcastsState) {
        (broadcastsState as? ListState.Content)?.items.orEmpty()
    }
    val messages = remember(messagesState) {
        (messagesState as? ListState.Content)?.items.orEmpty()
    }
    val news = remember(newsState) {
        (newsState as? ListState.Content)?.items.orEmpty()
    }
    val notices = remember(noticesState) {
        (noticesState as? ListState.Content)?.items.orEmpty()
    }
    val lectures = remember(lecturesState) {
        (lecturesState as? ListState.Content)?.items.orEmpty()
    }

    val corpus = remember(
        catalogApps, remoteApps, scheduleSlots, courses, todoBoard,
        broadcasts, messages, news, notices, lectures,
    ) {
        SearchCorpus(
            catalogApps = catalogApps,
            remoteApps = remoteApps,
            scheduleSlots = scheduleSlots,
            courses = courses,
            todoBoard = todoBoard,
            broadcasts = broadcasts,
            messages = messages,
            news = news,
            notices = notices,
            lectures = lectures,
        )
    }

    val localHits = remember(query, selectedCategory, corpus) {
        if (query.isBlank()) emptyList()
        else UnifiedSearchEngine.search(query, corpus, categoryFilter = selectedCategory)
    }

    LaunchedEffect(Unit) {
        if (graph.catalog.state.value !is ListState.Content) {
            graph.fetch { graph.catalog.refresh() }
        }
    }

    LaunchedEffect(query, selectedCategory) { listState.scrollToItem(0) }
    LaunchedEffect(requestInputFocus) {
        if (requestInputFocus) {
            // Glasmio requests focus after the real BasicTextField is attached; doing it in the
            // first composition frame makes Tencent IME report shown while exposing a 1px frame.
            androidx.compose.runtime.withFrameNanos { }
            if (focusRequester.requestFocus()) {
                androidx.compose.runtime.withFrameNanos { }
                keyboard?.show()
            }
        }
    }

    LaunchedEffect(query, graph, retryTick) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            graph.search.clear()
            return@LaunchedEffect
        }
        // Local catalog, courses, todos, and notices respond in 0ms; portal search runs softly as an online supplement.
        delay(260)
        runCatching { graph.search.search(trimmed) }
    }

    val remoteSearching = query.isNotBlank() && searchState is ListState.FirstLoad
    val remoteFailureMessage = when {
        query.isBlank() -> null
        searchState is ListState.Failed -> (searchState as ListState.Failed).error.shortErrorText()
        searchState is ListState.SessionExpired -> AppI18n.s(R.string.i18n_search_0004)
        else -> null
    }

    val background = colors.background
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { alpha = barMotion?.let { searchBackdropAlpha(it.progress()) } ?: 1f }
                .background(background),
        )
        val header = if (barMotion == null) Modifier.statusBarsPadding().padding(top = 8.dp)
            else Modifier.padding(top = barMotion.top)
        Column(Modifier.fillMaxSize().then(header).imePadding().navigationBarsPadding()) {
            SearchToolbar(field, { field = it }, focusRequester, onBack, barMotion)
            if (!remoteSearching || localHits.isNotEmpty()) {
                InlineRefreshToast(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).graphicsLayer {
                        alpha = barMotion?.let { searchResultsReveal(it.progress()) } ?: 1f
                    },
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val reveal = barMotion?.let { searchResultsReveal(it.progress()) } ?: 1f
                    alpha = reveal
                    translationY = (1f - reveal) * 12.dp.toPx()
                },
                state = listState,
                contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
            ) {
                item(key = "search-categories") {
                    CategoryFilterBar(
                        selected = selectedCategory,
                        onSelect = { selectedCategory = it },
                    )
                }
                if (query.isBlank()) {
                    item(key = "search-hints") {
                        HintChips(onPick = { field = TextFieldValue(it, TextRange(it.length)) })
                    }
                    if (selectedCategory == null || selectedCategory == SearchCategory.FEATURE) {
                        item(key = "quick-shortcuts-head") {
                            SectionHead(title = AppI18n.s(R.string.i18n_search_0005), count = 4)
                        }
                        item(key = "quick-shortcuts-row") {
                            QuickShortcutGrid(onAction = onAction)
                        }
                    }
                    if (selectedCategory == null || selectedCategory == SearchCategory.APP) {
                        catalogItems(apps = catalogApps, onOpenApp = onOpenApp)
                    }
                } else if (localHits.isEmpty() && remoteSearching) {
                    item(key = "searching-note") {
                        Text(
                            text = AppI18n.s(R.string.i18n_search_0006),
                            fontSize = Type.caption,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        )
                    }
                } else if (localHits.isEmpty() && remoteFailureMessage != null) {
                    item(key = "search-failed") {
                        StatePlaceholder(
                            state = PageState.Error,
                            detail = remoteFailureMessage,
                            onRetry = { retryTick++ },
                        )
                    }
                } else if (localHits.isEmpty()) {
                    item(key = "search-empty") {
                        StatePlaceholder(
                            state = PageState.Empty,
                            detail = AppI18n.f(R.string.i18n_search_0007, query),
                        )
                    }
                } else {
                    val grouped = localHits.groupBy { it.category }
                    SearchCategory.entries.forEach { category ->
                        val groupHits = grouped[category].orEmpty()
                        if (groupHits.isNotEmpty()) {
                            item(key = "group-head-${category.name}") {
                                SectionHead(title = category.label, count = groupHits.size)
                            }
                            items(groupHits, key = { it.id }) { hit ->
                                UnifiedHitRow(hit = hit, onClick = { onAction(hit.action) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterBar(
    selected: SearchCategory?,
    onSelect: (SearchCategory?) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val options: List<Pair<SearchCategory?, String>> = listOf(null to AppI18n.s(R.string.i18n_search_0008)) +
            SearchCategory.entries.map { it to it.label }
        options.forEach { (category, label) ->
            val active = selected == category
            Box(
                modifier = Modifier
                    .clip(shape)
                    .pressScaleFeedback()
                    .background(if (active) colors.primary.copy(alpha = 0.14f) else colors.onBackground.copy(alpha = 0.045f))
                    .border(
                        width = 1.dp,
                        color = if (active) colors.primary.copy(alpha = 0.45f) else colors.dividerLine,
                        shape = shape,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = AppI18n.f(R.string.i18n_search_0009, label),
                    ) { onSelect(category) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = label,
                    fontSize = Type.caption,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) colors.primary else colors.onSurfaceVariantSummary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HintChips(onPick: (String) -> Unit) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf(AppI18n.s(R.string.i18n_data_0063), AppI18n.s(R.string.i18n_demo_0023), AppI18n.s(R.string.i18n_search_0010), AppI18n.s(R.string.i18n_search_0011), AppI18n.s(R.string.i18n_demo_0025), AppI18n.s(R.string.i18n_data_0061), AppI18n.s(R.string.i18n_search_0012), "sjjg").forEach { hint ->
            Text(
                text = hint,
                fontSize = Type.caption,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                modifier = Modifier
                    .clip(shape)
                    .pressScaleFeedback()
                    .border(1.dp, colors.dividerLine, shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = AppI18n.f(R.string.i18n_search_0013, hint),
                    ) { onPick(hint) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun QuickShortcutGrid(onAction: (UnifiedSearchAction) -> Unit) {
    val colors = MiuixTheme.colorScheme
    val shortcuts = remember {
        listOf(
            AppI18n.s(R.string.i18n_search_0014) to UnifiedSearchAction.OpenTab(1),
            AppI18n.s(R.string.i18n_search_0015) to UnifiedSearchAction.OpenRoute(com.muyao.wanzaihyperos.nav.Route.TodoBoard),
            AppI18n.s(R.string.i18n_main_0194) to UnifiedSearchAction.OpenRoute(com.muyao.wanzaihyperos.nav.Route.Rollcall()),
            AppI18n.s(R.string.i18n_search_0016) to UnifiedSearchAction.OpenShellOverlay("appearance"),
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        shortcuts.forEach { (label, action) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .pressScaleFeedback()
                    .background(colors.onBackground.copy(alpha = 0.05f))
                    .border(1.dp, colors.dividerLine, RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = label,
                    ) { onAction(action) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = Type.caption,
                    fontWeight = FontWeight.Medium,
                    color = colors.onBackground,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SectionHead(title: String, count: Int) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = Type.body,
            fontWeight = Type.weightTitle,
            color = colors.onBackground,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = AppI18n.f(R.string.i18n_search_0017, count),
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = Type.tabular),
            fontSize = Type.caption,
            color = colors.onSurfaceVariantSummary,
        )
    }
}

private fun LazyListScope.catalogItems(
    apps: List<PortalApp>,
    onOpenApp: (PortalApp) -> Unit,
    title: String = AppI18n.s(R.string.i18n_search_0018),
) {
    item(key = "catalog-head-$title") { SectionHead(title = title, count = apps.size) }
    items(apps, key = { it.id }) { app ->
        SearchRow(app = app, onClick = { onOpenApp(app) })
    }
}

@Composable
private fun SearchRow(app: PortalApp, onClick: () -> Unit) {
    UnifiedHitRow(
        hit = UnifiedSearchHit(
            id = "catalog:${app.id}",
            category = SearchCategory.APP,
            title = app.name,
            subtitle = portalSourceBadge(app),
            badge = app.system.label,
            score = 0,
            action = UnifiedSearchAction.OpenPortalApp(app),
        ),
        onClick = onClick,
        subtitleOverride = portalSourceBadge(app),
    )
}

@Composable
private fun UnifiedHitRow(
    hit: UnifiedSearchHit,
    onClick: () -> Unit,
    subtitleOverride: String? = null,
) {
    val colors = MiuixTheme.colorScheme
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .pressScaleFeedback()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hit.title,
                    fontSize = Type.body,
                    fontWeight = Type.weightBody,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitleOverride ?: "${hit.badge} · ${hit.subtitle}",
                    fontSize = Type.micro,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_board_chev),
                contentDescription = null,
                tint = colors.onSurfaceVariantSummary.copy(alpha = 0.7f),
                modifier = Modifier.size(9.dp),
            )
        }
    }
}
