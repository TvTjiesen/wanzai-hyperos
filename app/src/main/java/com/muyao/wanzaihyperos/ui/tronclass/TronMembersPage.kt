package com.muyao.wanzaihyperos.ui.tronclass

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.muyao.wanzaihyperos.data.*
import com.muyao.wanzaihyperos.data.tronclass.*
import com.muyao.wanzaihyperos.net.HzcuException
import com.muyao.wanzaihyperos.ui.design.*
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

@Composable
fun TronMembersPage(
    repository: TronMembersRepository,
    course: TronCourse,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val repositoryState by repository.state.collectAsState()
    val currentCourse by repository.course.collectAsState()
    val state = if (currentCourse?.id == course.id) repositoryState else ListState.FirstLoad
    val scope = rememberCoroutineScope()
    var search by remember(course.id) { mutableStateOf("") }
    val list = rememberLazyListState()
    val progress by rememberScrollProgress(list)
    LaunchedEffect(repository, course.id) { repository.open(course) }
    val rows = state.items.filter { member ->
        search.isBlank() || listOf(member.name, member.userNo, member.department, member.klass).any { it.contains(search.trim(), ignoreCase = true) }
    }
    SecondaryScaffold(
        title = AppI18n.s(R.string.i18n_net_0051), subtitle = course.name, onBack = onBack, modifier = modifier,
        onRefresh = { scope.launch { repository.refresh() } }, scrollProgress = progress,
    ) { padding ->
        AppList(
            modifier = Modifier.fillMaxSize(),
            state = list,
            topInset = padding.calculateTopPadding(),
            bottomInset = padding.calculateBottomPadding(),
        ) {
            item {
                TextField(value = search, onValueChange = { search = it }, label = AppI18n.s(R.string.i18n_tron_0295), modifier = Modifier.fillMaxWidth())
            }
            item { TronReadStatus(state, AppI18n.s(R.string.i18n_tron_0296)) }
            if (state is ListState.Failed || state is ListState.SessionExpired) {
                item { ActionRow(AppI18n.s(R.string.i18n_tron_0297), AppI18n.s(R.string.action_retry), onClick = { scope.launch { repository.refresh() } }) }
            }
            if (state is ListState.Content && rows.isEmpty()) item { HintText(AppI18n.s(R.string.i18n_tron_0298)) }
            items(rows, key = { it.enrollmentId }) { member ->
                AppCard {
                    Column(Modifier.padding(Dims.cardPadding)) {
                        Text(member.name, style = MiuixTheme.textStyles.body1)
                        val roles = member.roles.map { role ->
                            when (role) {
                                "student" -> AppI18n.s(R.string.i18n_demo_0320)
                                "instructor", "teacher" -> AppI18n.s(R.string.i18n_demo_0319)
                                "assistant", "teaching_assistant" -> AppI18n.s(R.string.i18n_data_tron_0055)
                                "auditor" -> AppI18n.s(R.string.i18n_tron_0299)
                                else -> role
                            }
                        }
                        val roleText = (roles + member.aliases + if (member.auditor) listOf(AppI18n.s(R.string.i18n_tron_0299)) else emptyList()).distinct().joinToString(" · ")
                        if (roleText.isNotBlank()) HintText(roleText)
                        if (member.userNo.isNotBlank()) HintText(member.userNo)
                        val affiliation = listOf(member.department, member.grade, member.klass).filter { it.isNotBlank() }.joinToString(" · ")
                        if (affiliation.isNotBlank()) HintText(affiliation)
                    }
                }
            }
        }
    }
}

@Composable
internal fun <T> TronReadStatus(state: ListState<T>, emptyText: String) {
    val meta = state.metaOrNull
    when (state) {
        ListState.FirstLoad -> HintText(AppI18n.s(R.string.i18n_tron_0300))
        ListState.SessionExpired -> HintText(AppI18n.s(R.string.i18n_tron_0301))
        is ListState.Failed -> HintText(tronReadMessage(state.error))
        is ListState.Empty -> HintText(emptyText)
        is ListState.Content -> if (meta?.refreshing == true) HintText(AppI18n.s(R.string.i18n_tron_0302))
    }
    meta?.lastRefreshError?.let { HintText(AppI18n.f(R.string.i18n_tron_0303, tronReadMessage(it))) }
}

private fun tronReadMessage(error: HzcuException): String = when {
    error is HzcuException.HttpStatus && error.statusCode == 403 -> AppI18n.s(R.string.i18n_tron_0304)
    error is HzcuException.Api && error.code == 403 -> AppI18n.s(R.string.i18n_tron_0304)
    else -> error.userText
}
