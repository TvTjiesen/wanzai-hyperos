package com.muyao.wanzaihyperos.ui.main.pages

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.app.AppGraph
import com.muyao.wanzaihyperos.data.PrefsBackup
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.net.CacheDomain
import com.muyao.wanzaihyperos.ui.AppUiState
import com.muyao.wanzaihyperos.ui.components.WanzaiOverlayDialog
import com.muyao.wanzaihyperos.ui.design.*
import com.muyao.wanzaihyperos.ui.main.pages.redesign.SettingsCacheClearPlan
import com.muyao.wanzaihyperos.ui.main.pages.redesign.settingsCacheSizeLabel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

@Composable
fun PreferencesPage(graph: AppGraph, uiState: AppUiState, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MiuixTheme.colorScheme
    val motion = rememberMotion()
    val list = rememberLazyListState()
    var preview by remember { mutableStateOf<PrefsBackup.Preview?>(null) }
    var result by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var domains by remember { mutableStateOf<List<CacheDomain>?>(null) }
    var cacheExpanded by remember { mutableStateOf(false) }
    var pendingClear by remember { mutableStateOf<SettingsCacheClearPlan?>(null) }
    LaunchedEffect(graph.httpCache) {
        kotlinx.coroutines.delay(220)
        try { domains = withContext(Dispatchers.IO) { graph.httpCache.domains() } }
        catch (cancel: CancellationException) { throw cancel }
        catch (_: Exception) { result = AppI18n.s(R.string.i18n_main_0294) }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null || busy) return@rememberLauncherForActivityResult
        val text = PrefsBackup.export()
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: error("系统没有给出可写的数据流")
                    output.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                }
                result = AppI18n.s(R.string.i18n_main_0295)
            } catch (cancel: CancellationException) { throw cancel }
            catch (failure: Exception) {
                result = if (failure is IllegalStateException && failure.message == "系统没有给出可写的数据流") {
                    AppI18n.s(R.string.i18n_main_0296)
                } else AppI18n.s(R.string.i18n_main_0297)
            }
            finally { busy = false }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null || busy) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri) ?: error("No readable stream")
                    input.use {
                        val bytes = it.readNBytes(PrefsBackup.MAX_BYTES + 1)
                        require(bytes.size <= PrefsBackup.MAX_BYTES)
                        bytes.toString(Charsets.UTF_8)
                    }
                }
                preview = PrefsBackup.parse(text)
                if (preview == null) result = PrefsBackup.lastError ?: AppI18n.s(R.string.i18n_main_0298)
            } catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) { result = AppI18n.s(R.string.i18n_main_0299) }
            finally { busy = false }
        }
    }
    val scrollProgress by com.muyao.wanzaihyperos.ui.design.rememberScrollProgress(list)
    SecondaryScaffold(title = AppI18n.s(R.string.i18n_main_0300), onBack = onBack, scrollProgress = scrollProgress) { padding ->
        LazyColumn(state = list, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(com.muyao.wanzaihyperos.ui.design.Dims.screenH, padding.calculateTopPadding() + 12.dp, com.muyao.wanzaihyperos.ui.design.Dims.screenH, padding.calculateBottomPadding() + com.muyao.wanzaihyperos.ui.design.liquid.pageBottomInsetDp(com.muyao.wanzaihyperos.ui.design.liquid.LocalNavBarVisible.current)), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item(key = "backup") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(AppI18n.s(R.string.i18n_main_0301), fontSize = Type.title, color = colors.onSurface)
                    Text(AppI18n.s(R.string.i18n_main_0302), fontSize = Type.summary, lineHeight = Type.summary * 1.45f, color = if (motion.highContrast) colors.onSurface else colors.onSurfaceVariantSummary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppearanceChoice(AppI18n.s(R.string.i18n_main_0303), false, !busy, Modifier.weight(1f)) { export.launch(PrefsBackup.suggestedFileName()) }
                        AppearanceChoice(AppI18n.s(R.string.i18n_main_0304), false, !busy, Modifier.weight(1f)) { importer.launch(arrayOf("application/json", "text/plain")) }
                    }
                }
            }
            result?.let { message -> item(key = "result") { Text(message, fontSize = Type.summary, lineHeight = Type.summary * 1.45f, color = if (motion.highContrast) colors.onSurface else colors.onSurfaceVariantSummary) } }
            item(key = "local-data") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(AppI18n.s(R.string.i18n_main_0305), fontSize = Type.title, color = colors.onSurface)
                    val totalBytes = domains?.sumOf { it.bytes }
                    AppearanceChoice(AppI18n.f(R.string.i18n_main_0306, totalBytes?.let(::settingsCacheSizeLabel) ?: AppI18n.s(R.string.i18n_main_0307)), cacheExpanded) { cacheExpanded = !cacheExpanded }
                    if (cacheExpanded) {
                        Text(AppI18n.s(R.string.i18n_main_0308), fontSize = Type.summary, lineHeight = Type.summary * 1.45f, color = if (motion.highContrast) colors.onSurface else colors.onSurfaceVariantSummary)
                        domains.orEmpty().forEach { domain ->
                            AppearanceChoice("${domain.name} · ${settingsCacheSizeLabel(domain.bytes)}", false, !busy) {
                                pendingClear = SettingsCacheClearPlan(domain.name, domain.entries, domain.bytes)
                            }
                        }
                        AppearanceChoice(AppI18n.s(R.string.i18n_main_0309), false, !busy && domains != null && domains!!.isNotEmpty()) {
                            pendingClear = SettingsCacheClearPlan(null, domains!!.sumOf { it.entries }, domains!!.sumOf { it.bytes })
                        }
                    }
                }
            }
            if ((context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                item(key = "developer-tools") {
                    AppearanceChoice(AppI18n.s(R.string.i18n_main_0310), false) {
                        runCatching { context.startActivity(android.content.Intent().setClassName(context, "com.muyao.wanzaihyperos.dev.AiBallLabActivity")) }
                            .onFailure { result = AppI18n.s(R.string.i18n_main_0311) }
                    }
                }
            }
        }
    }
    preview?.let { pending ->
        WanzaiOverlayDialog(show = true, onDismissRequest = { preview = null }, title = AppI18n.s(R.string.i18n_main_0312)) {
            Column(Modifier.heightIn(max = 360.dp).then(Modifier), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(pending.lines.size) { index -> val (label, value) = pending.lines[index]; Text("$label：$value", fontSize = Type.summary, lineHeight = Type.summary * 1.45f, color = if (motion.highContrast) colors.onSurface else colors.onSurfaceVariantSummary) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppearanceChoice(AppI18n.s(R.string.i18n_main_0313), false, modifier = Modifier.weight(1f)) { preview = null }
                    AppearanceChoice(AppI18n.s(R.string.i18n_main_0314), true, !busy, Modifier.weight(1f)) {
                        if (busy || preview != pending) return@AppearanceChoice
                        preview = null
                        busy = true
                        scope.launch {
                            try {
                                val count = withContext(Dispatchers.IO) { PrefsBackup.apply(pending) }
                                if (count >= 0) {
                                    com.muyao.wanzaihyperos.ui.syncUiStateFromPrefs(uiState)
                                    MotionPrefs.setReduceTransparency(UiPrefs.reduceTransparency)
                                    MotionPrefs.setRefractsGlass(UiPrefs.glassMode == "liquid")
                                    MotionPrefs.setReduceMotion(UiPrefs.reduceMotion)
                                    MotionPrefs.setHighContrastOverride(UiPrefs.highContrastOverride)
                                }
                                result = if (count >= 0) AppI18n.f(R.string.i18n_main_0315, count) else PrefsBackup.lastError
                            } catch (cancel: CancellationException) { throw cancel }
                            catch (_: Exception) { result = AppI18n.s(R.string.i18n_main_0316) }
                            finally { busy = false }
                        }
                    }
                }
            }
        }
    }
    pendingClear?.let { plan ->
        WanzaiOverlayDialog(show = true, onDismissRequest = { pendingClear = null }, title = plan.title, summary = plan.impactText()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppearanceChoice(AppI18n.s(R.string.i18n_main_0317), false, modifier = Modifier.weight(1f)) { pendingClear = null }
                AppearanceChoice(AppI18n.s(R.string.i18n_main_0318), false, !busy, Modifier.weight(1f)) {
                    if (busy || pendingClear != plan) return@AppearanceChoice
                    pendingClear = null; busy = true
                    scope.launch {
                        try {
                            val next = withContext(Dispatchers.IO) {
                                if (plan.domain == null) graph.httpCache.clearAll() else graph.httpCache.clearDomain(plan.domain)
                                graph.httpCache.domains()
                            }
                            domains = next; result = plan.observedResult(next)
                        } catch (cancel: CancellationException) { throw cancel }
                        catch (_: Exception) { result = AppI18n.s(R.string.i18n_main_0319) }
                        finally { busy = false }
                    }
                }
            }
        }
    }
}
