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
import com.muyao.wanzaihyperos.data.cjh52.Lecture
import com.muyao.wanzaihyperos.data.cjh52.LectureActionResult
import com.muyao.wanzaihyperos.data.cjh52.LectureDetail
import com.muyao.wanzaihyperos.data.cjh52.LectureRegistrationState
import com.muyao.wanzaihyperos.data.cjh52.LectureRepository
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton
import com.muyao.wanzaihyperos.ui.design.Type
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun LectureDetailSheet(
    lecture: Lecture,
    repository: LectureRepository,
    onOpenWeb: (String) -> Unit,
    onChanged: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    var detail by remember(lecture.id) { mutableStateOf<LectureDetail?>(null) }
    var regState by remember(lecture.id) { mutableStateOf<LectureRegistrationState?>(null) }
    var busy by remember(lecture.id) { mutableStateOf(false) }
    var confirmAction by remember(lecture.id) { mutableStateOf(false) }
    var actionMessage by remember(lecture.id) { mutableStateOf<String?>(null) }
    var actionOk by remember(lecture.id) { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(lecture.id) {
        val detailTask = async { repository.fetchDetail(lecture.id).getOrNull() }
        val registrationTask = async { repository.fetchMyRegistration(lecture.id).getOrNull() }
        detail = detailTask.await()
        regState = registrationTask.await()
    }
    val colors = MiuixTheme.colorScheme
    val title = detail?.title?.takeIf { it.isNotBlank() } ?: lecture.title
    val isStandby = regState?.standby == true
    val isRegistered = regState?.registered == true
    val isCancel = isRegistered || isStandby
    val status = when {
        isStandby -> "候补中"
        isRegistered -> "已报名"
        detail?.isCancelled == true -> "已取消"
        else -> lecture.statusLabel
    }
    val statusColor = when {
        isRegistered -> Color(0xFF1E8E5A)
        isStandby -> Color(0xFFC27803)
        detail?.isCancelled == true -> colors.onSurfaceVariantSummary
        else -> colors.primary
    }
    val start = detail?.startLocal?.takeIf { it.isNotBlank() } ?: lecture.startLocal
    val end = detail?.endLocal.orEmpty()
    val address = detail?.address?.takeIf { it.isNotBlank() } ?: lecture.address
    val speaker = listOfNotNull(
        (detail?.speaker?.takeIf { it.isNotBlank() } ?: lecture.speaker).takeIf { it.isNotBlank() },
        (detail?.speakerJob?.takeIf { it.isNotBlank() } ?: lecture.speakerJob).takeIf { it.isNotBlank() },
        detail?.speakerUnit?.takeIf { it.isNotBlank() } ?: lecture.unit.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    val canRegister = !isCancel && detail?.isCancelled != true && !busy && (lecture.registering || detail?.isPublished == true)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.9f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(colors.surface).padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.weight(1f),
                        fontSize = Type.title,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(statusColor.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = status,
                            fontSize = Type.caption,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                            maxLines = 1,
                        )
                    }
                }
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DetailLine("时间", listOf(start, end).filter { it.isNotBlank() }.joinToString(" – "))
                    DetailLine("地点", address)
                    DetailLine("主讲人", speaker)
                    DetailLine("名额", detail?.capacityLabel ?: lecture.capacityLabel)
                    DetailLine("报名截止", detail?.deadlineLocal?.takeIf { it.isNotBlank() } ?: lecture.deadlineLocal)
                    DetailLine("候补截止", detail?.standbyDeadlineLocal.orEmpty())
                    detail?.category?.takeIf { it.isNotBlank() }?.let { DetailLine("类别", it) }
                    val content = listOfNotNull(
                        detail?.speakerResume?.takeIf { it.isNotBlank() },
                        detail?.content?.takeIf { it.isNotBlank() },
                    ).joinToString("\n\n")
                    if (content.isNotBlank()) {
                        Box(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp).height(0.5.dp)
                                .background(colors.dividerLine),
                        )
                        SelectionContainer {
                            Text(content, modifier = Modifier.fillMaxWidth(), fontSize = Type.body, lineHeight = Type.body * 1.45f, color = colors.onSurface)
                        }
                    }
                }
                actionMessage?.let { msg ->
                    val bannerColor = if (actionOk) Color(0xFF1E8E5A) else colors.error
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(bannerColor.copy(alpha = 0.10f))
                            .border(1.dp, bannerColor.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Text(msg, fontSize = Type.summary, fontWeight = FontWeight.Medium, color = bannerColor)
                    }
                }
                val primaryLabel = if (isCancel) { if (isStandby) "取消候补报名" else "取消报名" } else "立即报名"
                if (isCancel) {
                    val cancelColor = colors.error
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(cancelColor.copy(alpha = if (busy) 0.06f else 0.12f))
                            .border(1.dp, cancelColor.copy(alpha = if (busy) 0.16f else 0.30f), RoundedCornerShape(999.dp))
                            .clickable(enabled = !busy, role = Role.Button) { confirmAction = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(primaryLabel, fontSize = Type.body, fontWeight = FontWeight.SemiBold, color = cancelColor.copy(alpha = if (busy) 0.5f else 1f))
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (canRegister) colors.primary else colors.primary.copy(alpha = 0.35f))
                            .clickable(enabled = canRegister, role = Role.Button) { confirmAction = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(primaryLabel, fontSize = Type.body, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WanzaiTextButton(
                        text = "去原站打开",
                        onClick = { onOpenWeb("https://cjh52.hzcu.edu.cn/lecture/LectureDetail?id=${lecture.id}") },
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    )
                    WanzaiTextButton(
                        text = "关闭",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    )
                }
            }
        }
    }
    if (confirmAction) {
        Dialog(onDismissRequest = { confirmAction = false }) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surface).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(if (isCancel) "确认取消报名？" else "确认报名？", fontSize = Type.title, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Text(title, fontSize = Type.summary, color = colors.onSurfaceVariantSummary)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WanzaiTextButton("返回", { confirmAction = false }, modifier = Modifier.weight(1f).heightIn(min = 46.dp))
                    val confirmBg = if (isCancel) colors.error else colors.primary
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(confirmBg)
                            .clickable(role = Role.Button) {
                                confirmAction = false
                                busy = true
                                scope.launch {
                                    val result: LectureActionResult = if (isCancel) repository.cancelRegister(lecture.id) else repository.register(lecture.id)
                                    actionMessage = result.message
                                    actionOk = result.ok
                                    regState = repository.fetchMyRegistration(lecture.id).getOrNull()
                                    if (result.ok) onChanged()
                                    busy = false
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (isCancel) "确认取消" else "确认报名", fontSize = Type.body, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    if (value.isBlank()) return
    val colors = MiuixTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            fontSize = Type.summary,
            color = colors.onSurfaceVariantSummary,
            modifier = Modifier.width(68.dp).padding(top = 1.dp),
        )
        Text(
            text = value,
            fontSize = Type.body,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
