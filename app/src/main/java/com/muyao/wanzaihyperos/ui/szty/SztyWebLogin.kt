package com.muyao.wanzaihyperos.ui.szty

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n
import com.muyao.wanzaihyperos.data.szty.SPORT_TOKEN_PREFIX
import com.muyao.wanzaihyperos.data.szty.SztyPasted
import com.muyao.wanzaihyperos.data.szty.parseSztyPaste
import com.muyao.wanzaihyperos.net.SztyClient
import com.muyao.wanzaihyperos.ui.components.WanzaiButton
import com.muyao.wanzaihyperos.ui.design.Dims
import com.muyao.wanzaihyperos.ui.design.Tone
import com.muyao.wanzaihyperos.ui.design.Type
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.concurrent.atomic.AtomicReference

const val SZTY_LOGIN_ENTRY_URL = "https://ty.hzcu.edu.cn/"

/** Host-only policy. Scheme validation is performed separately on every navigation. */
fun isAllowedSztyLoginHost(host: String?): Boolean =
    !host.isNullOrBlank() && host.lowercase().let { it == "hzcu.edu.cn" || it.endsWith(".hzcu.edu.cn") }

/** Extract only a named token and a paired, valid numeric identity from SZTY payload text. */
fun extractSztyCredential(rawToken: String?, rawBodyOrJson: String?, rawStorageJson: String?): SztyPasted {
    val body = rawBodyOrJson.orEmpty()
    val storage = rawStorageJson.orEmpty()
    val parsed = parseSztyPaste(listOfNotNull(rawToken, body).joinToString("\n"))
    val token = parsed.token ?: parseSztyPaste(storage).token
    if (token == null) return SztyPasted(null, null)
    fun explicitId(text: String): Int? {
        val field = Regex("(?i)[\"']?(?:userId|userid|stuId|id)[\"']?\\s*[:=]\\s*[\"']?(\\d{1,9})").find(text)
            ?: return null
        val id = field.groupValues[1].toIntOrNull()?.takeIf { it > 0 } ?: return null
        if (field.groupValues[1].length == 8) return null
        return id
    }
    val id = explicitId(body) ?: explicitId(storage)
    return SztyPasted(token, id)
}

private const val BRIDGE_SCRIPT = """
(function(){
 if(window.__wanzaiSztyInstalled) return; window.__wanzaiSztyInstalled=true;
 function emit(token, body){ try { WanzaiSztyBridge.capture(token||'', body||'', JSON.stringify({local:localStorage,session:sessionStorage})); } catch(e){} }
 try { emit('', JSON.stringify({local:localStorage,session:sessionStorage})); } catch(e){}
 var f=window.fetch; if(f) window.fetch=function(){ var u=arguments[0]; var host=''; try{host=new URL(typeof u==='string'?u:u.url,location.href).hostname;}catch(e){} var p=f.apply(this,arguments); if(host==='ty.hzcu.edu.cn') p.then(function(r){r.clone().text().then(function(t){emit('',t);});}); return p; };
 var xo=XMLHttpRequest.prototype.open, xs=XMLHttpRequest.prototype.send;
 XMLHttpRequest.prototype.open=function(m,u){this.__wzHost='';try{this.__wzHost=new URL(u,location.href).hostname;}catch(e){} return xo.apply(this,arguments);};
 XMLHttpRequest.prototype.send=function(){ if(this.__wzHost==='ty.hzcu.edu.cn') this.addEventListener('load',function(){try{emit('',this.responseText);}catch(e){}}); return xs.apply(this,arguments); };
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SztyWebLoginOverlay(
    onSuccess: (token: String, userId: Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var view by remember { mutableStateOf<WebView?>(null) }
    var finished by remember { mutableStateOf(false) }
    val pendingToken = remember { AtomicReference<String?>(null) }
    val pendingUserId = remember { AtomicReference<Int?>(null) }
    val callback = rememberUpdatedState(onSuccess)
    val closed = rememberUpdatedState(onClose)

    fun tryComplete(web: WebView, token: String?, userId: Int?) {
        if (!token.isNullOrBlank() && token.startsWith(SPORT_TOKEN_PREFIX)) pendingToken.set(token)
        if (userId != null && userId > 0) pendingUserId.set(userId)
        val t = pendingToken.get()
        val u = pendingUserId.get()
        if (t != null && u != null && !finished) {
            web.post {
                if (!finished) {
                    finished = true
                    callback.value(t, u)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            view?.apply {
                stopLoading()
                removeJavascriptInterface("WanzaiSztyBridge")
                loadUrl("about:blank")
                clearHistory()
                destroy()
            }
            view = null
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Dims.screenH, vertical = Dims.tight),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WanzaiButton(onClick = { closed.value() }) { Text("‹", fontSize = Type.title) }
            Text(AppI18n.s(R.string.i18n_onboard_0018), fontSize = Type.title)
            WanzaiButton(onClick = { view?.reload() }) { Text("↻", fontSize = Type.title) }
        }
        Text(
            AppI18n.s(R.string.i18n_onboard_0019),
            color = Tone.warn,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Dims.screenH, vertical = Dims.tight),
            fontSize = Type.summary,
        )
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx ->
                WebView(ctx).also { web ->
                    view = web
                    web.settings.javaScriptEnabled = true
                    web.settings.domStorageEnabled = true
                    web.settings.userAgentString = SztyClient.USER_AGENT
                    CookieManager.getInstance().setAcceptCookie(true)
                    web.addJavascriptInterface(object {
                        @JavascriptInterface
                        fun capture(token: String?, body: String?, storage: String?) {
                            if (finished) return
                            val seedToken = token?.takeIf { it.startsWith(SPORT_TOKEN_PREFIX) } ?: pendingToken.get()
                            val found = extractSztyCredential(seedToken, body, storage)
                            tryComplete(web, found.token ?: seedToken, found.userId)
                        }
                    }, "WanzaiSztyBridge")
                    web.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                            val uri = request.url
                            return uri.scheme != "https" || !isAllowedSztyLoginHost(uri.host)
                        }

                        override fun onPageFinished(v: WebView, url: String?) {
                            if (url?.let { android.net.Uri.parse(it) }?.host == "ty.hzcu.edu.cn") {
                                v.evaluateJavascript(BRIDGE_SCRIPT, null)
                            }
                        }

                        override fun shouldInterceptRequest(v: WebView, request: WebResourceRequest): WebResourceResponse? {
                            if (request.url.host == "ty.hzcu.edu.cn") {
                                val token = request.requestHeaders.entries.firstOrNull { it.key.equals("token", true) }?.value
                                if (token?.startsWith(SPORT_TOKEN_PREFIX) == true) {
                                    tryComplete(v, token, null)
                                }
                            }
                            return super.shouldInterceptRequest(v, request)
                        }
                    }
                    web.loadUrl(SZTY_LOGIN_ENTRY_URL)
                }
            },
        )
    }
}
