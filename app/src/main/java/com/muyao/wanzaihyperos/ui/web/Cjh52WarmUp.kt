package com.muyao.wanzaihyperos.ui.web

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.http.SslError
import android.util.Log
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.muyao.wanzaihyperos.net.HzcuEndpoints
import java.net.URI
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonPrimitive

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

/**
 * Let the official SPA activate a fresh portal code without accepting an older storage value.
 * Attaches an invisible 1x1 WebView to the live Activity decorView when available so Android 14-17
 * Chromium WebView runs its JS renderer, storage, and SPA boot reliably without throttling.
 */
@SuppressLint("SetJavaScriptEnabled")
internal suspend fun activateCjh52InWebView(
    context: Context,
    url: String,
    expected: String,
    lease: WebDisplayLease,
): Boolean = withContext(Dispatchers.Main) {
    if (!isCjh52Origin(url) || expected.isBlank() || !lease.isCurrent()) {
        Log.w("WanzaiCjh52", "warmup skipped: invalid origin/expected/lease")
        return@withContext false
    }
    val activity = context.findActivityOrNull()?.takeUnless { it.isFinishing || it.isDestroyed }
    val view = WebView(activity ?: context)
    var registration: AutoCloseable? = null
    val hostRoot = activity?.window?.decorView as? ViewGroup
    try {
        registration = WebViewCleanup.register(view) { WebViewCleanup.stop(view) }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, true)
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        @Suppress("DEPRECATION")
        view.settings.databaseEnabled = true
        view.alpha = 0f
        view.isFocusable = false
        view.isClickable = false
        if (hostRoot != null) {
            hostRoot.addView(view, ViewGroup.LayoutParams(1, 1))
        } else {
            view.layout(0, 0, 1, 1)
        }
        view.onResume()
        view.resumeTimers()
        if (!awaitCjh52Document(view, url, lease)) {
            Log.w("WanzaiCjh52", "warmup document load failed/timed out (attached=${hostRoot != null})")
            return@withContext false
        }
        val literal = JsonPrimitive(expected).toString()
        val script = """
            (function() {
                if (location.origin !== '${HzcuEndpoints.CJH52_BASE_URL}') return false;
                try {
                    var expected = $literal;
                    function norm(v) {
                        if (!v) return '';
                        return String(v).trim().replace(/^"+|"+$/g, '');
                    }
                    return norm(localStorage.getItem('token')) === expected ||
                        norm(sessionStorage.getItem('token')) === expected;
                } catch(e) { return false; }
            })()
        """.trimIndent()
        val activated = withTimeoutOrNull(15_000) {
            while (lease.isCurrent() && !WebViewCleanup.isStopped(view) && isCjh52Origin(view.url)) {
                val matches = withTimeoutOrNull(2_000) {
                    suspendCancellableCoroutine<Boolean> { continuation ->
                        view.evaluateJavascript(script) { value ->
                            if (continuation.isActive) continuation.resume(value == "true")
                        }
                    }
                } ?: false
                if (matches && lease.isCurrent() && isCjh52Origin(view.url)) return@withTimeoutOrNull true
                delay(250)
            }
            false
        } ?: false
        if (!activated) {
            Log.w("WanzaiCjh52", "warmup token poll timed out (attached=${hostRoot != null})")
        } else {
            Log.i("WanzaiCjh52", "warmup SPA token confirmed (attached=${hostRoot != null})")
        }
        activated
    } finally {
        (view.parent as? ViewGroup)?.removeView(view)
        try { WebViewCleanup.stop(view) } finally {
            registration?.close()
            view.destroy()
        }
    }
}

private suspend fun awaitCjh52Document(view: WebView, url: String, lease: WebDisplayLease): Boolean =
    withTimeoutOrNull(20_000) {
        suspendCancellableCoroutine { continuation ->
            fun finish(success: Boolean) {
                if (continuation.isActive) continuation.resume(success)
            }
            view.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (!request.isForMainFrame) return false
                    val allowed = lease.isCurrent() && isCjh52Origin(request.url.toString())
                    if (!allowed) {
                        Log.w("WanzaiCjh52", "warmup blocked redirect off origin")
                        finish(false)
                    }
                    return !allowed
                }

                override fun onPageFinished(view: WebView, finishedUrl: String) {
                    // Vue SPA may rewrite query/hash via history.replaceState before onPageFinished;
                    // accept any completed document still on the official cjh52 origin.
                    if (isCjh52Origin(finishedUrl)) {
                        finish(lease.isCurrent())
                    }
                }

                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (request.isForMainFrame) {
                        Log.w("WanzaiCjh52", "warmup main-frame error code=${error.errorCode}")
                        finish(false)
                    }
                }

                override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, error: WebResourceResponse) {
                    if (request.isForMainFrame) {
                        Log.w("WanzaiCjh52", "warmup main-frame http=${error.statusCode}")
                        finish(false)
                    }
                }

                override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                    handler.cancel()
                    if (error.url == view.url || error.url == url) finish(false)
                }
            }
            if (!lease.publish { view.loadUrl(url) }) finish(false)
        }
    } ?: false

internal fun isCjh52Origin(url: String?): Boolean {
    val uri = url?.let { runCatching { URI(it) }.getOrNull() } ?: return false
    return uri.scheme.equals("https", ignoreCase = true) && uri.userInfo == null &&
        uri.host.equals(HzcuEndpoints.CJH52_HOST, ignoreCase = true) && (uri.port == -1 || uri.port == 443)
}
