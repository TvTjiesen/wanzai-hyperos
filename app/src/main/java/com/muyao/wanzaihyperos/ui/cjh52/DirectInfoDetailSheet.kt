package com.muyao.wanzaihyperos.ui.cjh52

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n
import com.muyao.wanzaihyperos.data.cjh52.DirectInfoItem
import com.muyao.wanzaihyperos.data.cjh52.DirectInfoRepository
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton
import com.muyao.wanzaihyperos.ui.design.Type
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DirectInfoDetailSheet(
    item: DirectInfoItem,
    repository: DirectInfoRepository,
    onDismiss: () -> Unit,
) {
    var detail by remember(item.id) { mutableStateOf(item) }
    LaunchedEffect(item.id) {
        repository.fetchDetail(item.id).getOrNull()?.let { detail = it }
    }
    val colors = MiuixTheme.colorScheme
    val pillColor = if (!detail.read) Color(0xFFC27803) else colors.primary
    val pillText = if (!detail.read) {
        AppI18n.s(R.string.i18n_notify_direct_unread)
    } else {
        AppI18n.s(R.string.i18n_notify_src_direct)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.88f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(colors.surface).padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = detail.title.ifBlank { AppI18n.s(R.string.i18n_ui_0021) },
                        modifier = Modifier.weight(1f),
                        fontSize = Type.title,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Box(
                        Modifier.clip(RoundedCornerShape(999.dp))
                            .background(pillColor.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(pillText, fontSize = Type.caption, fontWeight = FontWeight.SemiBold, color = pillColor, maxLines = 1)
                    }
                }
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DirectDetailLine(AppI18n.s(R.string.i18n_notify_meta_publish_time), formatDirectTime(detail.publishTime))
                    DirectDetailLine(AppI18n.s(R.string.i18n_notify_meta_finish_time), formatDirectTime(detail.finishTime))
                    DirectDetailLine(AppI18n.s(R.string.i18n_notify_meta_dept), detail.collegeName)
                    DirectDetailLine(AppI18n.s(R.string.i18n_notify_meta_publisher), detail.userName)
                    DirectDetailLine(AppI18n.s(R.string.i18n_notify_meta_type), detail.noticeTypeName)
                    if (detail.memo.isNotBlank()) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(0.5.dp).background(colors.dividerLine))
                        SelectionContainer {
                            Text(
                                text = detail.memo,
                                modifier = Modifier.fillMaxWidth(),
                                fontSize = Type.body,
                                lineHeight = Type.body * 1.5f,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
                WanzaiTextButton(
                    text = AppI18n.s(R.string.action_close),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                )
            }
        }
    }
}

private fun formatDirectTime(raw: String): String = raw.trim()
    .replace('T', ' ')
    .replace(Regex("\\.\\d+(?:[+-]\\d{2}:?\\d{2}|Z)$"), "")
    .replace(Regex("(?:[+-]\\d{2}:?\\d{2}|Z)$"), "")
    .replace(Regex(":00$"), "")

@Composable
private fun DirectDetailLine(label: String, value: String) {
    if (value.isBlank()) return
    val colors = MiuixTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(label, fontSize = Type.summary, color = colors.onSurfaceVariantSummary, modifier = Modifier.width(68.dp).padding(top = 1.dp))
        Text(value, fontSize = Type.body, color = colors.onSurface, modifier = Modifier.weight(1f))
    }
}
