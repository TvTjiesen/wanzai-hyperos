package com.muyao.wanzaihyperos.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.Type
import com.muyao.wanzaihyperos.ui.design.rememberHaptics
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackPage(
    onBack: () -> Unit,
    snapshotProvider: () -> DiagnosticSnapshot,
    onOpenIssues: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val colors = MiuixTheme.colorScheme
    // 不持久化描述或报告，离开页面后释放；不在组合或切换同意开关时采集。
    var category by remember { mutableStateOf("其他") }
    var symptom by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    var snapshot by remember { mutableStateOf<DiagnosticSnapshot?>(null) }
    var status by remember { mutableStateOf("") }
    val report = remember(snapshot, consent, category, symptom) {
        DiagnosticBundle.build(if (consent) snapshot else null, category, symptom)
    }

    AboutSupportScaffold("反馈与诊断", onBack, modifier) {
        SupportHeading("让问题更容易被理解")
        SupportBody("请选择分类并简述复现步骤。请勿填写学号、账号、密码、Cookie 或令牌；诊断不会自动上传，提交前请核对下方脱敏预览。")
        SupportCard {
            SupportHeading("问题分类")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Dims.normal),
                verticalArrangement = Arrangement.spacedBy(Dims.normal)) {
                DiagnosticBundle.issueCategories.forEach { choice ->
                    Text(choice, fontSize = Type.summary,
                        color = if (category == choice) colors.primary else colors.onSurfaceVariantSummary,
                        modifier = Modifier.clip(CircleShape)
                            .background(if (category == choice) colors.primary.copy(alpha = 0.10f) else Color.Transparent)
                            .selectable(selected = category == choice, role = Role.RadioButton,
                                onClick = { category = choice; status = "" })
                            .heightIn(min = Dims.minTouch).padding(Dims.cardPadding))
                }
            }
            TextField(value = symptom, onValueChange = { symptom = it.take(160); status = "" },
                label = AppI18n.s(R.string.i18n_onboard_0003), modifier = Modifier.fillMaxWidth())
        }
        SupportCard {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(Dims.cardCorner))
                    .toggleable(value = consent, role = Role.Switch, onValueChange = {
                        consent = it
                        snapshot = null
                        status = ""
                    }).heightIn(min = Dims.minTouch).padding(vertical = Dims.screenV),
                horizontalArrangement = Arrangement.spacedBy(Dims.cardGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    SupportBody("附加脱敏设备与设置诊断信息")
                    SupportBody(if (consent) "已同意，点击下方按钮后才采集" else "未同意，仅复制问题分类与描述")
                }
                // 整行是单一可访问开关；静态状态指示不引入额外动效或采样。
                Text(if (consent) "开" else "关", fontSize = Type.summary,
                    color = if (consent) colors.primary else colors.onSurfaceVariantSummary,
                    modifier = Modifier.clip(CircleShape)
                        .background(colors.primary.copy(alpha = if (consent) 0.12f else 0.04f))
                        .padding(Dims.loose))
            }
            SupportBody("仅收集版本、设备、芯片、密度和非敏感显示设置，以及受限的内存错误元数据。不读取原始 logcat、凭据或秘密存储。")
            if (consent) {
                SupportAction("生成诊断信息") {
                    runCatching { snapshotProvider() }.fold(
                        onSuccess = { snapshot = it; status = "已生成脱敏预览，请核对后复制" },
                        onFailure = { snapshot = null; status = "暂时无法生成诊断信息；可关闭附加诊断后仅复制问题描述" },
                    )
                }
            }
        }
        SupportHeading("将要复制的完整内容")
        // 透明预览卡：显示同一不可变 report，复制时不再重新采集，保证所见即所得。
        Column(Modifier.fillMaxWidth().border(1.dp, colors.onSurfaceVariantSummary.copy(alpha = 0.20f),
            RoundedCornerShape(Dims.cardCorner)).padding(Dims.cardPadding)) {
            SelectionContainer { SupportBody(report) }
        }
        if (status.isNotBlank()) SupportBody(status)
        SupportAction("复制反馈模板") {
            if (consent && snapshot == null) {
                status = "请先点击“生成诊断信息”并检查预览，再复制报告"
            } else if (copySupportText(context, "脱敏反馈模板", report)) {
                haptics.commit()
                status = "已复制预览中的反馈模板，是否提交由你决定"
            } else status = "复制失败，请稍后重试"
        }
        SupportAction("前往 GitHub Issues 提交") { onOpenIssues() }
        SupportBody("GitHub Issues 可能公开可见。此按钮仅打开提交入口，不会自动附带报告或发送数据。")
    }
}
