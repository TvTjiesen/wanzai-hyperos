package com.muyao.wanzaihyperos.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n
import com.muyao.wanzaihyperos.ui.components.WanzaiButton
import com.muyao.wanzaihyperos.ui.design.*
import com.muyao.wanzaihyperos.ui.main.pages.redesign.SettingsGroupTitle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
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
    var category by remember { mutableStateOf(DiagnosticBundle.issueCategories.last()) }
    var symptom by remember { mutableStateOf("") }
    var includeDiagnostics by remember { mutableStateOf(true) }
    var snapshot by remember { mutableStateOf<DiagnosticSnapshot?>(null) }
    var expanded by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val report = remember(snapshot, includeDiagnostics, category, symptom) {
        DiagnosticBundle.build(if (includeDiagnostics) snapshot else null, category, symptom)
    }
    fun captureIfNeeded() {
        if (includeDiagnostics && snapshot == null) runCatching { snapshotProvider() }
            .onSuccess { snapshot = it }.onFailure { status = "暂时无法生成诊断信息" }
    }
    val scroll = rememberScrollState()
    val veil by rememberScrollProgress(scroll)
    SecondaryScaffold(
        title = AppI18n.s(R.string.i18n_onboard_0010),
        onBack = onBack,
        scrollProgress = veil,
        modifier = modifier,
    ) { inner ->
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            WanzaiCenteredContent(
                Modifier.padding(inner).padding(horizontal = Dims.screenH, vertical = Dims.screenV),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Dims.cardGap)) {
            SettingsGroupTitle("问题类型与描述")
            GlasmioGroupedList(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(Dims.cardPadding), verticalArrangement = Arrangement.spacedBy(Dims.loose)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Dims.normal), verticalArrangement = Arrangement.spacedBy(Dims.normal)) {
                        DiagnosticBundle.issueCategories.forEach { choice ->
                            val active = category == choice
                            Text(choice, fontSize = Type.summary, color = if (active) colors.primary else colors.onSurfaceVariantSummary,
                                modifier = Modifier.clip(CircleShape).background(if (active) colors.primary.copy(alpha = 0.12f) else colors.surface)
                                    .selectable(selected = active, role = Role.RadioButton, onClick = { category = choice })
                                    .heightIn(min = Dims.minTouch).padding(horizontal = Dims.cardPadding, vertical = Dims.tight))
                        }
                    }
                    TextField(value = symptom, onValueChange = { symptom = it.take(DiagnosticBundle.MAX_FIELD_CHARS) },
                        label = AppI18n.s(R.string.i18n_onboard_0003), modifier = Modifier.fillMaxWidth())
                }
            }
            SettingsGroupTitle("脱敏环境信息")
            GlasmioGroupedList(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(Dims.cardPadding), verticalArrangement = Arrangement.spacedBy(Dims.normal)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(AppI18n.s(R.string.i18n_onboard_0014), fontSize = Type.summary, modifier = Modifier.weight(1f))
                        PillSwitch(checked = includeDiagnostics, label = AppI18n.s(R.string.i18n_onboard_0014)) {
                            includeDiagnostics = !includeDiagnostics
                            if (!includeDiagnostics) snapshot = null else captureIfNeeded()
                        }
                    }
                    Text(AppI18n.s(R.string.i18n_onboard_0015), fontSize = Type.summary, color = colors.primary,
                        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded; if (expanded) captureIfNeeded() }.padding(vertical = Dims.normal))
                    if (expanded) {
                        captureIfNeeded()
                        SelectionContainer { Text(report, fontSize = Type.summary, lineHeight = Type.summary * 1.5f) }
                    }
                }
            }
            if (status.isNotBlank()) Text(status, fontSize = Type.summary, color = colors.error)
            WanzaiButton(onClick = {
                captureIfNeeded()
                val finalReport = DiagnosticBundle.build(if (includeDiagnostics) snapshot ?: runCatching { snapshotProvider() }.getOrNull() else null, category, symptom)
                if (copySupportText(context, "脱敏反馈", finalReport)) { haptics.success(); onOpenIssues() }
            }, modifier = Modifier.fillMaxWidth(), prominent = true) { Text(AppI18n.s(R.string.i18n_onboard_0016)) }
            Text(AppI18n.s(R.string.i18n_onboard_0017), fontSize = Type.summary, color = colors.primary,
                modifier = Modifier.fillMaxWidth().pressScaleFeedback().clickable {
                    captureIfNeeded()
                    if (copySupportText(context, "脱敏反馈", report)) haptics.commit()
                }.padding(Dims.cardPadding))
                }
            }
        }
    }
}
