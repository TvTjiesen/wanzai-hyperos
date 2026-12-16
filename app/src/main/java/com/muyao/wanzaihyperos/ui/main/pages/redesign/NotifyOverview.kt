package com.muyao.wanzaihyperos.ui.main.pages.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.muyao.wanzaihyperos.data.ListMeta
import com.muyao.wanzaihyperos.data.portal.PortalMessageItem
import com.muyao.wanzaihyperos.data.portal.PortalNewsItem
import com.muyao.wanzaihyperos.ui.design.Type
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import top.yukonga.miuix.kmp.basic.Text
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton as TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

internal fun notifySearchRangeLabel(source: String, loaded: Int, matches: Int, hasMore: Boolean): String =
    if (matches == 0) AppI18n.f(R.string.i18n_redesign_0012, source) else AppI18n.f(R.string.i18n_redesign_0013, matches)

internal fun notifyMatchingMessages(items: List<PortalMessageItem>, query: String): List<PortalMessageItem> =
    items.filter { query.isBlank() || it.title.contains(query, ignoreCase = true) ||
        it.message.contains(query, ignoreCase = true) || it.group.contains(query, ignoreCase = true) }

internal fun notifyMatchingNews(items: List<PortalNewsItem>, query: String): List<PortalNewsItem> =
    items.filter { query.isBlank() || it.title.contains(query, ignoreCase = true) }

internal fun notifyFreshnessLabel(meta: ListMeta, zone: ZoneId = ZoneId.systemDefault()): String =
    com.muyao.wanzaihyperos.data.dataFreshnessLabel(meta, zone)

internal fun notifyMessageDateLabel(items: List<PortalMessageItem>, hasMore: Boolean): String {
    val latest = items.mapNotNull { item ->
        runCatching { LocalDate.parse(item.createdDate.trim().take(10)) }.getOrNull()
    }.maxOrNull()
    val date = latest?.toString() ?: AppI18n.s(R.string.i18n_data_tron_0074)
    return AppI18n.f(R.string.i18n_redesign_0014, date)
}

/** Only the already-loaded payload is shown. This component has no repository or read callback. */
@Composable
fun NotifyLocalFullTextSheet(
    message: PortalMessageItem,
    onDismiss: () -> Unit,
    onOpenDetail: (() -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.88f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(colors.surface).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SelectionContainer(Modifier.weight(1f, fill = false)) {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (onOpenDetail == null) {
                            Text(AppI18n.s(R.string.i18n_redesign_0015), fontSize = Type.caption, color = colors.onSurfaceVariantSummary)
                        }
                        Text(message.title.ifBlank { AppI18n.s(R.string.i18n_redesign_0016) }, fontSize = Type.title, fontWeight = Type.weightTitle,
                            color = colors.onSurface, modifier = Modifier.semantics { heading() })
                        Text(AppI18n.f(R.string.i18n_redesign_0017, message.group.ifBlank { AppI18n.s(R.string.i18n_redesign_0018) }), fontSize = Type.caption, color = colors.onSurfaceVariantSummary)
                        Text(AppI18n.f(R.string.i18n_redesign_0019, message.createdDate.ifBlank { AppI18n.s(R.string.i18n_redesign_0020) }), fontSize = Type.caption, color = colors.onSurfaceVariantSummary)
                        if (message.lastUpdateDate.isNotBlank()) {
                            Text(AppI18n.f(R.string.i18n_redesign_0021, message.lastUpdateDate), fontSize = Type.caption, color = colors.onSurfaceVariantSummary)
                        }
                        Text(message.message.ifBlank { AppI18n.s(R.string.i18n_redesign_0022) }, fontSize = Type.body, color = colors.onSurface)
                    }
                }
                if (onOpenDetail != null) {
                    TextButton(AppI18n.s(R.string.i18n_redesign_0023), onClick = onOpenDetail, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp))
                }
                TextButton(AppI18n.s(R.string.i18n_redesign_0024), onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp))
            }
        }
    }
}
