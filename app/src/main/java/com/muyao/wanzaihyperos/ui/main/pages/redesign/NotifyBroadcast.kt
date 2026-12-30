package com.muyao.wanzaihyperos.ui.main.pages.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.portal.PortalBroadcastDetail
import com.muyao.wanzaihyperos.data.portal.PortalBroadcastItem
import com.muyao.wanzaihyperos.data.portal.PortalBroadcastParser
import com.muyao.wanzaihyperos.ui.design.Type
import top.yukonga.miuix.kmp.basic.Text
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton as TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

private const val DEFAULT_BROADCAST_LIMIT = 5

fun LazyListScope.notifyBroadcastItems(
    state: ListState<PortalBroadcastItem>,
    onRefresh: () -> Unit,
    onOpen: (PortalBroadcastItem) -> Unit,
    onAccounts: () -> Unit,
    expanded: Boolean = false,
    onToggleExpanded: (() -> Unit)? = null,
) {
    item(key = "broadcast-header") {
        Text(AppI18n.s(R.string.i18n_net_0029), fontSize = Type.body, fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
    }
    when (state) {
        ListState.FirstLoad -> item(key = "broadcast-loading") { BroadcastHint(AppI18n.s(R.string.i18n_redesign_0001)) }
        ListState.SessionExpired -> item(key = "broadcast-login") {
            BroadcastHint(AppI18n.s(R.string.i18n_main_0269))
            TextButton(AppI18n.s(R.string.i18n_main_0247), onAccounts)
        }
        is ListState.Failed -> item(key = "broadcast-error") {
            BroadcastHint(state.error.userText)
            TextButton(AppI18n.s(R.string.i18n_redesign_0002), onRefresh)
        }
        is ListState.Empty -> item(key = "broadcast-empty") {
            BroadcastHint(if (state.meta.hasRefreshProblem) AppI18n.s(R.string.i18n_redesign_0003) else AppI18n.s(R.string.i18n_redesign_0004))
            TextButton(AppI18n.s(R.string.i18n_redesign_0005), onRefresh)
        }
        is ListState.Content -> {
            // 刷新时间与大胶囊更新按钮已移除，刷新统一由顶栏小球双击或下拉触发；仅在后台刷新失败时诚实提示。
            state.meta.lastRefreshError?.let { error ->
                item(key = "broadcast-refresh-error") {
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(AppI18n.s(R.string.i18n_main_0280), fontSize = Type.body, color = MiuixTheme.colorScheme.error)
                        if (error.userText.isNotBlank()) BroadcastHint(error.userText)
                        TextButton(AppI18n.s(R.string.i18n_main_0281), onRefresh, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
            val shape = RoundedCornerShape(20.dp)
            val collapsible = onToggleExpanded != null && state.items.size > DEFAULT_BROADCAST_LIMIT
            val visibleItems = if (!collapsible || expanded) state.items else state.items.take(DEFAULT_BROADCAST_LIMIT)
            visibleItems.forEach { announcement ->
                item(key = "broadcast-${announcement.id}") {
                    // 系统公告默认页的条目同样是一张玻璃卡，与门户通知/新闻一致。
                    Column(Modifier.fillMaxWidth()
                        .clip(shape)
                        .background(MiuixTheme.colorScheme.surface.copy(alpha = 0.72f))
                        .border(1.dp, MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.6f), shape)
                        .clickable(role = Role.Button, onClickLabel = AppI18n.s(R.string.i18n_redesign_0006)) { onOpen(announcement) }
                        .heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(announcement.title, fontSize = 16.sp, lineHeight = 23.sp, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, color = MiuixTheme.colorScheme.onBackground)
                        if (announcement.description.isNotBlank()) Text(
                            PortalBroadcastParser.plainText(announcement.description), fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                        if (announcement.sendTime.isNotBlank()) BroadcastHint(announcement.sendTime)
                    }
                }
            }
            if (collapsible) {
                item(key = "broadcast-toggle") {
                    val colors = MiuixTheme.colorScheme
                    val pillShape = RoundedCornerShape(999.dp)
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp)
                            .clip(pillShape)
                            .background(colors.primary.copy(alpha = 0.10f))
                            .border(1.dp, colors.primary.copy(alpha = 0.28f), pillShape)
                            .clickable(role = Role.Button) { onToggleExpanded?.invoke() }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = AppI18n.s(if (expanded) R.string.i18n_main_0114 else R.string.i18n_main_0113),
                            fontSize = Type.caption,
                            fontWeight = FontWeight.Medium,
                            color = colors.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotifyBroadcastSheet(
    selected: PortalBroadcastItem,
    state: ListState<PortalBroadcastDetail>,
    onRetry: () -> Unit,
    onAccounts: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.88f)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(colors.surface).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(selected.title, fontSize = Type.title, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                if (selected.sendTime.isNotBlank()) BroadcastHint(selected.sendTime)
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxWidth().heightIn(min = 0.5.dp, max = 0.5.dp).background(colors.dividerLine),
                )
                SelectionContainer(Modifier.weight(1f, fill = false)) {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (state) {
                            ListState.FirstLoad -> BroadcastHint(AppI18n.s(R.string.i18n_redesign_0007))
                            ListState.SessionExpired -> {
                                BroadcastHint(AppI18n.s(R.string.i18n_main_0269))
                                TextButton(AppI18n.s(R.string.i18n_main_0247), onAccounts)
                            }
                            is ListState.Failed -> {
                                BroadcastHint(state.error.userText)
                                TextButton(AppI18n.s(R.string.i18n_redesign_0008), onRetry)
                            }
                            is ListState.Empty -> BroadcastHint(AppI18n.s(R.string.i18n_redesign_0009))
                            is ListState.Content -> {
                                val detail = state.items.firstOrNull { it.item.id == selected.id }
                                if (detail != null) {
                                    Text(PortalBroadcastParser.plainText(detail.content).ifBlank { AppI18n.s(R.string.i18n_redesign_0010) },
                                        fontSize = Type.body, color = colors.onSurface)
                                    if (Regex("<\\s*img\\b", RegexOption.IGNORE_CASE).containsMatchIn(detail.content))
                                        BroadcastHint(AppI18n.s(R.string.i18n_redesign_0011))
                                }
                            }
                        }
                    }
                }
                TextButton(AppI18n.s(R.string.action_close), onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp))
            }
        }
    }
}

@Composable
fun NotifyBroadcastDetailContent(
    selected: PortalBroadcastItem,
    state: ListState<PortalBroadcastDetail>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(selected.title, fontSize = Type.title, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
        if (selected.sendTime.isNotBlank()) BroadcastHint(selected.sendTime)
        when (state) {
            ListState.FirstLoad -> BroadcastHint(AppI18n.s(R.string.i18n_redesign_0007))
            ListState.SessionExpired -> BroadcastHint(AppI18n.s(R.string.i18n_main_0269))
            is ListState.Failed -> {
                BroadcastHint(state.error.userText)
                TextButton(AppI18n.s(R.string.i18n_redesign_0008), onRetry)
            }
            is ListState.Empty -> BroadcastHint(AppI18n.s(R.string.i18n_redesign_0009))
            is ListState.Content -> {
                val detail = state.items.firstOrNull { it.item.id == selected.id }
                if (detail != null) SelectionContainer {
                    Text(PortalBroadcastParser.plainText(detail.content).ifBlank { AppI18n.s(R.string.i18n_redesign_0010) }, fontSize = Type.body, color = colors.onSurface)
                }
            }
        }
    }
}

@Composable
private fun BroadcastHint(text: String) {
    Text(text, fontSize = Type.caption, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
}
