package com.muyao.wanzaihyperos.ui.tronclass

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.data.ListMeta
import com.muyao.wanzaihyperos.net.HzcuException
import com.muyao.wanzaihyperos.net.shortErrorText
import com.muyao.wanzaihyperos.ui.design.AppCard
import com.muyao.wanzaihyperos.ui.design.Dims
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.tronclass.TronFeedRepository
import com.muyao.wanzaihyperos.ui.common.PageState
import com.muyao.wanzaihyperos.ui.common.StatePlaceholder
import com.muyao.wanzaihyperos.ui.common.toPageState
import com.muyao.wanzaihyperos.ui.design.AppList
import com.muyao.wanzaihyperos.ui.design.HintText
import com.muyao.wanzaihyperos.ui.design.MarkIcon
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.infoItems
import com.muyao.wanzaihyperos.ui.design.InfoItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 學在城院「**課程動態**」。
 *
 * ### 這一頁是什麼
 *
 * 「最近發生了什麼」：公告 + 待交作業 + 我這學期的課。
 * 它是**合成視圖**（見 [TronFeedRepository] 的註釋）——
 * 學在城院沒有一個叫「動態」的接口，這一頁是把已有資料按意義排在一起。
 *
 * ### ★ 為什麼公告要**按課程分組**
 *
 * 稿上（`screens/tron.png` 的「動態」態、`prototype/secondary.js` 的 activity 分頁）
 * 一行是「**课程公告 · 下次课准备** ／ 交互设计基础 · 11月05日」——
 * 也就是說一條公告在稿上**帶著課程名出現**，而不是一張不分課程的流水帳。
 *
 * 不分組的代價是真的：`/api/org-bulletins` 一次回來全校公告與各課公告，
 * 三年級的學生看「下次课准备」根本不知道是哪門課要準備。
 * 所以這裡按 `courseName` 分（空白的歸到「全校公告」），
 * 每組標題右邊寫這一組有幾條 —— 和稿上 `section(title, meta)` 的排法一致。
 *
 * ### 為什麼用 [AppList] 而不是直接 LazyColumn
 *
 * 那個是新的版面框架：它一次套好左右的 `screenH`、上下的 `screenV`、
 * 卡片之間的 `cardGap`。所以這一頁**不需要也不可能**寫錯邊距 ——
 * 這也是為後面「整體美化」準備的：改一處，全 App 一起變。
 */
@Composable
fun TronFeedPage(
    repository: TronFeedRepository,
    modifier: Modifier = Modifier,
    onFallbackToWeb: (() -> Unit)? = null,
) {
    val state by repository.state.collectAsState()
    val pageState = state.toPageState()
    val content = state as? ListState.Content
    val feed = content?.items?.firstOrNull()
    val failures = listOfNotNull(
        feed?.bulletinsError?.let { TronSourceFailure(AppI18n.s(R.string.i18n_data_tron_0006), it) },
        feed?.todosError?.let { TronSourceFailure(AppI18n.s(R.string.i18n_tron_0235), it) },
        feed?.coursesError?.let { TronSourceFailure(AppI18n.s(R.string.i18n_app_0017), it) },
    )
    val meta = content?.meta ?: (state as? ListState.Empty)?.meta ?: ListMeta()
    val hasProblem = tronHasPartialProblem(meta, failures)

    LaunchedEffect(Unit) {
        if (state is ListState.FirstLoad) repository.refresh()
    }

    if ((feed == null || feed.isEmpty) && !hasProblem) {
        StatePlaceholder(
            state = if (feed?.isEmpty == true) PageState.Empty else pageState,
            modifier = modifier,
            detail = if (feed?.isEmpty == true || pageState == PageState.Empty) AppI18n.s(R.string.i18n_tron_0255) else null,
            onAction = onFallbackToWeb,
            actionLabel = if (onFallbackToWeb != null) AppI18n.s(R.string.i18n_cjh_0013) else null,
        )
        return
    }

    if (feed == null) {
        AppList(modifier = modifier) {
            item { TronPartialNotice(meta, failures, repository::refresh) }
            item { HintText(AppI18n.s(R.string.i18n_tron_0256)) }
        }
        return
    }

    // 公告按課程分組：空白課程名的（全校公告）排最後 —— 各課的更具體，該先看到。
    val bulletinGroups = feed.bulletins
        .groupBy { it.courseName.trim() }
        .toList()
        .sortedBy { (name, _) -> if (name.isEmpty()) 1 else 0 }
        .map { (name, items) -> name.ifEmpty { AppI18n.s(R.string.i18n_tron_0257) } to items }

    AppList(modifier = modifier) {
        if (hasProblem) {
            item(key = "feed-partial") { TronPartialNotice(meta, failures, repository::refresh) }
        }
        if (feed.isEmpty) {
            item(key = "feed-unconfirmed") {
                HintText(AppI18n.s(R.string.i18n_tron_0256))
            }
        }
        // ── 課堂動態：稿上這一組叫「课堂动态／公告与待交」 ─────────────────
        item(key = "feed-head") {
            TronSection(
                text = AppI18n.s(R.string.i18n_tron_0258),
                icon = MarkIcon.Message,
                trailing = {
                    Text(
                        text = AppI18n.s(R.string.i18n_tron_0259),
                        fontSize = Type.caption,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                },
            )
        }

        bulletinGroups.forEach { (courseName, list) ->
            item(key = "bulletin-head-$courseName") {
                TronSection(
                    text = AppI18n.f(R.string.i18n_tron_0260, courseName),
                    icon = MarkIcon.Pin,
                    trailing = {
                        Text(
                            text = AppI18n.f(R.string.i18n_tron_0261, list.size),
                            fontSize = Type.caption,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            // 分组条数会随课程数变化，走等宽数字，否则右端会左右跳（#41）。
                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = Type.tabular),
                        )
                    },
                )
            }
            // 一條公告一張卡：標題 + 課程/作者/時間 + 正文（最多 6 行）。
            // 稿上這一行右邊還有「›」，但公告在這一頁**點不開**（沒有公告詳情接口），
            // 所以不畫那個箭頭 —— 畫了就是騙人點。
            infoItems(list, key = { it.id }) { b ->
                InfoItem(
                    title = b.title.ifBlank { AppI18n.s(R.string.i18n_tron_0047) },
                    subtitle = listOfNotNull(
                        b.authorName.takeIf { it.isNotBlank() },
                        b.createdAtLocal,
                    ).joinToString("　"),
                    // 未讀與已讀分得出來，且不只靠顏色：文字寫出來。
                    trailing = when (b.isRead) {
                        false -> AppI18n.s(R.string.i18n_tron_0262)
                        true -> AppI18n.s(R.string.i18n_tron_0263)
                        null -> null
                    },
                    trailingColor = if (b.isRead == false) {
                        MiuixTheme.colorScheme.primary
                    } else {
                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                    },
                    body = b.plainText.takeIf { it.isNotBlank() },
                    bodyMaxLines = 6,
                )
            }
        }

        if (feed.todos.isNotEmpty()) {
            item(key = "todo-head") {
                TronSection(
                    text = AppI18n.f(R.string.i18n_tron_0264, feed.todos.size),
                    icon = MarkIcon.Todo,
                    trailing = {
                        Text(
                            text = AppI18n.s(R.string.i18n_tron_0245),
                            fontSize = Type.caption,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                )
            }
            // 有截止時間的排前面（近的在前），沒有時間的排後面 ——
            // 不給它們編一個時間，只是不讓它們插隊。
            val ordered = feed.todos.sortedWith(
                compareBy(nullsLast()) { t: com.muyao.wanzaihyperos.data.tronclass.TronTodo -> t.endTimeMillis },
            )
            infoItems(ordered, key = { it.id }) { t ->
                InfoItem(
                    title = t.title.ifBlank { AppI18n.s(R.string.i18n_tron_0265) },
                    subtitle = listOfNotNull(
                        t.courseName.takeIf { it.isNotBlank() },
                        t.localTimeText.takeIf { it.isNotBlank() }?.let { AppI18n.f(R.string.i18n_tron_0266, it) },
                    ).joinToString("　"),
                    trailing = if (t.locked) AppI18n.s(R.string.i18n_tron_0267) else null,
                )
            }
        }

        // 稿上的「我的课」在動態頁也露一截（`feed.courses` 這一塊以前完全沒被畫出來）。
        if (feed.courses.isNotEmpty()) {
            item(key = "course-head") {
                TronSection(
                    text = AppI18n.f(R.string.i18n_tron_0268, feed.courses.size),
                    icon = MarkIcon.Course,
                )
            }
            infoItems(feed.courses, key = { it.id }) { c ->
                InfoItem(
                    title = c.name.ifBlank { AppI18n.s(R.string.i18n_data_sched_0011) },
                    subtitle = c.subtitle.takeIf { it.isNotBlank() },
                )
            }
        }

        item(key = "feed-note") {
            HintText(
                AppI18n.s(R.string.i18n_tron_0269),
            )
        }
    }
}

internal data class TronSourceFailure(val source: String, val error: HzcuException)

internal fun tronHasPartialProblem(meta: ListMeta, failures: List<TronSourceFailure>): Boolean =
    meta.hasRefreshProblem || failures.isNotEmpty()

internal fun tronPartialTimeText(meta: ListMeta, zone: ZoneId = ZoneId.systemDefault()): String {
    val time = meta.updatedAtMillis?.let {
        DateTimeFormatter.ofPattern("MM-dd HH:mm").format(Instant.ofEpochMilli(it).atZone(zone))
    } ?: AppI18n.s(R.string.i18n_tron_0270)
    return AppI18n.f(R.string.i18n_tron_0271, time)
}

internal fun tronSourceEmptyText(source: String, error: HzcuException?, unconfirmed: Boolean): String =
    if (error != null || unconfirmed) AppI18n.f(R.string.i18n_tron_0272, source)
    else AppI18n.f(R.string.i18n_tron_0273, source)

internal suspend fun tronRetryRead(refresh: suspend () -> Unit): String? = try {
    refresh()
    null
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: Exception) {
    AppI18n.f(R.string.i18n_tron_0274, error.shortErrorText())
}

@Composable
internal fun TronPartialNotice(
    meta: ListMeta,
    failures: List<TronSourceFailure>,
    onRetry: suspend () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var retrying by remember { mutableStateOf(false) }
    var retryFailure by remember { mutableStateOf<String?>(null) }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dims.cardPadding)) {
            Text(AppI18n.s(R.string.i18n_tron_0275), style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.error)
            HintText(tronPartialTimeText(meta))
            failures.forEach { failure ->
                HintText(AppI18n.f(R.string.i18n_tron_0276, failure.source, failure.error.shortErrorText()))
            }
            if (failures.isEmpty()) {
                HintText(meta.lastRefreshError?.let { AppI18n.f(R.string.i18n_tron_0277, it.shortErrorText()) }
                    ?: AppI18n.s(R.string.i18n_tron_0278))
            }
            retryFailure?.let { HintText(it) }
            Text(
                text = if (retrying || meta.refreshing) AppI18n.s(R.string.i18n_tron_0279) else AppI18n.s(R.string.i18n_tron_0280),
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(enabled = !retrying && !meta.refreshing, role = Role.Button,
                        onClickLabel = AppI18n.s(R.string.i18n_tron_0281)) {
                        if (retrying || meta.refreshing) return@clickable
                        retrying = true
                        retryFailure = null
                        scope.launch {
                            try { retryFailure = tronRetryRead(onRetry) }
                            finally { retrying = false }
                        }
                    }.padding(vertical = 12.dp),
            )
        }
    }
}