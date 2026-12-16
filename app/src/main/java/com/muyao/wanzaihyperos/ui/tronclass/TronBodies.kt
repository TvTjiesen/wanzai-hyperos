package com.muyao.wanzaihyperos.ui.tronclass

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.data.ListMeta
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.tronclass.HomeworkRepository
import com.muyao.wanzaihyperos.data.tronclass.RollcallRepository
import com.muyao.wanzaihyperos.data.tronclass.TronHomeRepository
import com.muyao.wanzaihyperos.ui.common.PageState
import com.muyao.wanzaihyperos.ui.common.StatePlaceholder
import com.muyao.wanzaihyperos.ui.common.toPageState
import com.muyao.wanzaihyperos.ui.cjh52.CjhChipFlow
import com.muyao.wanzaihyperos.ui.cjh52.CjhChipSpec
import com.muyao.wanzaihyperos.ui.design.ActionRow
import com.muyao.wanzaihyperos.ui.design.AppList
import com.muyao.wanzaihyperos.ui.design.BackRow
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.HintText
import com.muyao.wanzaihyperos.ui.design.InfoItem
import com.muyao.wanzaihyperos.ui.design.KeyValueRow
import com.muyao.wanzaihyperos.ui.design.MarkIcon
import com.muyao.wanzaihyperos.ui.design.infoItems
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 「我的課」板塊的內容（原 [TronHomePage] 的內臟，去掉頂欄）。
 *
 * 內容只用 [AppList] 與設計層的元件組成 —— 沒有 `12.dp`／`14.dp` 這種字面值，
 * 所以後面整體美化時不需要動這裡。
 */
@Composable
fun TronHomeBody(
    repository: TronHomeRepository,
    onOpenRollcall: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenCourse: (com.muyao.wanzaihyperos.data.tronclass.TronCourse) -> Unit,
    onOpenWeb: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenScanner: () -> Unit = onOpenRollcall,
    onCourseBounds: (Int, LayoutCoordinates?) -> Unit = { _, _ -> },
) {
    val state by repository.state.collectAsState()
    val pageState = state.toPageState()
    val content = state as? ListState.Content
    val home = content?.items?.firstOrNull()
    val failures = listOfNotNull(
        home?.coursesError?.let { TronSourceFailure(AppI18n.s(R.string.i18n_app_0017), it) },
        home?.todosError?.let { TronSourceFailure(AppI18n.s(R.string.i18n_tron_0235), it) },
    )
    val meta = content?.meta ?: (state as? ListState.Empty)?.meta ?: ListMeta()
    val hasProblem = tronHasPartialProblem(meta, failures)

    if (home == null) {
        androidx.compose.foundation.layout.Column(modifier) {
            com.muyao.wanzaihyperos.ui.design.AiBallFeedbackRow(ball = { com.muyao.wanzaihyperos.ui.design.ai.AiBall(
                state = com.muyao.wanzaihyperos.ui.design.ai.AiBallStates.ofList(state),
                diameter = 72.dp,
                modifier = Modifier.padding(horizontal = Dims.screenH),
                stateDescription = AppI18n.s(R.string.i18n_tron_0236),
            ) })
            CjhChipFlow(
                modifier = Modifier.padding(horizontal = Dims.screenH),
                chips = listOf(
                    CjhChipSpec(AppI18n.s(R.string.i18n_tron_0215), onOpenSchedule),
                    CjhChipSpec(AppI18n.s(R.string.i18n_data_0071), onOpenScanner),
                    CjhChipSpec(AppI18n.s(R.string.i18n_tron_0237), onOpenRollcall),
                ),
            )
            if (hasProblem) {
                AppList(modifier = Modifier.weight(1f)) {
                    item { TronPartialNotice(meta, failures, repository::refresh) }
                    item { HintText(AppI18n.s(R.string.i18n_tron_0238)) }
                }
            } else {
                StatePlaceholder(
                    state = pageState,
                    modifier = Modifier.weight(1f),
                    onAction = onOpenWeb,
                    actionLabel = AppI18n.s(R.string.i18n_cjh_0013),
                )
            }
        }
        return
    }

    val scope = rememberCoroutineScope()

    AppList(modifier = modifier) {
        if (hasProblem) {
            item { TronPartialNotice(meta, failures, repository::refresh) }
        }
        item {
            com.muyao.wanzaihyperos.ui.design.AiBallFeedbackRow(ball = { com.muyao.wanzaihyperos.ui.design.ai.AiBall(
                state = if (hasProblem) com.muyao.wanzaihyperos.ui.design.ai.AiBallState.Error
                    else com.muyao.wanzaihyperos.ui.design.ai.AiBallStates.ofList(state),
                diameter = 72.dp,
                modifier = Modifier.padding(horizontal = Dims.screenH),
                stateDescription = if (hasProblem) AppI18n.s(R.string.i18n_tron_0239) else AppI18n.s(R.string.i18n_tron_0236),
            ) })
        }
        item {
            TronHero(
                eyebrow = AppI18n.s(R.string.i18n_tron_0240),
                title = AppI18n.s(R.string.i18n_tron_0241),
                sub = AppI18n.s(R.string.i18n_tron_0242),
                icon = MarkIcon.Course,
            )
        }

        // 稿上的那一排 chip：课表 / 签到 / 刷新。
        // 「刷新」是真的刷 —— 這一頁的資料只有它自己那一份，
        // 按下就重新打一次接口；外殼那顆下拉刷新刷的是整頁（含這個板塊）。
        item {
            CjhChipFlow(
                modifier = Modifier.padding(horizontal = Dims.screenH),
                chips = listOf(
                    CjhChipSpec(AppI18n.s(R.string.i18n_tron_0215), onOpenSchedule),
                    CjhChipSpec(AppI18n.s(R.string.i18n_data_0071), onOpenScanner),
                    CjhChipSpec(AppI18n.s(R.string.i18n_tron_0237), onOpenRollcall),
                    CjhChipSpec(
                        AppI18n.s(R.string.action_refresh),
                        { scope.launch { tronRetryRead { repository.refresh() } } },
                    ),
                ),
            )
        }

        item {
            TronSection(
                text = AppI18n.s(R.string.i18n_app_0017),
                icon = MarkIcon.Course,
                trailing = {
                    SectionMeta(if (home.coursesError != null) AppI18n.s(R.string.i18n_tron_0243) else AppI18n.f(R.string.i18n_tron_0244, home.courses.size))
                },
            )
        }
        if (home.courses.isEmpty()) {
            item { HintText(tronSourceEmptyText(AppI18n.s(R.string.i18n_data_0058), home.coursesError, meta.hasRefreshProblem)) }
        } else {
            infoItems(home.courses, key = { it.id }) { c ->
                DisposableEffect(c.id) {
                    onDispose { onCourseBounds(c.id, null) }
                }
                Box(Modifier.onGloballyPositioned { onCourseBounds(c.id, it) }) {
                InfoItem(
                    title = c.name,
                    subtitle = c.subtitle.ifBlank {
                        listOfNotNull(
                            c.teachingClass.takeIf { it.isNotBlank() },
                            c.department.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                    },
                    onClick = { onOpenCourse(c) },
                )
                }
            }
        }

        item {
            TronSection(
                text = AppI18n.s(R.string.i18n_ui_0055),
                icon = MarkIcon.Todo,
                trailing = { SectionMeta(AppI18n.s(R.string.i18n_tron_0245)) },
            )
        }
        if (home.todos.isEmpty()) {
            item { HintText(tronSourceEmptyText(AppI18n.s(R.string.i18n_tron_0235), home.todosError, meta.hasRefreshProblem)) }
        } else {
            infoItems(home.todos, key = { it.id }) { t ->
                InfoItem(
                    title = t.title,
                    subtitle = listOfNotNull(
                        t.courseName.takeIf { it.isNotBlank() },
                        t.localTimeText.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    // 右側掛截止時間：稿上這裡是「已有 N 次提交 / 尚未正式提交」，
                    // 但 `/api/todos` 不給提交次數（TronTodo 沒有這個欄位），
                    // 不知道就不能編 —— 只放能從這條資料算出來的截止時間。
                    trailing = t.localTimeText.takeIf { it.isNotBlank() },
                )
            }
        }

        item { TronSection(text = AppI18n.s(R.string.i18n_tron_0246), icon = MarkIcon.App) }
        item {
            CjhChipFlow(
                modifier = Modifier.padding(horizontal = Dims.screenH),
                chips = listOf(
                    CjhChipSpec(AppI18n.s(R.string.i18n_tron_0247), onOpenWeb),
                ),
            )
        }

        item { HintText(AppI18n.s(R.string.i18n_tron_0105)) }
    }
}

/** 區塊標題右邊那行小字（稿上的 `span.meta`）。 */
@Composable
private fun SectionMeta(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote2,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

/**
 * 簽到板塊的內容。
 *
 * 現在只是 [RollcallBody] 的一層皮：**外殼在這裡塞「返回」條目**，
 * 其餘全部走同一份實作（首頁那顆磁貼進的 [RollcallStationPage] 用的也是它）。
 *
 * ⚠️ 為什麼堅持一份實作（而不是外殼裡留一份、獨立頁再寫一份）：
 * 本專案裡「一個能力兩條入口、其中一條忘了修」出現過至少三次
 *（顶栏纱、待办时间差 8 小时、作业说明的 HTML）。
 */
@Composable
fun RollcallContent(
    repository: RollcallRepository,
    onBack: () -> Unit,
    onOpenWeb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RollcallBody(
        repository = repository,
        onOpenWeb = onOpenWeb,
        modifier = modifier,
        header = { item { BackRow(AppI18n.s(R.string.action_back), onBack) } },
    )
}

/**
 * 作業板塊的內容（某門課的清單；點一行進詳情與提交）。
 *
 * 這裡只做「看清單 + 送進詳情」；**提交在 [HomeworkDetailContent]**，
 * 因為提交是寫操作，必須是「看清楚要求之後再按」的那一頁，
 * 不能在清單上順手按到。
 */
@Composable
fun HomeworkContent(
    repository: HomeworkRepository,
    onBack: () -> Unit,
    onOpenWeb: () -> Unit,
    onOpenHomework: (courseId: Int, homeworkId: Int, courseName: String, title: String) -> Unit,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
) {
    val state by repository.state.collectAsState()
    val courseName by repository.courseName.collectAsState()
    val pageState = state.toPageState()
    val items = (state as? ListState.Content)?.items.orEmpty()

    LaunchedEffect(Unit) {
        if (state is ListState.FirstLoad) runCatching { repository.refresh() }
    }

    AppList(modifier = modifier, topInset = topInset) {
        item { BackRow(AppI18n.s(R.string.action_back), onBack) }
        if (courseName.isNotBlank()) {
            item { KeyValueRow(AppI18n.s(R.string.i18n_data_0058), courseName, labelWidth = Dims.labelColumnWide) }
        }

        if (items.isEmpty()) {
            item {
                HintText(
                    if (pageState == PageState.Empty) AppI18n.s(R.string.i18n_tron_0248)
                    else AppI18n.s(R.string.i18n_tron_0249),
                )
            }
            item { ActionRow(title = AppI18n.s(R.string.i18n_cjh_0013), action = AppI18n.s(R.string.i18n_tron_0006), onClick = onOpenWeb) }
            return@AppList
        }

        infoItems(items, key = { it.homework.id }) { row ->
            val hw = row.homework
            val st = row.myStatus
            InfoItem(
                title = hw.title.ifBlank { AppI18n.s(R.string.i18n_ui_0021) },
                subtitle = listOfNotNull(
                    AppI18n.f(R.string.i18n_main_0198, hw.deadlineLocal),
                    hw.submitLimitLabel,
                    hw.scorePercentage.toDoubleOrNull()?.takeIf { it > 0.0 }
                        ?.let { AppI18n.f(R.string.i18n_tron_0250, hw.scorePercentage) },
                    hw.homeworkType.takeIf { it.isNotBlank() },
                ).joinToString("　"),
                trailing = when {
                    // ★ 三種講法必須分開：
                    //   已交 / 未交 / **不知道**（狀態那支取不到）。
                    //   把「不知道」顯示成「未交」會讓人以為自己漏交了。
                    st == null -> null
                    else -> st.label
                },
                trailingColor = if (st?.submitted == true) {
                    MiuixTheme.colorScheme.primary
                } else {
                    MiuixTheme.colorScheme.error
                },
                body = hw.plainDescription.takeIf { it.isNotBlank() },
                bodyMaxLines = 4,
                // ★ 點一行進詳情（业主 2026-10-19：「我要在待办里实现查看作业详情并且提交作业」）。
                onClick = {
                    onOpenHomework(repository.currentCourseId, hw.id, courseName, hw.title)
                },
            )
        }

        item {
            HintText(
                AppI18n.s(R.string.i18n_tron_0251),
            )
        }
        item { ActionRow(title = AppI18n.s(R.string.i18n_tron_0252), action = AppI18n.s(R.string.i18n_tron_0006), onClick = onOpenWeb) }
    }
}

/**
 * 某門課作業清單的**独立页**（顶栏 + [HomeworkContent]）。
 *
 * 存在的理由：`Route.Homework` 是一条真实的路由（首页/搜索都可能落到它），
 * 而路由页需要自己的顶栏。外殼裡那個二級頁仍然走 [HomeworkContent]
 * —— 一份实作，两个容器（同 [RollcallStationPage] 的做法）。
 */
@Composable
fun HomeworkListPage(
    repository: HomeworkRepository,
    courseName: String,
    onExit: () -> Unit,
    onOpenWeb: () -> Unit,
    onOpenHomework: (courseId: Int, homeworkId: Int, courseName: String, title: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    com.muyao.wanzaihyperos.ui.design.SecondaryScaffold(
        title = AppI18n.s(R.string.i18n_data_tron_0005),
        subtitle = courseName.ifBlank { AppI18n.s(R.string.i18n_app_0003) },
        onBack = onExit,
        modifier = modifier,
        // 這一層沒有自己的資料：刷新由裡面的 [HomeworkContent] 自己管
        //（它已經有 LaunchedEffect 首刷 + 「改用網頁版」出口）。
        onRefresh = null,
    ) { innerPadding ->
        HomeworkContent(
            repository = repository,
            onBack = onExit,
            onOpenWeb = onOpenWeb,
            onOpenHomework = onOpenHomework,
            modifier = Modifier.fillMaxSize(),
            topInset = innerPadding.calculateTopPadding(),
        )
    }
}
