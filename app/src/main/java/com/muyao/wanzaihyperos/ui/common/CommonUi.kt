package com.muyao.wanzaihyperos.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.ui.components.WanzaiButton
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.ui.design.ai.AiBall
import com.muyao.wanzaihyperos.ui.design.ai.AiBallState
import com.muyao.wanzaihyperos.data.PortalApp
import com.muyao.wanzaihyperos.ui.design.AppCard
import com.muyao.wanzaihyperos.ui.design.DelayedLoading
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 「展示用数据」显式标注条。
 *
 * 方案的硬性规定：**示例数据不得冒充真实数据**。A1 全是示例，
 * 所以首页/应用/消息三页顶部都挂这一条，说清「这些数字不是学校服务器的」。
 * 颜色用 `tertiaryContainer`（信息角色），不是 error —— 它不是故障。
 */
@Composable
fun DemoBanner(
    text: String = AppI18n.s(R.string.i18n_ui_0027),
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(Dims.containerCorner))
            .background(colors.tertiaryContainer)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = MiuixIcons.Info,
            contentDescription = null,
            tint = colors.onTertiaryContainer,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            color = colors.onTertiaryContainer,
        )
    }
}

/** 数据新鲜度提示（例如「12 分钟前更新」）。用于说明数字有多新。 */
@Composable
fun FreshnessNote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote2,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = modifier.padding(horizontal = 28.dp, vertical = 2.dp),
    )
}

/**
 * 公里数：一位小数，整数去掉 .0，免得「已跑 4.0 公里」看着像精度丢失。
 *
 * 住在 ui/common 而不是 ui/szty：首页那张「校园跑」卡与数智体育整页写的是同一个数，
 * 两处各留一份实现的话，迟早一边改成 .0 一边不改。
 */
fun kmText(v: Double): String {
    val rounded = Math.round(v * 10.0) / 10.0
    return if (rounded == Math.floor(rounded)) {
        rounded.toInt().toString()
    } else {
        String.format("%.1f", rounded)
    }
}

/**
 * 页面级状态视图：加载中 / 空 / 错误 / 离线 / 登录失效 / 数据过期。
 *
 * 方案要求「必须覆盖 加载中 / 空 / 错误 / 离线 / 数据过期 / 登录失效」，
 * 这里把它们做成**一个显式枚举**而不是若干个 boolean ——
 * 否则「空」与「还没加载完」会被同一个 `isLoading=false` 混起来，
 * 出现「加载失败却显示『暂无数据』」这种替服务器撒谎的界面。
 */
enum class PageState {
    /** 首次加载中（还没有任何内容可显示）。 */
    Loading,

    /** 加载成功且有内容。 */
    Content,

    /** 加载成功但结果为空（服务端明确说没有）。 */
    Empty,

    /** 取数失败：网络不可达或服务端异常。 */
    Error,

    /** 离线：有上次的数据可显示，但已不新鲜。 */
    Offline,

    /** 数据过期：显示的是缓存，需要提示更新时间。 */
    Stale,

    /** 登录态失效：必须重新登录，且**不能**显示成 0 或空。 */
    SessionExpired,
}

/**
 * 状态占位视图。[onRetry] 为 null 时不画重試按钮（例如「登录失效」应引导去登录）。
 *
 * 文案纪律：说人话、不说内部接口名，并且纠正「未知当 0」——
 * 「取不到」必须与「没有」分开说（这是 Flutter 版业主提过的原始问题）。
 */
@Composable
fun StatePlaceholder(
    state: PageState,
    modifier: Modifier = Modifier,
    detail: String? = null,
    onRetry: (() -> Unit)? = null,
    onAction: (() -> Unit)? = null,
    actionLabel: String? = null,
) {
    val colors = MiuixTheme.colorScheme
    // 重試按鈕的文字要走資源（docs/COPY-TERMS.md §2：術語全倉一致）。
    val ctx = androidx.compose.ui.platform.LocalContext.current
    if (state == PageState.Content) return

    // ★ 載入中走**延遲 spinner**（規範 §10：超過 1.5s 才顯示，更快就別閃）。
    //
    // 為什麼不讓下面的 Column 統一處理：
    // 延遲機制需要自己的 LaunchedEffect 與「什麼都不畫」的分支，
    // 混進那個 Column 會讓它多一個「有時整塊不存在」的狀態，
    // 反而不好推理。分開之後語義清楚：載入中 = 交給 DelayedLoading，
    // 其它狀態 = 走下面的通用外殼。
    if (state == PageState.Loading) {
        DelayedLoading(loading = true, modifier = modifier)
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 返工总单 B2：空态先画脸。
        //
        // 原来所有空态都是「一个 28dp 的 Info 图标 + 一句标题」—— 与任何别的
        // Android 应用的空态没有区别，小球只在有内容时才出现，等于「核心化」
        // 只发生在成功路径上。稿的空态是**球先说一句话**，图标不是主体。
        //
        // 用 44dp 这一档（AiBall.DIAMETER_PAGE）：空态里的球是「在说话」，
        // 不是首页那颗 96dp 的主角，不该抢走标题的注意力。
        AiBall(
            state = when (state) {
                PageState.Empty, PageState.Stale -> AiBallState.Idle
                PageState.Error, PageState.Offline, PageState.SessionExpired -> AiBallState.Error
                else -> AiBallState.Idle
            },
            diameter = AiBall.DIAMETER_PAGE,
            hitSlop = AiBall.INLINE_SLOP,
            stateDescription = titleFor(state) + "\n" + (detail ?: detailFor(state)),
        )

        Text(
            text = titleFor(state),
            style = MiuixTheme.textStyles.body1,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )

        val line = detail ?: detailFor(state)
        if (line.isNotEmpty()) {
            Text(
                text = line,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
        }

        if (onRetry != null) {
            WanzaiButton(onClick = onRetry, prominent = true, modifier = Modifier.padding(top = 4.dp)) {
                androidx.compose.material3.Text(text = ctx.getString(R.string.action_retry))
            }
        }
        if (onAction != null && actionLabel != null) {
            WanzaiTextButton(text = actionLabel, onClick = onAction, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/**
 * 狀態標題。
 *
 * ## 文案紀律（規範 §12）
 *
 * 1. **繁體**（專案 UI 就是繁體；機器轉換會留錯，所以下面是手寫的）；
 * 2. 陳述句、**無感嘆號、無 emoji**；
 * 3. **不指責使用者**（「網絡不可達」而不是「你的網絡有問題」）；
 * 4. 標題只講**發生了什麼**，下一步交給 [detailFor]。
 */
@Composable
private fun titleFor(state: PageState): String {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    return when (state) {
    PageState.Loading -> ctx.getString(R.string.state_loading)
    PageState.Empty -> ctx.getString(R.string.state_empty_title)
    PageState.Error -> ctx.getString(R.string.state_error_title)
    PageState.Offline -> ctx.getString(R.string.state_offline_title)
    PageState.Stale -> ctx.getString(R.string.state_stale_title)
    PageState.SessionExpired -> ctx.getString(R.string.state_session_expired_title)
    PageState.Content -> ""
    }
}

/**
 * 狀態說明。
 *
 * ## 規範 §10：「文案結構固定為『發生了什麼 + 下一步做什麼』」
 *
 * 「只寫『載入失敗』 = 沒做設計」—— 所以下面每一條都有**下一步**。
 *
 * ## 為什麼 [PageState.Empty] 要特別寫「不是載入失敗」
 *
 * 這是本專案反覆栽的坑（B18 那次界面顯示「沒有查到考試安排」而其實取數失敗）。
 * 「空」與「失敗」在界面上長得一樣，但**使用者的下一步完全不同**：
 * 空 → 沒事了；失敗 → 該重試。
 * 所以這裡明確寫出「服務端明確返回了空結果」，讓使用者知道不必重試。
 */
@Composable
private fun detailFor(state: PageState): String {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    return when (state) {
    PageState.Loading -> ""
    PageState.Empty -> ctx.getString(R.string.state_empty_detail)
    PageState.Error -> ctx.getString(R.string.state_error_detail)
    PageState.Offline -> ctx.getString(R.string.state_offline_detail)
    PageState.Stale -> ctx.getString(R.string.state_stale_detail)
    PageState.SessionExpired -> ctx.getString(R.string.state_session_expired_detail)
    PageState.Content -> ""
    }
}

fun listStateDescription(subject: String, state: com.muyao.wanzaihyperos.data.ListState<*>): String = when (state) {
    is com.muyao.wanzaihyperos.data.ListState.FirstLoad -> AppI18n.f(R.string.i18n_ui_0028, subject)
    is com.muyao.wanzaihyperos.data.ListState.SessionExpired -> AppI18n.f(R.string.i18n_ui_0029, subject)
    is com.muyao.wanzaihyperos.data.ListState.Failed -> AppI18n.f(R.string.i18n_ui_0030, subject)
    is com.muyao.wanzaihyperos.data.ListState.Empty -> when {
        state.meta.refreshing -> AppI18n.f(R.string.i18n_ui_0031, subject)
        state.meta.lastRefreshError != null -> AppI18n.f(R.string.i18n_ui_0032, subject)
        else -> AppI18n.f(R.string.i18n_ui_0033, subject)
    }
    is com.muyao.wanzaihyperos.data.ListState.Content -> when {
        state.meta.refreshing -> AppI18n.f(R.string.i18n_ui_0031, subject)
        state.meta.lastRefreshError != null -> AppI18n.f(R.string.i18n_ui_0032, subject)
        state.meta.loadingMore -> AppI18n.s(R.string.i18n_ui_0034)
        else -> AppI18n.f(R.string.i18n_ui_0035, subject)
    }
}

/** 非宫格场景的一行应用（列表用）。 */
@Composable
fun AppRow(
    app: PortalApp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    AppCard(
        modifier = modifier,
        onClick = onClick,
        onLongPress = onLongClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    // ★ 規範 §5：交互件／圖示底一律**全圓**。
                    //   36dp 上套 12 的方圓角，在小尺寸下看起來像「被削過」；
                    //   全圓（CircleShape）才是 iOS 觀感。
                    .clip(CircleShape)
                    .background(app.effectiveTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = app.icon,
                    contentDescription = null,
                    tint = app.effectiveTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MiuixTheme.textStyles.body1,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = app.subtitle ?: app.system.label
                Text(
                    text = sub,
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (app.needsCampusNetwork) {
                Text(
                    text = AppI18n.s(R.string.i18n_ui_0036),
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantActions,
                    fontWeight = FontWeight.Normal,
                )
            }
        }
    }
}

/** 小色块（用于状态点/未读点）。 */
@Composable
fun Dot(color: Color, size: Int = 8, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(RoundedCornerShape(50))
            .background(color),
    )
}
