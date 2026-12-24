package com.muyao.wanzaihyperos.ui.web

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.app.AppGraph
import com.muyao.wanzaihyperos.nav.Route
import com.muyao.wanzaihyperos.nav.WebTarget
import com.muyao.wanzaihyperos.ui.design.ThemedScaffold
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import top.yukonga.miuix.kmp.basic.Icon
import com.muyao.wanzaihyperos.ui.components.WanzaiIconButton
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton as TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

@Composable
fun WebTargetPage(app: AppGraph, route: Route.Web, onExit: () -> Unit) {
    // Ordinary remember only: neither a lease nor the resulting credential URL is saveable.
    val lease = remember(app, route) { WebDisplayLease(app.accountEpoch) }
    val revision by app.accountRevision.collectAsState()
    var credentialRevision by remember(app) { mutableStateOf(app.tronclassSession.credentialRevision()) }
    val isTronRoute = route.target.kind == WebTarget.Kind.TRONCLASS_ROUTE
    val usesTronSession = route.target.kind == WebTarget.Kind.TRONCLASS || isTronRoute
    DisposableEffect(app, route.target.kind) {
        val listener = { credentialRevision = app.tronclassSession.credentialRevision() }
        if (usesTronSession) app.tronclassSession.addListener(listener)
        onDispose { app.tronclassSession.removeListener(listener) }
    }
    var resolvedUrl by remember(lease) { mutableStateOf<String?>(null) }
    var loading by remember(lease) { mutableStateOf(true) }
    var retry by remember(lease) { mutableStateOf(0) }
    val current = lease.isCurrent()

    LaunchedEffect(lease, retry, revision, credentialRevision) {
        resolvedUrl = null
        loading = true
        try {
            if (lease.isCurrent() && route.target.kind != WebTarget.Kind.BLOCKED) {
                app.runTracked(lease.generation!!) {
                    val resolveRoute = if (isTronRoute) {
                        route.copy(target = WebTarget.tronclass())
                    } else route
                    val url = resolveWebTarget(app, resolveRoute, lease)
                    currentCoroutineContext().ensureActive()
                    lease.publish { resolvedUrl = url }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Fixed copy only: exception messages and addresses may contain credentials.
        } finally {
            loading = false
        }
    }

    val url = resolvedUrl
    if (current && url != null) {
        WebShellPage(
            title = route.title,
            url = url,
            onExit = onExit,
            loadInitialUrl = { view, address -> lease.publish { view.loadUrl(address) } },
            publishWebAction = lease::publish,
            onReload = if (route.target.kind in setOf(WebTarget.Kind.CJH52, WebTarget.Kind.PORTAL_TEMP)) {
                { resolvedUrl = null; loading = true; retry++ }
            } else null,
            postBootUrl = if (isTronRoute) route.target.address else null,
        )
    } else {
        ThemedScaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                SmallTopAppBar(
                    title = route.title,
                    color = Color.Transparent,
                    navigationIcon = {
                        WanzaiIconButton(label = AppI18n.s(R.string.action_back), onClick = onExit) {
                            Icon(MiuixIcons.ChevronBackward, null, tint = MiuixTheme.colorScheme.onBackground, modifier = Modifier.size(22.dp))
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(when {
                    route.target.kind == WebTarget.Kind.BLOCKED -> AppI18n.s(R.string.i18n_ui_0081)
                    !current -> AppI18n.s(R.string.i18n_ui_0082)
                    loading -> AppI18n.s(R.string.i18n_ui_0083)
                    else -> AppI18n.s(R.string.i18n_ui_0084)
                })
                if (!loading && current && route.target.kind != WebTarget.Kind.BLOCKED) {
                    TextButton(onClick = { retry++ }, text = AppI18n.s(R.string.action_retry))
                }
                TextButton(onClick = onExit, text = AppI18n.s(R.string.action_back))
            }
        }
    }
}
