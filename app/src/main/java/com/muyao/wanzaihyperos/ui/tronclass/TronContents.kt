package com.muyao.wanzaihyperos.ui.tronclass

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.tronclass.HomeworkRepository
import com.muyao.wanzaihyperos.data.tronclass.RollcallRepository
import com.muyao.wanzaihyperos.data.tronclass.TronFeedRepository
import com.muyao.wanzaihyperos.data.tronclass.TronHomeRepository
import com.muyao.wanzaihyperos.data.tronclass.TronMeRepository
import com.muyao.wanzaihyperos.ui.design.BackRow
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 三個板塊的**內容部分**（不含頂欄與標籤 —— 那些由 [TronShellPage] 提供）。
 *
 * ## 2026-12-16 拆分（返回閃爍修復）
 *
 * 舊版一個 [TronHomeContent] 同時負責「底板塊」與「全部二級頁」，並被
 * `movableContentOf` 在兩個父節點間搬來搬去 —— 於是子頁一開，底板塊就被搬走、
 * 回來再搬回，造成閃爍與滾動位置丟失，也讓同一份內容有機會被同 key 掛載兩次。
 *
 * 現在拆成兩塊，**各自只被掛載一次**：
 * - [TronHomeSection]：底層「我的課」板塊（永遠在殼裡）；
 * - [TronSubContent]：只畫「目前那一個二級頁」，由殼的覆蓋層按 [TronSub.savedStateKey]
 *   包進 `SaveableStateProvider`，不碰底板塊。
 */

/** 學在城院內部的二級頁面（不佔外殼的標籤）。 */
internal sealed interface TronSub {
    data object None : TronSub
    data object Rollcall : TronSub
    data object Scanner : TronSub
    data object Resources : TronSub
    data class Members(val course: com.muyao.wanzaihyperos.data.tronclass.TronCourse) : TronSub
    data class Homework(val courseId: Int, val courseName: String) : TronSub

    /**
     * 一項作業的詳情 + 提交。
     *
     * ★ 帶 `homeworkId` 與 `title`：詳情倉庫要拿 id 去清單裡**核對**
     *（這個 id 可能來自待办，不一定等於作業 id —— 見
     * [com.muyao.wanzaihyperos.data.tronclass.LiveHomeworkDetailRepository.resolveIn]），
     * `title` 就是核對用的第二把鑰匙。
     */
    data class HomeworkDetail(
        val courseId: Int,
        val homeworkId: Int,
        val courseName: String,
        val title: String,
    ) : TronSub

    /**
     * 課程詳情。
     *
     * ★ 帶的是整個 [com.muyao.wanzaihyperos.data.tronclass.TronCourse] 而不是 id：
     * 頁首要顯示上課時間，而那個欄位**只有課程清單有**（詳情接口的
     * `classroom_schedule` 實測是 null）。把清單那一份帶進去，
     * 頁首在詳情回來之前就能顯示完整信息。
     */
    data class Course(val course: com.muyao.wanzaihyperos.data.tronclass.TronCourse) : TronSub

    /** 課表（本週 / 全部）。 */
    data object Schedule : TronSub
}

/**
 * 底層「我的課」板塊：課程清單 + 待交 + 入口 chip。
 *
 * 只做首刷與轉發，**不持有任何導航狀態** —— 二級頁跳轉由殼回調進來。
 */
@Composable
internal fun TronHomeSection(
    repository: TronHomeRepository,
    onOpenRollcall: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenCourse: (com.muyao.wanzaihyperos.data.tronclass.TronCourse) -> Unit,
    onOpenScanner: () -> Unit,
    onOpenWeb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by repository.state.collectAsState()
    LaunchedEffect(Unit) {
        if (state is ListState.FirstLoad) repository.refresh()
    }
    TronHomeBody(
        repository = repository,
        onOpenRollcall = onOpenRollcall,
        onOpenSchedule = onOpenSchedule,
        onOpenCourse = onOpenCourse,
        onOpenWeb = onOpenWeb,
        modifier = modifier,
        onOpenScanner = onOpenScanner,
    )
}

/**
 * 只畫「目前那一個二級頁」。`sub == None` 時不畫任何東西（底板塊由殼直接負責）。
 *
 * 每個子頁的取數 `LaunchedEffect` 以**穩定身份**（課程 id / 作業 id）為 key：
 * 覆蓋層在同層替換時不會把同一頁重新掛載一次，避免重複請求。
 */
@Composable
internal fun TronSubContent(
    sub: TronSub,
    homeRepository: TronHomeRepository,
    homeworkRepository: HomeworkRepository,
    homeworkDetailRepository: com.muyao.wanzaihyperos.data.tronclass.HomeworkDetailRepository,
    rollcallRepository: RollcallRepository,
    courseDetailRepository: com.muyao.wanzaihyperos.data.tronclass.CourseDetailRepository,
    scheduleRepository: com.muyao.wanzaihyperos.data.tronclass.ScheduleRepository,
    membersRepository: com.muyao.wanzaihyperos.data.tronclass.TronMembersRepository,
    resourcesRepository: com.muyao.wanzaihyperos.data.tronclass.TronResourcesRepository,
    onBack: () -> Unit,
    onNavigate: (TronSub) -> Unit,
    onOpenWeb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (sub) {
        TronSub.None -> Unit

        TronSub.Scanner -> QrScannerPage(
            onExit = onBack,
            onScanned = { raw ->
                com.muyao.wanzaihyperos.data.tronclass.ScanHandoff.put(raw)
                // TronBackStack.open 會在 Scanner 之上用 Rollcall 取代相機，避免重掃。
                onNavigate(TronSub.Rollcall)
            },
            modifier = modifier,
        )

        TronSub.Resources -> TronResourcesPage(
            repository = resourcesRepository,
            onBack = onBack,
            modifier = modifier,
        )

        is TronSub.Members -> TronMembersPage(
            repository = membersRepository,
            course = sub.course,
            onBack = onBack,
            modifier = modifier,
        )

        TronSub.Rollcall -> RollcallContent(
            repository = rollcallRepository,
            onBack = onBack,
            onOpenWeb = onOpenWeb,
            modifier = modifier,
        )

        TronSub.Schedule -> {
            val homeState by homeRepository.state.collectAsState()
            ScheduleContent(
                repository = scheduleRepository,
                onBack = onBack,
                onOpenCourse = { id, name, _ ->
                    // 課表點課 → 進課程詳情。用**已取到的**課程清單那筆補齊教師等欄位。
                    val known = (homeState as? ListState.Content)?.items?.firstOrNull()
                        ?.courses?.firstOrNull { it.id == id }
                    onNavigate(TronSub.Course(
                        known ?: com.muyao.wanzaihyperos.data.tronclass.TronCourse(
                            id = id,
                            name = name,
                            courseCode = "",
                            teachingClass = "",
                            department = "",
                        ),
                    ))
                },
                onOpenWeb = onOpenWeb,
                modifier = modifier,
            )
        }

        is TronSub.Course -> {
            // 載入由「進入那一門課」觸發（詳情接口是課程內的）。
            LaunchedEffect(sub.course.id) {
                runCatching { courseDetailRepository.load(sub.course) }
            }
            CourseDetailContent(
                repository = courseDetailRepository,
                onBack = onBack,
                // 「看全部作業」複用既有的作業頁（同一份資料不做兩個實作）。
                onOpenHomework = { onNavigate(TronSub.Homework(sub.course.id, sub.course.name)) },
                onOpenMembers = { onNavigate(TronSub.Members(sub.course)) },
                onOpenWeb = onOpenWeb,
                modifier = modifier,
            )
        }

        is TronSub.Homework -> {
            LaunchedEffect(sub.courseId) {
                if (sub.courseId > 0) {
                    runCatching { homeworkRepository.load(sub.courseId, sub.courseName) }
                }
            }
            HomeworkContent(
                repository = homeworkRepository,
                onBack = onBack,
                onOpenWeb = onOpenWeb,
                onOpenHomework = { courseId, homeworkId, courseName, title ->
                    onNavigate(TronSub.HomeworkDetail(courseId, homeworkId, courseName, title))
                },
                modifier = modifier,
            )
        }

        is TronSub.HomeworkDetail -> {
            LaunchedEffect(sub.homeworkId) {
                if (sub.courseId > 0) {
                    runCatching {
                        homeworkDetailRepository.load(sub.courseId, sub.homeworkId, sub.courseName, sub.title)
                    }
                }
            }
            HomeworkDetailBody(
                repository = homeworkDetailRepository,
                onOpenWeb = onOpenWeb,
                header = { item { BackRow(AppI18n.s(R.string.action_back), onBack = onBack) } },
                modifier = modifier,
            )
        }
    }
}

@Composable
fun TronFeedContent(
    repository: TronFeedRepository,
    onOpenWeb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TronFeedPage(
        repository = repository,
        modifier = modifier,
        onFallbackToWeb = onOpenWeb,
    )
}

@Composable
fun TronMeContent(
    repository: TronMeRepository,
    onOpenWeb: () -> Unit,
    onOpenResources: () -> Unit,
    onOpenRollcall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Column(modifier) {
        com.muyao.wanzaihyperos.ui.design.ActionRow(
            title = AppI18n.s(R.string.i18n_tron_0253),
            subtitle = AppI18n.s(R.string.i18n_tron_0254),
            action = AppI18n.s(R.string.i18n_main_0206),
            onClick = onOpenResources,
        )
        TronMePage(
            repository = repository,
            modifier = Modifier.weight(1f),
            onOpenRollcall = onOpenRollcall,
            onFallbackToWeb = onOpenWeb,
        )
    }
}
