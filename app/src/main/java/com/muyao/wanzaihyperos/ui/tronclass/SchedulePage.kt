package com.muyao.wanzaihyperos.ui.tronclass

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.data.CountValue
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.design.AppCard
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.tronclass.ScheduleRepository
import com.muyao.wanzaihyperos.data.tronclass.TronSchedule
import com.muyao.wanzaihyperos.data.tronclass.TronScheduleSlot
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
import com.muyao.wanzaihyperos.ui.design.MarkIcon
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.infoItems
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * **課表**（「我的課」板塊裡的第二級頁面）。
 *
 * ## 兩種看法
 *
 * 「本週」與「全部」用同一個 `TabRow` 切換 ——
 * 這是把 [TronSchedule] 那兩組查詢方法（[TronSchedule.slotsAt] 與
 * [TronSchedule.slots]）直接對上界面，**沒有第三種資料**。
 *
 * ## ★ 兩個「不編造」的地方
 *
 * 1. **節次不換算成時間** —— 學校沒有給節次時間表，寫「10:00-11:40」
 *    就是編的。只顯示「第 3-4 節」。
 * 2. **「本週」不知道時顯示「—」** —— 教學週取不到就不知道現在第幾週，
 *    這時不假裝是第 1 週（[CountValue.Unknown]），照實說「不知道本週是第幾週」。
 *
 * ## 認不出的段落會列出來
 *
 * 上課時間是**字串**，解析器認不出的段落會原樣保留（見 `TronScheduleParser`）。
 * 這裡把它們**明確列出來**：寧可顯示一句看不懂的字串，
 * 也不要讓某門課的上課時間**靜默消失**（學生會以為那門課不用上）。
 */
@Composable
fun ScheduleContent(
    repository: ScheduleRepository,
    onBack: () -> Unit,
    onOpenCourse: (courseId: Int, courseName: String, source: androidx.compose.ui.layout.LayoutCoordinates?) -> Unit,
    onOpenWeb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by repository.state.collectAsState()
    val schedule = (state as? ListState.Content)?.items?.firstOrNull()
    val todayEpochDay = java.time.LocalDate.now().toEpochDay()
    val mondayEpochDay = com.muyao.wanzaihyperos.data.schedule.SchoolCalendar.mondayEpochDayOf(java.time.LocalDate.now())
    var demoCalibratedWeek by remember(repository.allowsPersistentCalibration) { mutableStateOf<Int?>(null) }
    val manualActive = if (repository.allowsPersistentCalibration) UiPrefs.weekAnchorManual else demoCalibratedWeek != null
    val manualWeek = if (repository.allowsPersistentCalibration) {
        if (UiPrefs.weekAnchorManual) UiPrefs.weekFromAnchor(todayEpochDay) else null
    } else {
        demoCalibratedWeek
    }
    var showCalibration by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (state is ListState.FirstLoad) runCatching { repository.refresh() }
    }

    if (schedule == null) {
        StatePlaceholder(
            state = state.toPageState(),
            modifier = modifier,
            onAction = onOpenWeb,
            actionLabel = AppI18n.s(R.string.i18n_cjh_0013),
        )
        return
    }

    // 0 = 本週，1 = 全部。用 Int 而不是枚舉：只有兩項，不會再長。
    var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(TAB_WEEK) }
    val currentWeek = schedule.currentWeek.orNull
    val displayedWeek = manualWeek
        ?: currentWeek
        ?: (if (repository.allowsPersistentCalibration) UiPrefs.weekFromAnchor(todayEpochDay) else null)
        ?: com.muyao.wanzaihyperos.data.schedule.SchoolCalendar.estimateWeek(todayEpochDay)

    val scope = rememberCoroutineScope()

    AppList(modifier = modifier) {
        item { BackRow(AppI18n.s(R.string.action_back), onBack) }

        // 稿上的頁頭。這一句「独立于教务权威课表」是有資訊量的：
        // 教務也有一張課表，兩張會不一致（調課只改教務），
        // 不寫清楚使用者會以為其中一張壞了。
        item {
            TronHero(
                eyebrow = "TRONCLASS / SCHEDULE",
                title = AppI18n.s(R.string.i18n_tron_0215),
                sub = AppI18n.s(R.string.i18n_tron_0216),
                icon = MarkIcon.Schedule,
            )
        }

        // 「刷新」這顆是這個子態唯一能重新取數的口子：
        // 它不在 SecondaryScaffold 底下，沒有下拉刷新。
        item {
            CjhChipFlow(
                modifier = Modifier.padding(horizontal = Dims.screenH),
                chips = listOf(
                    CjhChipSpec(AppI18n.s(R.string.action_refresh), { scope.launch { runCatching { repository.refresh() } } }),
                    CjhChipSpec(AppI18n.f(R.string.i18n_tron_0217, displayedWeek?.let { AppI18n.f(R.string.i18n_tron_0218, it) } ?: ""), { showCalibration = true }),
                    if (manualActive) CjhChipSpec(AppI18n.s(R.string.i18n_tron_0219), {
                        if (repository.allowsPersistentCalibration) UiPrefs.restoreAutomaticWeek()
                        else demoCalibratedWeek = null
                    }) else null,
                ).filterNotNull(),
            )
        }

        item {
            com.muyao.wanzaihyperos.ui.design.SlidingChoiceRow(
                labels = listOf(AppI18n.s(R.string.i18n_main_0384), AppI18n.s(R.string.i18n_search_0008)),
                selectedIndex = tab,
                onSelect = { tab = it },
                modifier = Modifier.padding(horizontal = Dims.screenH),
            )
        }

        when {
            // 一週課表都沒有：分「真的沒排課」與「解析不出來」兩種講法。
            schedule.slots.isEmpty() -> {
                item {
                    HintText(
                        if (schedule.unparsed.isEmpty()) {
                            AppI18n.s(R.string.i18n_tron_0220)
                        } else {
                            AppI18n.s(R.string.i18n_tron_0221)
                        },
                    )
                }
            }

            tab == TAB_WEEK && displayedWeek == null -> {
                item {
                    HintText(AppI18n.s(R.string.i18n_tron_0222))
                }
            }

            tab == TAB_WEEK -> {
                val week = displayedWeek!!
                item { TronSection(text = AppI18n.f(R.string.i18n_tron_0223, week), icon = MarkIcon.Schedule) }
                val days = schedule.activeDays
                if (days.isEmpty()) {
                    item { HintText(AppI18n.s(R.string.i18n_tron_0224)) }
                } else {
                    days.forEach { day ->
                        val atDay = schedule.slotsAt(week, day)
                        if (atDay.isEmpty()) return@forEach
                        item { TronSection(text = DAY_NAMES.getOrElse(day - 1) { AppI18n.f(R.string.i18n_tron_0225, day) }, icon = MarkIcon.Course) }
                        infoItems(atDay, key = { "${it.courseId}-${it.periodStart}-${it.weekStart}" }) { slot ->
                            SlotItem(slot, onOpenCourse)
                        }
                    }
                }
            }

            else -> {
                item { TronSection(text = AppI18n.f(R.string.i18n_tron_0226, schedule.slots.size), icon = MarkIcon.Schedule) }
                // 依「星期 → 節次」排，同一天同節次的合併顯示課名。
                schedule.activeDays.forEach { day ->
                    val atDay = schedule.slots.filter { it.dayOfWeek == day }
                    item { TronSection(text = DAY_NAMES.getOrElse(day - 1) { AppI18n.f(R.string.i18n_tron_0225, day) }, icon = MarkIcon.Course) }
                    infoItems(atDay, key = { "${it.courseId}-${it.periodStart}-${it.weekStart}" }) { slot ->
                        SlotItem(slot, onOpenCourse)
                    }
                }
            }
        }

        if (schedule.unparsed.isNotEmpty()) {
            item { TronSection(text = AppI18n.f(R.string.i18n_tron_0227, schedule.unparsed.size), icon = MarkIcon.Warn) }
            infoItems(schedule.unparsed, key = { "${it.first}|${it.second}" }) { (course, raw) ->
                InfoItem(
                    title = course,
                    subtitle = raw,
                    trailingColor = MiuixTheme.colorScheme.error,
                )
            }
            item { HintText(AppI18n.s(R.string.i18n_tron_0228)) }
        }

        item {
            HintText(
                AppI18n.s(R.string.i18n_tron_0229),
            )
        }
        item {
            ActionRow(
                title = AppI18n.s(R.string.i18n_tron_0230),
                subtitle = AppI18n.s(R.string.i18n_tron_0231),
                action = AppI18n.s(R.string.i18n_tron_0006),
                onClick = onOpenWeb,
            )
        }
        item { HintText(AppI18n.s(R.string.i18n_tron_0105)) }
    }
    if (showCalibration) {
        WeekCalibrationDialog(
            initialWeek = displayedWeek ?: 1,
            onDismiss = { showCalibration = false },
            onConfirm = { week ->
                if (week in 1..25) {
                    if (repository.allowsPersistentCalibration) {
                        UiPrefs.calibrateWeek(mondayEpochDay, week, todayEpochDay)
                    } else {
                        demoCalibratedWeek = week
                    }
                }
                tab = TAB_WEEK
                showCalibration = false
            },
        )
    }
}

/** 一格課：課名 + 節次 +（全部檢視時）週次。點進去是課程詳情。 */
@Composable
private fun SlotItem(slot: TronScheduleSlot, onOpenCourse: (Int, String, androidx.compose.ui.layout.LayoutCoordinates?) -> Unit) {
    val colors = MiuixTheme.colorScheme
    var source by remember { androidx.compose.runtime.mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { source = it }
            .clickable { onOpenCourse(slot.courseId, slot.courseName, source) },
    ) {
        Column(modifier = Modifier.padding(Dims.cardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = slot.courseName.ifBlank { AppI18n.s(R.string.i18n_tron_0232) },
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Dims.tight))
                Text(
                    text = slot.periodLabel,
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.primary,
                )
            }
            Spacer(Modifier.height(Dims.tight))
            Text(
                text = slot.weekLabel,
                style = MiuixTheme.textStyles.footnote2,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun WeekCalibrationDialog(initialWeek: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var selected by remember(initialWeek) { mutableIntStateOf(initialWeek.coerceIn(1, 25)) }
    com.muyao.wanzaihyperos.ui.components.WanzaiOverlayDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = AppI18n.s(R.string.i18n_main_0380),
        summary = AppI18n.s(R.string.i18n_tron_0233),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                com.muyao.wanzaihyperos.ui.components.WanzaiTextButton(
                    text = "−",
                    onClick = { selected = (selected - 1).coerceAtLeast(1) },
                )
                Text(
                    text = AppI18n.f(R.string.i18n_data_sched_0018, selected),
                    style = MiuixTheme.textStyles.title3.copy(fontFeatureSettings = Type.tabular),
                    fontWeight = FontWeight.SemiBold,
                )
                com.muyao.wanzaihyperos.ui.components.WanzaiTextButton(
                    text = "+",
                    onClick = { selected = (selected + 1).coerceAtMost(25) },
                )
            }
            HintText(com.muyao.wanzaihyperos.data.schedule.SchoolCalendar.REFERENCE_NOTICE)
            com.muyao.wanzaihyperos.ui.components.WanzaiPaperPrimaryButton(
                text = AppI18n.s(R.string.i18n_main_0405),
                onClick = { onConfirm(selected) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private const val TAB_WEEK = 0

private val DAY_NAMES: List<String> get() = listOf(AppI18n.s(R.string.i18n_data_sched_0019), AppI18n.s(R.string.i18n_data_sched_0020), AppI18n.s(R.string.i18n_data_sched_0021), AppI18n.s(R.string.i18n_demo_0272), AppI18n.s(R.string.i18n_data_sched_0022), AppI18n.s(R.string.i18n_data_sched_0023), AppI18n.s(R.string.i18n_data_sched_0024))
