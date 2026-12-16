package com.muyao.wanzaihyperos.ui.tronclass

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.muyao.wanzaihyperos.data.*
import com.muyao.wanzaihyperos.data.tronclass.*
import com.muyao.wanzaihyperos.ui.design.*
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

@Composable
fun TronResourcesPage(
    repository: TronResourcesRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val repositoryState by repository.state.collectAsState()
    val query by repository.query.collectAsState()
    val scope = rememberCoroutineScope()
    var path by remember(repository) { mutableStateOf(listOf(0 to AppI18n.s(R.string.i18n_net_0052))) }
    var confirmedPath by remember(repository) { mutableStateOf(listOf(0 to AppI18n.s(R.string.i18n_net_0052))) }
    var draft by remember(repository) { mutableStateOf("") }
    var selected by remember(repository) { mutableStateOf<TronResource?>(null) }
    val state = if (query.folderId == path.last().first) repositoryState else ListState.FirstLoad
    val list = rememberLazyListState()
    val progress by rememberScrollProgress(list)
    LaunchedEffect(repository) { repository.open(TronResourcesQuery()) }
    LaunchedEffect(query.folderId) {
        if (query.folderId == 0 && path.last().first != 0) {
            path = listOf(0 to AppI18n.s(R.string.i18n_net_0052)); confirmedPath = path; selected = null
        }
    }
    LaunchedEffect(query, state, path) {
        if (query.folderId == path.last().first && state.hasSettled) confirmedPath = path
        if (state.hasSettled && state.items.none { it.id == selected?.id }) selected = null
    }
    val directorySubtitle = if (path == confirmedPath || state.hasSettled) path.joinToString(" / ") { it.second }
    else confirmedPath.joinToString(" / ") { it.second } + when (state) {
        is ListState.Failed, ListState.SessionExpired -> AppI18n.f(R.string.i18n_tron_0305, path.last().second)
        else -> AppI18n.f(R.string.i18n_tron_0306, path.last().second)
    }
    fun navigate(next: List<Pair<Int, String>>) {
        path = next; draft = ""; selected = null
        scope.launch { repository.open(TronResourcesQuery(next.last().first)) }
    }
    val back: () -> Unit = {
        when {
            selected != null -> selected = null
            query.keyword.isNotBlank() -> {
                draft = ""; scope.launch { repository.open(query.copy(keyword = "")) }
            }
            path.size > 1 -> navigate(path.dropLast(1))
            else -> onBack()
        }
    }
    var backProgress by remember { mutableStateOf(0f) }
    var backEdge by remember { mutableIntStateOf(0) }
    // Metadata and search are inline states; dismiss them before leaving a folder.
    BackHandler(enabled = selected != null || query.keyword.isNotBlank(), onBack = back)
    GlobalPredictiveBack(
        enabled = selected == null && query.keyword.isBlank() && path.size > 1,
        onProgress = { progress, edge -> backProgress = progress; backEdge = edge },
        onBack = back,
    )
    SecondaryScaffold(
        title = AppI18n.s(R.string.i18n_net_0052), subtitle = directorySubtitle, onBack = back,
        modifier = modifier.predictiveBackTransform({ backProgress }, { backEdge }),
        onRefresh = { scope.launch { repository.refresh() } }, scrollProgress = progress,
    ) { padding ->
        AppList(
            modifier = Modifier.fillMaxSize(),
            state = list,
            topInset = padding.calculateTopPadding(),
            bottomInset = padding.calculateBottomPadding(),
        ) {
            item {
                TextField(value = draft, onValueChange = { draft = it }, label = AppI18n.s(R.string.i18n_tron_0307), modifier = Modifier.fillMaxWidth())
            }
            item {
                ActionRow(AppI18n.s(R.string.i18n_tron_0308), AppI18n.s(R.string.action_search), onClick = {
                    selected = null
                    scope.launch { repository.open(TronResourcesQuery(path.last().first, draft.trim())) }
                })
            }
            if (path.size > 1) {
                item { ActionRow(AppI18n.s(R.string.i18n_tron_0309), AppI18n.s(R.string.action_back), onClick = { navigate(path.dropLast(1)) }) }
                item { ActionRow(AppI18n.s(R.string.i18n_tron_0310), AppI18n.s(R.string.i18n_tron_0311), onClick = { navigate(path.take(1)) }) }
            }
            item { TronReadStatus(state, if (query.keyword.isBlank()) AppI18n.s(R.string.i18n_tron_0312) else AppI18n.s(R.string.i18n_tron_0313)) }
            if (state is ListState.Failed || state is ListState.SessionExpired) {
                item { ActionRow(AppI18n.s(R.string.i18n_tron_0314), AppI18n.s(R.string.action_retry), onClick = { scope.launch { repository.refresh() } }) }
            }
            selected?.let { resource ->
                item(key = "resource-metadata") {
                    AppCard {
                        Column(Modifier.padding(Dims.cardPadding)) {
                            Text(resource.name, style = MiuixTheme.textStyles.body1)
                            HintText(AppI18n.f(R.string.i18n_tron_0315, resource.type))
                            resource.size?.let { HintText(AppI18n.f(R.string.i18n_tron_0316, it)) }
                            if (resource.createdAt.isNotBlank()) HintText(AppI18n.f(R.string.i18n_tron_0317, resource.createdAt))
                        }
                    }
                }
                item { ActionRow(AppI18n.s(R.string.i18n_tron_0318), AppI18n.s(R.string.i18n_home_0046), onClick = { selected = null }) }
            }
            items(state.items, key = { it.id }) { resource ->
                ActionRow(
                    title = resource.name, action = if (resource.folder) AppI18n.s(R.string.i18n_main_0196) else AppI18n.s(R.string.i18n_tron_0319),
                    subtitle = if (resource.folder) AppI18n.s(R.string.i18n_tron_0320) else listOf(resource.type, resource.createdAt).filter { it.isNotBlank() }.joinToString(" · "),
                    onClick = {
                        if (resource.folder) navigate(path + (resource.id to resource.name)) else selected = resource
                    },
                )
            }
            if (state is ListState.Content && state.metaOrNull?.hasMore == true) {
                item {
                    ActionRow(
                        AppI18n.s(R.string.i18n_tron_0321), if (state.metaOrNull?.loadingMore == true) AppI18n.s(R.string.i18n_tron_0300) else AppI18n.s(R.string.i18n_tron_0322),
                        onClick = { scope.launch { repository.loadMore() } },
                    )
                }
            }
        }
    }
}
