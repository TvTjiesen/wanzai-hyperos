package com.muyao.wanzaihyperos.ui.cjh52

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.muyao.wanzaihyperos.data.cjh52.CampusLabourRepository
import com.muyao.wanzaihyperos.data.cjh52.Cjh52ActionResult
import com.muyao.wanzaihyperos.data.cjh52.LabourDetail
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton
import com.muyao.wanzaihyperos.ui.design.Type
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LabourDetailSheet(
    labour: LabourDetail,
    repository: CampusLabourRepository,
    onOpenWeb: (String) -> Unit,
    onChanged: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var detail by remember(labour.id) { mutableStateOf(labour) }
    var isRegistered by remember(labour.id) { mutableStateOf<Boolean?>(null) }
    var busy by remember(labour.id) { mutableStateOf(false) }
    var confirmAction by remember(labour.id) { mutableStateOf(false) }
    var actionMessage by remember(labour.id) { mutableStateOf<String?>(null) }
    var actionOk by remember(labour.id) { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(labour.id) {
        val detailTask = async { repository.fetchDetail(labour.id).getOrNull() }
        val registrationTask = async { repository.fetchIsRegistered(labour.id).getOrNull() }
        detailTask.await()?.let { detail = it }
        isRegistered = registrationTask.await()
    }
    val colors = MiuixTheme.colorScheme
    val registered = isRegistered == true
    val ended = detail.state == "ended" || detail.state == "cancelled"
    val pastDeadline = !ended && !registered && (detail.deadlineMillis?.let { it in 1 until System.currentTimeMillis() } == true)
    val status = when {
        registered -> "已报名"
        ended -> "已结束"
        pastDeadline -> "已截止"
        else -> "可报名"
    }
    val statusColor = when {
        registered -> Color(0xFF1E8E5A)
        ended || pastDeadline -> colors.onSurfaceVariantSummary
        else -> colors.primary
    }
    val title = detail.name.ifBlank { labour.name }
    val canRegister = !ended && !pastDeadline && !busy
    val displayTime = listOfNotNull(detail.startMillis, detail.endMillis).map(::formatLabourMillis).filter { it.isNotBlank() }.joinToString(" – ")

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.9f).clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(colors.surface).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Text(title, modifier = Modifier.weight(1f), fontSize = Type.title, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                    StatusPill(status, statusColor)
                }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailLine("时间", displayTime)
                    DetailLine("地点", detail.address)
                    val count = detail.registeredCount?.toString() ?: "—"
                    DetailLine("名额", "${count} / ${detail.capacity?.toString() ?: "—"}")
                    DetailLine("报名截止", detail.deadlineMillis?.let(::formatLabourMillis).orEmpty())
                    if (detail.content.isNotBlank()) {
                        HairlineDivider()
                        SelectionContainer { Text(detail.content, modifier = Modifier.fillMaxWidth(), fontSize = Type.body, lineHeight = Type.body * 1.45f, color = colors.onSurface) }
                    }
                }
                FeedbackBanner(actionMessage, actionOk)
                if (registered) {
                    CancelActionPill(!busy) { confirmAction = true }
                } else {
                    ActionPill("立即报名", colors.primary, canRegister) { confirmAction = true }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WanzaiTextButton("去原站打开", { onOpenWeb("https://cjh52.hzcu.edu.cn/labour/labourDetail?id=${labour.id}") }, modifier = Modifier.weight(1f).heightIn(min = 46.dp))
                    WanzaiTextButton("关闭", onDismiss, modifier = Modifier.weight(1f).heightIn(min = 46.dp))
                }
            }
        }
    }
    if (confirmAction) {
        Dialog(onDismissRequest = { confirmAction = false }) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surface).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (registered) "确认取消报名？" else "确认报名？", fontSize = Type.title, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Text(title, fontSize = Type.summary, color = colors.onSurfaceVariantSummary)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WanzaiTextButton("返回", { confirmAction = false }, modifier = Modifier.weight(1f).heightIn(min = 46.dp))
                    val confirmColor = if (registered) colors.error else colors.primary
                    Box(Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(999.dp)).background(confirmColor)
                        .clickable(enabled = !busy, role = Role.Button) {
                            confirmAction = false
                            busy = true
                            scope.launch {
                                val result: Cjh52ActionResult = if (registered) repository.cancelRegister(labour.id) else repository.registerSelf(labour.id)
                                actionMessage = result.message
                                actionOk = result.ok
                                isRegistered = repository.fetchIsRegistered(labour.id).getOrNull()
                                if (result.ok) onChanged()
                                busy = false
                            }
                        }, contentAlignment = Alignment.Center) {
                        Text(if (registered) "确认取消" else "确认报名", fontSize = Type.body, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}

private fun formatLabourMillis(millis: Long): String = runCatching {
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(millis))
}.getOrDefault("")

@Composable
private fun StatusPill(text: String, color: Color) {
    Box(Modifier.clip(RoundedCornerShape(999.dp)).background(color.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, fontSize = Type.caption, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

@Composable
private fun ActionPill(text: String, color: Color, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(999.dp)).background(if (enabled) color else color.copy(alpha = 0.35f))
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, fontSize = Type.body, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

@Composable
private fun CancelActionPill(enabled: Boolean, onClick: () -> Unit) {
    val color = MiuixTheme.colorScheme.error
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(999.dp))
        .background(color.copy(alpha = if (enabled) 0.12f else 0.06f))
        .border(1.dp, color.copy(alpha = if (enabled) 0.30f else 0.16f), RoundedCornerShape(999.dp))
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(com.muyao.wanzaihyperos.data.AppI18n.s(com.muyao.wanzaihyperos.R.string.i18n_notify_cancel_register), fontSize = Type.body, fontWeight = FontWeight.SemiBold, color = color.copy(alpha = if (enabled) 1f else 0.5f))
    }
}

@Composable
private fun FeedbackBanner(message: String?, ok: Boolean) {
    val colors = MiuixTheme.colorScheme
    message?.let {
        val color = if (ok) Color(0xFF1E8E5A) else colors.error
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.28f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(it, fontSize = Type.summary, fontWeight = FontWeight.Medium, color = color)
        }
    }
}

@Composable
private fun HairlineDivider() {
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(0.5.dp).background(MiuixTheme.colorScheme.dividerLine))
}

@Composable
private fun DetailLine(label: String, value: String) {
    if (value.isBlank()) return
    val colors = MiuixTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(label, fontSize = Type.summary, color = colors.onSurfaceVariantSummary, modifier = Modifier.width(68.dp).padding(top = 1.dp))
        Text(value, fontSize = Type.body, color = colors.onSurface, modifier = Modifier.weight(1f))
    }
}
