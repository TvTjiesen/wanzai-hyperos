package com.muyao.wanzaihyperos.ui.tronclass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.tronclass.CourseDetailPart
import com.muyao.wanzaihyperos.data.tronclass.CourseDetailRepository
import com.muyao.wanzaihyperos.data.tronclass.TronBulletin
import com.muyao.wanzaihyperos.data.tronclass.TronCourseDetailBundle
import com.muyao.wanzaihyperos.ui.common.PageState
import com.muyao.wanzaihyperos.ui.common.StatePlaceholder
import com.muyao.wanzaihyperos.ui.common.toPageState
import com.muyao.wanzaihyperos.ui.design.ActionRow
import com.muyao.wanzaihyperos.ui.design.AppList
import com.muyao.wanzaihyperos.ui.design.BackRow
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.GlobalPredictiveBack
import com.muyao.wanzaihyperos.ui.design.predictiveBackTransform
import com.muyao.wanzaihyperos.ui.design.HintText
import com.muyao.wanzaihyperos.ui.design.InfoItem
import com.muyao.wanzaihyperos.ui.design.KeyValueRow
import com.muyao.wanzaihyperos.ui.design.MarkIcon
import com.muyao.wanzaihyperos.ui.design.SecondaryScaffold
import com.muyao.wanzaihyperos.ui.design.Type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.muyao.wanzaihyperos.ui.design.infoItems
import com.muyao.wanzaihyperos.ui.design.rememberScrollProgress
import com.muyao.wanzaihyperos.ui.design.rememberMotion
import com.muyao.wanzaihyperos.ui.design.Motion
import com.muyao.wanzaihyperos.ui.components.WanzaiButton as Button
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * **課程詳情**（「我的課 → 點一門課」進來的頁面）。只讀。
 *
 * ## 五塊內容，以及為什麼是這五塊
 *
 * | 區塊 | 來源 | 為什麼要 |
 * |------|------|---------|
 * | 課程信息 | `/api/courses/{id}` | 代碼／學分／學期／開課單位／教師 |
 * | 我的成績 | `/api/course/{id}/student-self-score` + `/score-percentages` | 學生最常回來看的 |
 * | 出勤 | `/api/course/{id}/rollcall-score` + `/student/{我}/rollcalls` | 「老師說我缺勤，我到底到沒到」 |
 * | 課程大綱 | `course_outline.common_fields` | 評分方式、教材、上課要求 |
 * | 作業 | `/api/courses/{id}/homework-activities` | 只顯示條數，點進去是原本那頁 |
 *
 * ## 兩個「不騙人」的處理
 *
 * 1. **成績未發布顯示「尚未公布」而不是 0** —— [com.muyao.wanzaihyperos.data.tronclass.TronScore]
 *    的類註釋說明了為什麼（`total_score` 在沒出成績時也是 0.0）。
 * 2. **出勤只顯示次數，不顯示那個 `score`** —— 實測 5 次全到而 `score` 是 `"0"`，
 *    顯示成「出勤得分 0」就是對學生說謊。
 *
 * ## 美化預留
 *
 * 全頁只用 [AppList] / [InfoItem] / [KeyValueRow] / [HintText] / [ActionRow] 與 [Dims]，
 * **沒有任何尺寸字面值**。要改卡片圓角、邊距、區塊間距，改
 * `ui/design/DesignTokens.kt` 一處即可。
 */
@Composable
fun CourseDetailContent(
    repository: CourseDetailRepository,
    onBack: () -> Unit,
    /** 進去看這門課的作業清單（複用既有的作業頁，不重做一份）。 */
    onOpenHomework: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenWeb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val state by repository.state.collectAsState()
    val pageState = state.toPageState()
    val bundle = (state as? ListState.Content)?.items?.firstOrNull()

    // 殼內子頁（**不新增頂層 Route**）：詳情 / 全部公告 / 討論目錄。
    // 換一門課（bundle 換人）時自動回到詳情 —— 否則會帶著上一門課的子頁進來。
    var sub by androidx.compose.runtime.saveable.rememberSaveable(bundle?.course?.id) { mutableStateOf(CourseSub.NONE) }

    // 三個清單各自的滾動狀態。**不能共用一個**：子頁與詳情的內容長度不同，
    // 共用會出現「從公告頁退回詳情，詳情莫名其妙停在半中間」。
    val mainListState = rememberLazyListState()
    val announcementsListState = rememberLazyListState()
    val discussionsListState = rememberLazyListState()
    val activeListState = when (sub) {
        CourseSub.NONE -> mainListState
        CourseSub.ANNOUNCEMENTS -> announcementsListState
        CourseSub.DISCUSSIONS -> discussionsListState
    }

    // 頂欄漸變紗跟著**當前那一頁**的清單走（詳情滾詳情的、公告滾公告的）。
    val veilProgress by rememberScrollProgress(activeListState)

    // 系統返回鍵：子頁先退回詳情，再退才離開這一門課。
    // ⚠️ 放在 Content 最外層 —— 它管的是「這一頁的子態」，不是某個列表。
    var backProgress by remember { mutableStateOf(0f) }
    var backEdge by remember { mutableIntStateOf(0) }
    GlobalPredictiveBack(
        enabled = sub != CourseSub.NONE,
        onProgress = { progress, edge -> backProgress = progress; backEdge = edge },
        onBack = { sub = CourseSub.NONE },
    )

    LaunchedEffect(Unit) {
        if (state is ListState.FirstLoad) runCatching { repository.refresh() }
    }

    // 頂欄走共享殼（[SecondaryScaffold]）：漸變、安全區、返回鍵、欄高只由設計層決定一次。
    SecondaryScaffold(
        // 頂欄寫**頁名**而不是課名：稿上頂欄就是「课程详情」，
        // 課名是內容區的 hero。兩處都寫課名，進頁面第一眼就是同一個名字出現兩遍。
        title = AppI18n.s(R.string.i18n_net_0050),
        // 副標題留空：稿上頂欄只有頁名一行，老師與學期在課程卡的 hero 裡。
        subtitle = "",
        // 子頁時殼那顆返回先回詳情，再退才離開這門課 ——
        // 否則在「全部公告」裡按左上角會直接退出課程，比稿上的返回多退一層。
        onBack = {
            if (sub != CourseSub.NONE) sub = CourseSub.NONE else onBack()
        },
        modifier = modifier.predictiveBackTransform({ backProgress }, { backEdge }),
        scrollProgress = veilProgress,
        // 詳情由「進入這門課」時載入（課程內的詳情接口），殼上不再放第二顆刷新 ——
        // 兩顆刷新按下去做的事一樣，只會多一個出錯的地方。
        onRefresh = null,
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val contentModifier = Modifier
            .fillMaxSize()

        if (bundle == null) {
            // ⚠️ 「课程未匹配」与「取数失败」是两件事，不能共用一个空态：
            //   前者是课程键不对（换一门课就好），后者是网络/服务端（重试就好）。
            //   2026-11-08 对稿（稿 `course.txt` 整页只画了这个空态）发现：
            //   坏课程键进来时给的是「改用网页版」—— 可此时**根本没有课程可看**，
            //   点下去会把他带到原站首页，比什么都不做更糟。
            val notMatched = pageState == PageState.Content || pageState == PageState.Empty
            if (!notMatched) {
                StatePlaceholder(
                    state = pageState,
                    modifier = contentModifier.padding(top = topInset),
                    onRetry = { scope.launch { runCatching { repository.refresh() } } },
                )
            } else {
                AppList(modifier = contentModifier, topInset = topInset) {
                    item {
                        TronHero(
                            eyebrow = AppI18n.s(R.string.i18n_tron_0001),
                            title = AppI18n.s(R.string.i18n_tron_0002),
                            sub = AppI18n.s(R.string.i18n_tron_0003),
                            icon = MarkIcon.Course,
                        )
                    }
                    item {
                        TronNotice(AppI18n.s(R.string.i18n_tron_0004), error = true)
                    }
                    item {
                        Button(
                            onClick = onBack,
                            prominent = true,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(AppI18n.s(R.string.i18n_tron_0005))
                        }
                    }
                    item {
                        ActionRow(title = AppI18n.s(R.string.i18n_cjh_0013), action = AppI18n.s(R.string.i18n_tron_0006), onClick = onOpenWeb)
                    }
                }
            }
            return@SecondaryScaffold
        }

        // 稿上課程詳情分三段（課程信息 / 出勤 / 作業）。這裡用同一個 AppList，
        // 只把不相關的區塊跳過 —— 不另開三個列表，否則三份 scrollState 要各自維護，
        // 切回上一段時位置也接不上。
        // 目前選中的區段：0 課程信息 / 1 出勤 / 2 作業。
        var infoTab by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }

        TronContentTransition(targetState = sub, modifier = Modifier.fillMaxSize()) { current ->
            when (current) {
            CourseSub.NONE -> AppList(
                modifier = contentModifier,
                state = mainListState,
                topInset = topInset,
            ) {
                // 課程卡（課名 + 老師 + 學期 + 五行 kv）在三段之外：稿上它固定在標籤列上方，
                // 切到「出勤」「作業」時課名不會消失 —— 不然看第二段就不知道自己在看哪門課。
                item(key = "course-header") { CourseHeader(bundle) }
                item(key = "course-members") {
                    ActionRow(title = AppI18n.s(R.string.i18n_net_0051), subtitle = AppI18n.s(R.string.i18n_tron_0007), action = AppI18n.s(R.string.i18n_main_0206), onClick = onOpenMembers)
                }
                if (bundle.pendingParts.isNotEmpty() || bundle.partErrors.isNotEmpty()) {
                    item(key = "course-progress") {
                        val pending = bundle.pendingParts.joinToString("、") { it.label }
                        val failed = bundle.partErrors.keys.joinToString("、") { it.label }
                        TronNotice(
                            listOfNotNull(
                                pending.takeIf { it.isNotBlank() }?.let { AppI18n.f(R.string.i18n_tron_0008, it) },
                                failed.takeIf { it.isNotBlank() }?.let { AppI18n.f(R.string.i18n_tron_0009, it) },
                            ).joinToString("\n"),
                            error = bundle.partErrors.isNotEmpty(),
                        )
                    }
                    if ((state as? ListState.Content)?.meta?.refreshing != true) {
                        item(key = "course-retry") {
                            ActionRow(title = AppI18n.s(R.string.i18n_tron_0010), action = AppI18n.s(R.string.action_retry), onClick = {
                                scope.launch { runCatching { repository.refresh() } }
                            })
                        }
                    }
                }
                item(key = "course-tabs") {
                    com.muyao.wanzaihyperos.ui.design.SlidingChoiceRow(
                        labels = listOf(AppI18n.s(R.string.i18n_data_tron_0001), AppI18n.s(R.string.i18n_net_0054), AppI18n.s(R.string.i18n_data_tron_0005)),
                        selectedIndex = infoTab,
                        onSelect = { infoTab = it },
                        modifier = Modifier.padding(horizontal = Dims.screenH),
                    )
                }
                item(key = "course-segment") {
                    CourseSegmentBody(
                        infoTab = infoTab,
                        bundle = bundle,
                        onOpenHomework = onOpenHomework,
                    )
                }
                if (infoTab == 0) {
                // 公告：詳情頁**只給前 [PREVIEW_COUNT] 條預覽**（正文可能整頁長）。
                // 看全走殼內子頁 —— 稿上「查看全部公告」是一頁獨立列表（courseAnnouncements.png），
                // 不是就地展開。就地展開那版曾經寫過，但它跟子頁會變成兩套展開邏輯。
                item { BulletinSection(bundle) }
                infoItems(
                    bundle.bulletins.take(PREVIEW_COUNT),
                    key = { "b${it.id}" },
                ) { b ->
                    BulletinItem(b)
                }
                if (bundle.bulletins.isNotEmpty()) {
                    item {
                        ActionRow(
                            title = AppI18n.f(R.string.i18n_tron_0011, bundle.bulletins.size),
                            subtitle = if (bundle.bulletins.size > PREVIEW_COUNT) {
                                AppI18n.f(R.string.i18n_tron_0012, PREVIEW_COUNT, bundle.bulletins.size)
                            } else {
                                AppI18n.f(R.string.i18n_ui_0018, bundle.bulletins.size)
                            },
                            // ⚠️ ActionRow 自己会在 action 后面拼「 ›」——
                            //   这里再写一枚就变成「全部 › ›」。
                            action = AppI18n.s(R.string.i18n_main_0206),
                            onClick = { sub = CourseSub.ANNOUNCEMENTS },
                        )
                    }
                }

                // 考試 / 討論區：有才顯示（多數課沒有，出現空區塊只是噪音）。
                if (bundle.exams.isNotEmpty()) {
                    item { TronSection(text = AppI18n.f(R.string.i18n_tron_0013, bundle.exams.size), icon = MarkIcon.Clock) }
                    infoItems(bundle.exams, key = { "e${it.id}" }) { exam ->
                        InfoItem(
                            title = exam.title,
                            subtitle = listOfNotNull(
                                exam.startLocal.takeIf { it.isNotBlank() }?.let { AppI18n.f(R.string.i18n_tron_0014, it) },
                                exam.endLocal.takeIf { it.isNotBlank() }?.let { AppI18n.f(R.string.i18n_tron_0015, it) },
                            ).joinToString("　"),
                            trailing = exam.statusLabel,
                            trailingColor = if (exam.submitted) MiuixTheme.colorScheme.primary
                            else MiuixTheme.colorScheme.error,
                            body = exam.plainDescription.takeIf { it.isNotBlank() },
                        )
                    }
                }
                // 討論：詳情頁只留入口，目錄在殼內子頁（稿上 courseDiscussions.png 是獨立一頁）。
                if (bundle.topics.isNotEmpty()) {
                    item { TronSection(text = AppI18n.f(R.string.i18n_tron_0016, bundle.topics.size), icon = MarkIcon.Message) }
                    item {
                        ActionRow(
                            title = AppI18n.f(R.string.i18n_tron_0017, bundle.topics.size),
                            subtitle = AppI18n.s(R.string.i18n_tron_0018),
                            action = AppI18n.s(R.string.i18n_main_0206),
                            onClick = { sub = CourseSub.DISCUSSIONS },
                        )
                    }
                }

                item { OutlineSection(bundle) }

                item {
                    HintText(AppI18n.s(R.string.i18n_tron_0019))
                }
                item { ActionRow(title = AppI18n.s(R.string.i18n_tron_0020), action = AppI18n.s(R.string.i18n_cjh_0013), onClick = onOpenWeb) }
                }
            }
            CourseSub.ANNOUNCEMENTS -> AnnouncementsScreen(
                bundle = bundle,
                listState = announcementsListState,
                modifier = contentModifier,
                topInset = topInset,
                onBack = { sub = CourseSub.NONE },
                onOpenWeb = onOpenWeb,
            )
            CourseSub.DISCUSSIONS -> DiscussionsScreen(
                bundle = bundle,
                listState = discussionsListState,
                modifier = contentModifier,
                topInset = topInset,
                onBack = { sub = CourseSub.NONE },
                onOpenWeb = onOpenWeb,
            )
            }
        }
    }
}

/**
 * 課程詳情殼內的子頁。
 *
 * 稿上「全部公告」「討論目錄」是兩頁獨立頁面（`courseAnnouncements.png`、
 * `courseDiscussions.png`），但它們**共用這門課的取數**（`bundle` 一次帶回來），
 * 為它們各開一條頂層 Route 只是多兩個空頁面要處理載入／失敗態。
 * 所以做成殼內子態 —— 路由表不加條目（Lead 的硬約束）。
 */
private enum class CourseSub { NONE, ANNOUNCEMENTS, DISCUSSIONS }

/** 公告在詳情頁的預覽條數（其餘在「全部公告」子頁裡）。 */
private const val PREVIEW_COUNT = 2

/** 頁首：課名 + 教師／學期／學分 + 課程信息鍵值行。 */
@Composable
private fun CourseHeader(bundle: TronCourseDetailBundle) {
    val detail = bundle.detail
    // 用原生分组卡材质（GlasmioGroupedList）直接承载，不再套 AppCard 的投影/描边，
    // 去掉真机上那圈「厚黑框」。所有字段与异常态文案保持不变。
    GlasmioGroupedList(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Dims.cardPadding)) {
            // 稿上課程卡的第一行是 eyebrow「COURSE / 课程」，第二行才是課名。
            Text(
                text = AppI18n.s(R.string.i18n_tron_0001),
                fontSize = Type.caption,
                letterSpacing = 0.10.em,
                color = MiuixTheme.colorScheme.primary,
            )
            Text(
                text = detail?.name ?: bundle.course.name,
                fontSize = Type.title,
                fontWeight = Type.weightTitle,
                color = MiuixTheme.colorScheme.onSurface,
            )
            val sub = listOfNotNull(
                detail?.teachers?.takeIf { it.isNotBlank() }
                    ?: bundle.course.teachers.takeIf { it.isNotBlank() },
                detail?.semesterName?.takeIf { it.isNotBlank() }
                    ?: bundle.course.semesterName.takeIf { it.isNotBlank() },
            ).joinToString("　")
            if (sub.isNotBlank()) {
                HintText(sub, modifier = Modifier.padding(top = Dims.tight))
            }

            // 上課時間只存在於課程清單那一份（詳情接口回的 classroom_schedule 實測是 null），
            // 所以從**進來時手上那門課**取。
            if (bundle.course.teachingClass.isNotBlank()) {
                KeyValueRow(AppI18n.s(R.string.i18n_main_0415), bundle.course.teachingClass, labelWidth = Dims.labelColumnWide)
            }
            detail?.courseCode?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(AppI18n.s(R.string.i18n_tron_0021), it, labelWidth = Dims.labelColumnWide)
            }
            detail?.credit?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(AppI18n.s(R.string.i18n_tron_0022), it, labelWidth = Dims.labelColumnWide)
            }
            detail?.department?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(AppI18n.s(R.string.i18n_tron_0023), it, labelWidth = Dims.labelColumnWide)
            }
            detail?.startDate?.takeIf { it.isNotBlank() }?.let {
                KeyValueRow(AppI18n.s(R.string.i18n_tron_0024), it, labelWidth = Dims.labelColumnWide)
            }
        }
    }
}

/**
 * 課程分段（課程信息 / 出勤 / 作業）的**正文**。
 *
 * 三段包在 [TronContentTransition] 裡：切段時是可中斷的輕柔交叉淡入 + 輕微位移，
 * `rememberMotion().canMove == false` 時只做尺寸 snap。段落內容仍由既有
 * [ScoreSection] / [AttendanceSummary] / [HomeworkSection] 提供，行為與異常態不變。
 */
@Composable
private fun CourseSegmentBody(
    infoTab: Int,
    bundle: TronCourseDetailBundle,
    onOpenHomework: () -> Unit,
) {
    TronContentTransition(targetState = infoTab, modifier = Modifier.fillMaxWidth()) { tab ->
        Column(Modifier.fillMaxWidth()) {
            when (tab) {
                0 -> ScoreSection(bundle)
                1 -> {
                    AttendanceSummary(bundle)
                    if (bundle.attendance.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = Dims.cardGap),
                            verticalArrangement = Arrangement.spacedBy(Dims.cardGap),
                        ) {
                            bundle.attendance.forEach { record ->
                                InfoItem(
                                    title = record.title.ifBlank { record.timeLocal.ifBlank { AppI18n.s(R.string.i18n_data_tron_0030) } },
                                    subtitle = listOfNotNull(
                                        record.timeLocal.takeIf { it.isNotBlank() },
                                        record.sourceLabel,
                                    ).joinToString("　"),
                                    trailing = record.statusLabel,
                                    trailingColor = if (record.attended) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
                else -> {
                    HomeworkSection(bundle, onOpenHomework)
                    val previews = bundle.homeworks.take(3)
                    if (previews.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = Dims.cardGap),
                            verticalArrangement = Arrangement.spacedBy(Dims.cardGap),
                        ) {
                            previews.forEach { hw ->
                                InfoItem(
                                    title = hw.title.ifBlank { AppI18n.s(R.string.i18n_ui_0021) },
                                    subtitle = AppI18n.f(R.string.i18n_main_0198, hw.deadlineLocal),
                                    trailing = if (hw.closed) AppI18n.s(R.string.i18n_tron_0025) else null,
                                    trailingColor = MiuixTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 我的成績。未發布說「尚未公布」，**不顯示 0**。 */
@Composable
private fun ScoreSection(bundle: TronCourseDetailBundle) {
    val score = bundle.score
    Column {
        TronSection(text = AppI18n.s(R.string.i18n_tron_0026), icon = MarkIcon.Growth)
        GlasmioGroupedList(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(Dims.cardPadding)) {
                if (score == null) {
                    HintText(coursePartStatus(bundle, CourseDetailPart.SCORE)
                        ?: AppI18n.s(R.string.i18n_tron_0027))
                } else {
                    KeyValueRow(AppI18n.s(R.string.i18n_tron_0028), score.summary, labelWidth = Dims.labelColumnWide)
                    if (score.published && score.rawScore.isNotBlank()) {
                        KeyValueRow(AppI18n.s(R.string.i18n_tron_0029), score.rawScore, labelWidth = Dims.labelColumnWide)
                    }
                    // 已計分佔比：total − left。任一項缺就是「—」（未知不當 0）。
                    val graded = score.gradedPercentage
                    KeyValueRow(
                        AppI18n.s(R.string.i18n_tron_0030),
                        graded?.let { "$it%" } ?: "—",
                        labelWidth = Dims.labelColumnWide,
                    )
                    score.formattedUnpublishedPercentage?.let {
                        KeyValueRow(AppI18n.s(R.string.i18n_tron_0031), it, labelWidth = Dims.labelColumnWide)
                    }
                }
            }
        }
    }
}

/**
 * 出勤**彙總**（老師點名幾次、我參與幾次、最後一次什麼時候）。
 *
 * 逐條記錄由呼叫方用 `infoItems` 排在後面 —— 這樣每條記錄都是標準清單項。
 */
@Composable
private fun AttendanceSummary(bundle: TronCourseDetailBundle) {
    val summary = bundle.rollcallScore
    Column {
        TronSection(text = if (bundle.isUnconfirmed(CourseDetailPart.ATTENDANCE) && bundle.attendance.isEmpty())
            AppI18n.s(R.string.i18n_tron_0032) else AppI18n.f(R.string.i18n_tron_0033, bundle.attendance.size), icon = MarkIcon.Scan)
        GlasmioGroupedList(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(Dims.cardPadding)) {
                if (summary == null) {
                    HintText(
                        coursePartStatus(bundle, CourseDetailPart.ROLLCALL)
                            ?: coursePartStatus(bundle, CourseDetailPart.ATTENDANCE)
                            ?: if (bundle.attendance.isEmpty()) AppI18n.s(R.string.i18n_tron_0034)
                            else AppI18n.s(R.string.i18n_tron_0035),
                    )
                } else {
                    KeyValueRow(AppI18n.s(R.string.i18n_tron_0036), summary.summary, labelWidth = Dims.labelColumnWide)
                    if (summary.lastRollcallLocal.isNotBlank()) {
                        KeyValueRow(AppI18n.s(R.string.i18n_tron_0037), summary.lastRollcallLocal, labelWidth = Dims.labelColumnWide)
                    }
                    if (bundle.attendance.isEmpty()) {
                        HintText(coursePartStatus(bundle, CourseDetailPart.ATTENDANCE) ?: AppI18n.s(R.string.i18n_tron_0038))
                    }
                }
            }
        }
    }
}

/**
 * 作業**區塊標題**＋「看全部」入口。
 *
 * ⚠️ 作業那三條預覽**不在這裡** —— 它們是 `LazyListScope` 的項目，
 * 只能由 [AppList] 的 scope 產生（放在普通 `@Composable` 裡編不過）。
 * 所以這個函式只畫標題與入口，預覽由呼叫方排。
 */
@Composable
private fun HomeworkSection(bundle: TronCourseDetailBundle, onOpenHomework: () -> Unit) {
    Column {
        TronSection(text = if (bundle.isUnconfirmed(CourseDetailPart.HOMEWORK) && bundle.homeworks.isEmpty())
            AppI18n.s(R.string.i18n_tron_0039) else AppI18n.f(R.string.i18n_tron_0040, bundle.homeworks.size), icon = MarkIcon.File)
        if (bundle.homeworks.isEmpty()) {
            HintText(coursePartStatus(bundle, CourseDetailPart.HOMEWORK) ?: AppI18n.s(R.string.i18n_tron_0041))
        } else {
            Spacer(Modifier.height(Dims.tight))
            ActionRow(
                title = AppI18n.s(R.string.i18n_tron_0042),
                subtitle = AppI18n.f(R.string.i18n_ui_0018, bundle.homeworks.size),
                action = AppI18n.s(R.string.i18n_main_0206),
                onClick = onOpenHomework,
            )
        }
    }
}

/**
 * 公告區塊的**標題與展開控制**。
 *
 * ⚠️ 公告條目本身不在這裡（它們是 `LazyListScope` 的項目，
 * 只能由 [AppList] 的 scope 產生）。這個函式只畫標題那一行。
 */
@Composable
private fun BulletinSection(bundle: TronCourseDetailBundle) {
    Column {
        TronSection(text = if (bundle.isUnconfirmed(CourseDetailPart.BULLETINS) && bundle.bulletins.isEmpty())
            AppI18n.s(R.string.i18n_tron_0043) else AppI18n.f(R.string.i18n_tron_0044, bundle.bulletins.size), icon = MarkIcon.Pin)
        if (bundle.bulletins.isEmpty()) {
            HintText(coursePartStatus(bundle, CourseDetailPart.BULLETINS) ?: AppI18n.s(R.string.i18n_tron_0045))
        } else if (bundle.bulletins.size > PREVIEW_COUNT) {
            HintText(AppI18n.f(R.string.i18n_tron_0046, bundle.bulletins.size))
        }
    }
}

/**
 * 一條公告：標題 + 時間 + 正文。
 *
 * ### ★ 正文顯示的是**去過 HTML 標籤**的文字
 *
 * 服務端回的 `content` 是 HTML 富文本（`<p><span style=...>…`）。
 * 直接用會看到一堆標籤 —— 所以走 [TronBulletin.plainText]，
 * 而不是在這裡開一個 WebView。理由見那個屬性的註釋。
 *
 * 正文預設**最多 6 行**：公告動輒整頁，列表裡不該被一條佔滿。
 */
@Composable
private fun BulletinItem(bulletin: TronBulletin) {
    val text = bulletin.plainText
    InfoItem(
        title = bulletin.title.ifBlank { AppI18n.s(R.string.i18n_tron_0047) },
        subtitle = listOfNotNull(
            bulletin.createdAtLocal.takeIf { it.isNotBlank() && it != "—" },
            bulletin.authorName.takeIf { it.isNotBlank() },
        ).joinToString("　").ifBlank { null },
        body = text.takeIf { it.isNotBlank() },
        bodyMaxLines = 6,
    )
}

internal fun coursePartStatus(bundle: TronCourseDetailBundle, part: CourseDetailPart): String? = when {
    part in bundle.pendingParts -> AppI18n.f(R.string.i18n_tron_0048, part.label)
    part in bundle.partErrors -> AppI18n.f(R.string.i18n_tron_0049, part.label)
    else -> null
}

/** 課程大綱。老師沒填時要說清楚「沒填」而不是「取不到」。 */
@Composable
private fun OutlineSection(bundle: TronCourseDetailBundle) {
    val detail = bundle.detail
    Column {
        TronSection(text = AppI18n.s(R.string.i18n_tron_0050), icon = MarkIcon.Library)
        GlasmioGroupedList(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(Dims.cardPadding)) {
                when {
                    detail == null -> HintText(coursePartStatus(bundle, CourseDetailPart.DETAIL) ?: AppI18n.s(R.string.i18n_tron_0051))
                    !detail.outlineFilled -> HintText(AppI18n.f(R.string.i18n_tron_0052, detail.outline.size))
                    else -> detail.filledOutline.forEach { field ->
                        // ⚠️ 用**直排**（標題一行、內容在下），不用 KeyValueRow：
                        //   大綱的內容是整段文字（實測「平時成績」那段近百字），
                        //   塞進 72dp 標籤欄旁邊會變成一條窄柱，極難讀。
                        //   真機上第一版就是這樣，換了才正常。
                        Text(
                            text = field.title,
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.height(Dims.tight))
                        Text(
                            text = field.plainDescription,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(Dims.loose))
                    }
                }
            }
        }
    }
}

/**
 * 殼內子頁：**全部公告**（照 `screens/courseAnnouncements.png`）。
 *
 * ### 為什麼是「可展開行」而不是一堆卡片
 *
 * 稿上三條公告每行只有「標題 + 日期 + 右端一枚展開符」，展開後正文在上方推開。
 * 公告正文本來就可能整頁長（實測近百字到幾百字），若全部預設鋪開，
 * 三條公告就要滑好幾屏，找「哪一條是下次課準備」反而更慢。
 *
 * ### 展開狀態按課程隔離
 *
 * `remember(bundle.course.id)` —— 換一門課時整份重來。
 * 不隔離會出現「切到另一門課，它有 5 條公告而上一門課展開的是 id 3」這種
 * 莫名其妙已經展開一條的情況（id 撞上就展開，撞不上就全收起 —— 兩者都不對）。
 */
@Composable
private fun AnnouncementsScreen(
    bundle: TronCourseDetailBundle,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    onBack: () -> Unit,
    onOpenWeb: () -> Unit,
) {
    var expanded by remember(bundle.course.id) { mutableStateOf(emptySet<Int>()) }

    AppList(modifier = modifier, state = listState, topInset = topInset) {
        // ★ 子頁的返回條：**不用第二顆頂欄**（殼的 title 仍是課名）。
        //   點它回詳情，與系統返回鍵走同一個 `sub = NONE`。
        item { BackRow(AppI18n.s(R.string.i18n_tron_0053), onBack) }
        item {
            TronHero(
                eyebrow = "COURSE / BULLETINS",
                icon = MarkIcon.Message,
                title = AppI18n.s(R.string.i18n_tron_0054),
                sub = if (bundle.bulletins.isEmpty()) {
                    AppI18n.s(R.string.i18n_tron_0055)
                } else {
                    AppI18n.f(R.string.i18n_tron_0056, bundle.bulletins.size)
                },
            )
        }
        item {
            // 稿上這塊是「G04：当前 App 仅有公告预览」那條開發註記 ——
            // 那是給評審看的，不該出現在成品裡。這裡換成對使用者有用的那句。
            TronNotice(AppI18n.s(R.string.i18n_tron_0057))
        }
        if (bundle.bulletins.isEmpty()) {
            item { HintText(AppI18n.s(R.string.i18n_tron_0058)) }
        } else {
            infoItems(bundle.bulletins, key = { "b${it.id}" }) { b ->
                BulletinRow(
                    bulletin = b,
                    expanded = b.id in expanded,
                    onToggle = {
                        expanded = if (b.id in expanded) expanded - b.id else expanded + b.id
                    },
                )
            }
        }
        item {
            ActionRow(
                title = AppI18n.s(R.string.i18n_tron_0059),
                subtitle = AppI18n.s(R.string.i18n_tron_0060),
                action = AppI18n.s(R.string.i18n_tron_0006),
                onClick = onOpenWeb,
            )
        }
    }
}

/**
 * 一條可展開的公告。
 *
 * 折疊時兩行（標題 + 時間／作者）；展開時在下面接正文，**不限行**
 * —— 這一頁就是給人讀全文的，截斷等於白進來一趟。
 */
@Composable
private fun BulletinRow(
    bulletin: TronBulletin,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val motion = rememberMotion()
    val body = bulletin.plainText
    val meta = listOfNotNull(
        bulletin.createdAtLocal.takeIf { it.isNotBlank() && it != "—" },
        bulletin.authorName.takeIf { it.isNotBlank() },
    ).joinToString("　")

    GlasmioGroupedList(
        modifier = Modifier
            .fillMaxWidth()
            // 命中區 ≥ 44dp：折疊態只有兩行字，不撐一下會比手指窄。
            .heightIn(min = Dims.minTouch)
            .clickable(onClickLabel = if (expanded) AppI18n.s(R.string.i18n_tron_0061) else AppI18n.s(R.string.i18n_tron_0062)) { onToggle() },
    ) {
        Column(modifier = Modifier.padding(Dims.cardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bulletin.title.ifBlank { AppI18n.s(R.string.i18n_tron_0047) },
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    if (meta.isNotBlank()) {
                        Spacer(Modifier.height(Dims.tight))
                        Text(
                            text = meta,
                            style = MiuixTheme.textStyles.footnote2,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
                Spacer(Modifier.width(Dims.tight))
                // 稿上是「＋」；展開後同一個位置變「收起」。文字比符號好懂，
                // 而且它本身不是獨立按鈕 —— 整行才是（不會出現兩層點擊區）。
                Text(
                    text = if (expanded) AppI18n.s(R.string.i18n_home_0046) else AppI18n.s(R.string.i18n_tron_0063),
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.primary,
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = if (motion.canMove) {
                    expandVertically(tween(Motion.NORMAL_MS)) + fadeIn(tween(Motion.NORMAL_MS))
                } else {
                    androidx.compose.animation.EnterTransition.None
                },
                exit = if (motion.canMove) {
                    shrinkVertically(tween(Motion.NORMAL_MS)) + fadeOut(tween(Motion.NORMAL_MS))
                } else {
                    androidx.compose.animation.ExitTransition.None
                },
            ) {
                Column {
                    Spacer(Modifier.height(Dims.loose))
                    if (body.isBlank()) {
                        HintText(AppI18n.s(R.string.i18n_tron_0064))
                    } else {
                        Text(
                            text = body,
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurface,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 殼內子頁：**討論目錄**（照 `screens/courseDiscussions.png`）。
 *
 * ### 只有目錄，沒有正文
 *
 * 端點 `/api/course/{id}/topic_categories` 回來的是「有哪幾個討論區、各有幾條發言」，
 * **不含貼文正文**；逐條抓正文要另開一條鏈路（37 門課裡只有 4 門有討論區），
 * 收益不成立。所以這裡如實只做目錄，正文與發帖都交回原站。
 *
 * ### 不畫「›」
 *
 * 沒有詳情可進 —— 畫一個箭頭等於告訴他「點這裡有下一頁」，點下去只會是什麼都沒有。
 * 所以每行右端是**灰的計數**，不是可點的入口。
 */
@Composable
private fun DiscussionsScreen(
    bundle: TronCourseDetailBundle,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    onBack: () -> Unit,
    onOpenWeb: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme

    AppList(modifier = modifier, state = listState, topInset = topInset) {
        item { BackRow(AppI18n.s(R.string.i18n_data_tron_0008), onBack) }
        item {
            TronHero(
                eyebrow = "COURSE / DISCUSSIONS",
                icon = MarkIcon.Message,
                title = AppI18n.s(R.string.i18n_tron_0065),
                sub = AppI18n.s(R.string.i18n_tron_0066),
            )
        }
        if (bundle.topics.isEmpty()) {
            item { HintText(AppI18n.s(R.string.i18n_tron_0067)) }
        } else {
            infoItems(bundle.topics, key = { "t${it.id}" }) { topic ->
                InfoItem(
                    title = topic.title.ifBlank { AppI18n.s(R.string.i18n_tron_0068) },
                    subtitle = listOfNotNull(
                        if (topic.topicCount > 0) AppI18n.f(R.string.i18n_tron_0069, topic.topicCount) else AppI18n.s(R.string.i18n_tron_0070),
                        topic.endLocal.takeIf { it.isNotBlank() }?.let { AppI18n.f(R.string.i18n_tron_0015, it) } ?: AppI18n.s(R.string.i18n_tron_0071),
                        topic.statusLabel,
                    ).joinToString(" · "),
                    // 右端是「N 条回复」—— 灰的，因為它只是事實，不是入口。
                    trailing = if (topic.replyCount > 0) AppI18n.f(R.string.i18n_tron_0072, topic.replyCount) else AppI18n.s(R.string.i18n_tron_0073),
                    trailingColor = colors.onSurfaceVariantSummary,
                )
            }
            item { TronNotice(AppI18n.s(R.string.i18n_tron_0074)) }
        }
        item { HintText(AppI18n.s(R.string.i18n_tron_0075)) }
        item { ActionRow(title = AppI18n.s(R.string.i18n_tron_0076), action = AppI18n.s(R.string.i18n_tron_0006), onClick = onOpenWeb) }
    }
}
