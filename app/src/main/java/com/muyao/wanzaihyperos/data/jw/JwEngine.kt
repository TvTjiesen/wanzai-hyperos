package com.muyao.wanzaihyperos.data.jw

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 教務系統的**引擎**：用一個（對使用者不可見的）WebView 維持會話，並在裡面取資料。
 *
 * ## ★ 為什麼一定要有 WebView，不能純 HTTP
 *
 * 這是真機實測的結論（`docs/B18-JW-PROBE.txt`），不是偏好：
 *
 * | 做法 | 結果 |
 * |------|------|
 * | 純 HTTP POST 登入（RSA 加密正確） | **失敗** —— 回應只有 `route` cookie，**沒有 `JSESSIONID`** |
 * | 用 WebView 載入登入頁、填欄位、觸發它自己的登入按鈕 | **成功** —— 產生 `JSESSIONID`，功能頁正常 |
 * | 之後在同一個 WebView 裡 `fetch` 資料介面 | **成功**，回 JSON |
 *
 * 也就是說：**它的登入處理器會做純 HTTP 做不到的事**（產生那個 session）。
 * 所以我們不重寫登入，而是**讓它自己的網頁做登入**，我們只負責觸發與讀結果。
 *
 * ## ★ 兩個登入上下文（少一個就只有首頁能看）
 *
 * ```
 * /xtgl/login_slogin.html          ← 入口首頁
 * /jwglxt/xtgl/login_slogin.html   ← 功能頁所在（**必須也登入**）
 * ```
 *
 * 只登入前者時，首頁正常（姓名／選單／通知都在），
 * 但**所有功能頁一律 302 回登入頁** —— 這是我卡了一整輪的原因。
 *
 * ## 執行緒
 *
 * `evaluateJavascript` 必須在**有 Looper 的執行緒**（主執行緒）呼叫，
 * 所以所有 WebView 操作都 `withContext(Dispatchers.Main)`。
 */
@SuppressLint("SetJavaScriptEnabled")
class JwEngine(private val baseUrl: String = BASE) {

    private var webView: WebView? = null
    private var suspendedHost: WebView? = null
    private var cleanupRegistration: AutoCloseable? = null
    private val work = com.muyao.wanzaihyperos.ui.web.CleanupWorkSet()
    private val transactions = kotlinx.coroutines.sync.Mutex()
    private var boundSession: com.muyao.wanzaihyperos.session.JwSession? = null
    private var credentialRevision = -1L
    private var preparedRevision = -1L
    private var attachmentRevision = 0L
    @Volatile
    private var lastLoadError: String? = null
    @Volatile
    private var activeLoadAbort: (() -> Unit)? = null

    internal val contextRevision: Long get() = attachmentRevision

    internal suspend fun <T> run(action: suspend () -> T): T = work.run {
        transactions.lock()
        try { action() } finally { transactions.unlock() }
    }

    internal fun bind(session: com.muyao.wanzaihyperos.session.JwSession) {
        if (boundSession === session) return
        check(boundSession == null)
        boundSession = session
        credentialRevision = session.credentialRevision()
        session.addListener {
            val current = session.credentialRevision()
            if (current != credentialRevision) {
                credentialRevision = current
                work.cancelAll()
            }
        }
    }

    internal suspend fun prepareCredential(revision: Long) {
        if (preparedRevision == revision) return
        kotlinx.coroutines.withTimeoutOrNull(3_500L) {
            withContext(Dispatchers.Main) {
                webView?.stopLoading()
                val cookies = android.webkit.CookieManager.getInstance()
                val paths = listOf("/", "/xtgl", "/jwglxt", "/jwglxt/xtgl")
                val host = android.net.Uri.parse(baseUrl).host ?: return@withContext
                for (path in paths) {
                    val url = baseUrl + path + "/login_slogin.html"
                    val names = cookies.getCookie(url).orEmpty().split(';').map { it.substringBefore('=').trim() }
                        .filter { it.isNotBlank() }.distinct()
                    for (name in names) for (cookiePath in paths) for (domain in listOf("", "; Domain=$host")) {
                        suspendCancellableCoroutine<Unit> { cont ->
                            cookies.setCookie(url, "$name=; Max-Age=0; Path=$cookiePath$domain") {
                                if (cont.isActive) cont.resume(Unit)
                            }
                        }
                    }
                }
                cookies.flush()
            }
        }
        if (boundSession?.credentialRevision() != revision) throw kotlinx.coroutines.CancellationException("JW account changed")
        preparedRevision = revision
    }

    /** 每次 fetch 一個唯一 key（見 [fetchText] 的兩步做法）。 */
    private var nextFetchId = 0

    /** 由 Compose 的 `AndroidView` 建立後交進來。 */
    fun attach(view: WebView) {
        if (webView === view || com.muyao.wanzaihyperos.ui.web.WebViewCleanup.isStopped(view)) return
        val previous = webView
        if (previous != null) {
            // Abort any pending load callback on the previous WebView immediately so it cannot
            // hold `transactions` for 25s after `WebViewCleanup.stop` replaces its WebViewClient.
            activeLoadAbort?.invoke()
            activeLoadAbort = null
            attachmentRevision++
            cleanupRegistration?.close()
            cleanupRegistration = null
            com.muyao.wanzaihyperos.ui.web.WebViewCleanup.stop(previous, false)
            if (!com.muyao.wanzaihyperos.ui.web.WebViewCleanup.isStopped(previous)) {
                suspendedHost = previous
            }
        }
        if (suspendedHost === view) suspendedHost = null
        webView = view
        // Ensure a re-attached WebView (previously paused by WebViewCleanup.stop) resumes JS/timers.
        runCatching { view.onResume() }
        runCatching { view.resumeTimers() }
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        view.settings.blockNetworkLoads = false
        view.settings.javaScriptCanOpenWindowsAutomatically = false
        view.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        android.webkit.CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(view, true)
        }
        cleanupRegistration = com.muyao.wanzaihyperos.ui.web.WebViewCleanup.register(this) { detach(permanent = true) }
    }

    fun detach(permanent: Boolean = false) {
        activeLoadAbort?.invoke()
        activeLoadAbort = null
        attachmentRevision++
        val view = webView
        webView = null
        if (permanent) suspendedHost = null
        cleanupRegistration?.close()
        cleanupRegistration = null
        work.cancelAll()
        view?.let { com.muyao.wanzaihyperos.ui.web.WebViewCleanup.stop(it, permanent) }
    }

    fun release(view: WebView) {
        val fallback = suspendedHost.takeIf { it !== view }
        if (suspendedHost === view) suspendedHost = null
        try {
            if (webView === view) detach(permanent = true)
            else com.muyao.wanzaihyperos.ui.web.WebViewCleanup.stop(view)
        } finally {
            view.destroy()
        }
        if (webView == null && fallback != null &&
            fallback.isAttachedToWindow &&
            !com.muyao.wanzaihyperos.ui.web.WebViewCleanup.isStopped(fallback)
        ) {
            attach(fallback)
        }
    }

    val isAttached: Boolean get() = webView != null

    /**
     * 等到 WebView 被交進來為止。
     *
     * ### ★ 為什麼需要它（真機踩到的競態）
     *
     * `AndroidView` 的 `factory`（也就是 [attach] 被呼叫的地方）是在
     * **layout 階段**執行的，而 Compose 的 `LaunchedEffect` 在**組合完成後**就跑。
     * 兩者的順序**不保證** —— 實測 `LaunchedEffect` 先跑，
     * 於是 `engine.login()` 看到 `webView == null`，**靜靜地回 false**。
     *
     * 症狀是「一進頁面就顯示登入失效」，而且**連日誌都沒有**（因為根本沒進去），
     * 非常難查。等一下就解決。
     *
     * @return 等到回 true；逾時回 false（呼叫方據此報錯，而不是靜默失敗）。
     */
    suspend fun awaitAttached(timeoutMs: Long = ATTACH_TIMEOUT_MS): Boolean = work.run { awaitAttachedActive(timeoutMs) }

    private suspend fun awaitAttachedActive(timeoutMs: Long): Boolean {
        if (webView != null) return true
        var waited = 0L
        while (waited < timeoutMs) {
            withContext(Dispatchers.Main) { kotlinx.coroutines.delay(ATTACH_POLL_MS) }
            waited += ATTACH_POLL_MS
            if (webView != null) return true
        }
        android.util.Log.w(TAG, "等不到 WebView（${timeoutMs}ms）")
        return false
    }

    /**
     * 載入一個網址並等它載完。
     *
     * ⚠️ 只等 `onPageFinished`。這個站的頁面會在載完後再發 XHR，
     * 所以呼叫方要自己留時間（見 [fetchText] 的說明）。
     */
    /**
     * 載入一個頁面，等它自己的 `onPageFinished`。
     *
     * ★ 第 3 轮审计必修 4：这一发以前**没有超时** —— 这个站的页面不回 `onPageFinished`
     *   就一直挂着；调用方（教务课表仓库）的 `isCrawling` 要等整趟跑完才置假，
     *   于是挂住 = `isCrawling` 永远 true = 首页与外观预览**永远 WAIT、永远不画格子**。
     *   超时返回 false，调用方那一段会按「这一次没读到」结算，状态与 isCrawling 一起落地。
     *   （`login()` 本来就有 `repeat(LOGIN_POLLS)` 的轮询上限，只有爬取链上这两处没有。）
     */
    suspend fun load(url: String): Boolean = work.run { loadActive(url) }

    private suspend fun loadActive(url: String): Boolean = try {
        lastLoadError = null
        if (!JwOriginPolicy.isTrustedUrl(url)) false else withTimeout(LOAD_TIMEOUT_MS) {
            withContext(Dispatchers.Main) {
                val view = webView ?: return@withContext false
                runCatching { view.onResume() }
                runCatching { view.resumeTimers() }
                suspendCancellableCoroutine { cont ->
                    var mainFrameError: String? = null
                    val abort = {
                        lastLoadError = "webview-replaced"
                        if (cont.isActive) cont.resume(false)
                    }
                    activeLoadAbort = abort
                    cont.invokeOnCancellation {
                        if (activeLoadAbort === abort) activeLoadAbort = null
                    }
                    view.webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            v: WebView?,
                            request: android.webkit.WebResourceRequest?,
                        ): Boolean {
                            val target = request?.url?.toString().orEmpty()
                            return target.isNotEmpty() && !JwOriginPolicy.isTrustedUrl(target)
                        }

                        override fun onReceivedError(
                            v: WebView?,
                            request: android.webkit.WebResourceRequest?,
                            error: android.webkit.WebResourceError?,
                        ) {
                            if (request?.isForMainFrame == true) {
                                mainFrameError = "${error?.errorCode ?: -1}:${error?.description?.toString().orEmpty().take(48)}"
                            }
                        }

                        override fun onReceivedHttpError(
                            v: WebView?,
                            request: android.webkit.WebResourceRequest?,
                            errorResponse: android.webkit.WebResourceResponse?,
                        ) {
                            val code = errorResponse?.statusCode ?: 0
                            if (request?.isForMainFrame == true && code >= 400) {
                                mainFrameError = "HTTP $code"
                            }
                        }

                        override fun onReceivedSslError(
                            v: WebView?,
                            handler: android.webkit.SslErrorHandler?,
                            error: android.net.http.SslError?,
                        ) {
                            mainFrameError = "SSL ${error?.primaryError ?: -1}"
                            handler?.cancel()
                        }

                        override fun onPageFinished(v: WebView?, u: String?) {
                            if (u == "about:blank") return
                            if (activeLoadAbort === abort) activeLoadAbort = null
                            if (mainFrameError != null) {
                                lastLoadError = mainFrameError
                                if (cont.isActive) cont.resume(false)
                                return
                            }
                            if (cont.isActive) cont.resume(JwOriginPolicy.isTrustedUrl(u.orEmpty()))
                        }
                    }
                    view.loadUrl(url)
                }
            }
        }
    } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
        activeLoadAbort = null
        lastLoadError = "timeout"
        false
    }

    /** 目前頁面網址（用於判斷登入狀態）。 */
    suspend fun currentUrl(): String = evalJsDecoded("location.href").orEmpty()

    /**
     * 走**它自己的登入流程**。
     *
     * 三步（缺一不可）：
     * 1. 載入登入頁（讓它自己的 JS 與公鑰就緒）
     * 2. **填欄位並觸發它自己的登入按鈕**（純 HTTP 打不出 `JSESSIONID`）
     * 3. 等它導到 `index_initMenu.html` 才算成功
     *
     * @return **null 表示成功**；否則回一個能顯示給使用者看的失敗原因。
     *
     * ### ★ 為什麼回原因而不是布林
     *
     * 真機踩到：App 的 `Log` 輸出在這台機器上**拿不到**（HyperOS 過濾掉），
     * 所以「WebView 還沒就緒」「帳密錯」「表單找不到」若都只回 false，
     * 界面上會長得一模一樣（都是「登入已失效」），**根本沒法排查**。
     * 把原因帶出來同時解決了排查與體驗。
     */
    suspend fun login(account: String, password: String, loginPath: String = "/xtgl/login_slogin.html"): JwFailure? =
        work.run { loginActive(account, password, loginPath) }

    private suspend fun loginActive(account: String, password: String, loginPath: String): JwFailure? {
        if (!JwOriginPolicy.isLoginPath(loginPath)) return JwFailure.PageNotLoaded(AppI18n.s(R.string.i18n_data_jw_0001))
        val loaded = load(baseUrl + loginPath)
        if (!loaded) {
            val detail = lastLoadError?.let { "$loginPath ($it)" } ?: loginPath
            return JwFailure.PageNotLoaded(detail)
        }
        // 等它的 JS、表单与公钥 AJAX 就绪（用真正可 break 的循环，首轮零延迟判定，已重定向立刻跳出）
        val readyJs = """
            (function(){
              try {
                if (document.readyState !== 'complete' && document.readyState !== 'interactive') return 'loading';
                if (!window.location.pathname || window.location.pathname.indexOf('login_slogin') === -1) return 'redirected';
                if (!window.jQuery) return 'no-jquery';
                var y = document.querySelector('#yhm');
                var m = document.querySelector('#mm');
                var b = document.querySelector('#dl');
                return (y && m && b) ? 'ready' : 'no-fields';
              } catch (_) { return 'err'; }
            })()
        """.trimIndent()
        var pageState = ""
        for (idx in 0 until 20) {
            if (idx > 0) withContext(Dispatchers.Main) { kotlinx.coroutines.delay(200L) }
            pageState = evalJsDecoded(readyJs).orEmpty()
            if (pageState == "ready" || pageState == "redirected") break
        }
        if (pageState == "ready") {
            // 留出短缓冲让登录页内联 RSA 公钥 XHR 落地
            withContext(Dispatchers.Main) { kotlinx.coroutines.delay(250L) }
        }

        // ★★ 關鍵：**先看有沒有已經登入**（含期末评教周自动跳至 `/xspjgl/` 的已登录态）。
        val initialUrl = currentUrl()
        if (JwOriginPolicy.isLoginSuccess(initialUrl, loginPath) ||
            JwOriginPolicy.isAuthenticatedEvaluationRedirect(initialUrl, loginPath)
        ) return null

        // ★ 填值 + 觸發它自己的 handler（容忍 Tomcat 首访带 `;jsessionid=` 后缀）。
        val js = """
            (function(){
              try {
                if (!${JwOriginPolicy.documentGuardJs} || (window.location.pathname !== ${jsString(loginPath)} && window.location.pathname.split(';')[0] !== ${jsString(loginPath)})) {
                  return 'untrusted-document:' + (window.location.protocol || '') + '//' + (window.location.host || '') + (window.location.pathname || '').slice(0, 40);
                }
                var $ = window.jQuery;
                if (!$) return 'no-jquery';
                var y = document.querySelector('#yhm');
                var m = document.querySelector('#mm');
                var btn = document.querySelector('#dl');
                if (!y || !m || !btn) return 'no-fields';
                y.value = ${jsString(account)};
                m.value = ${jsString(password)};
                try {
                  y.dispatchEvent(new Event('input', { bubbles: true }));
                  m.dispatchEvent(new Event('input', { bubbles: true }));
                } catch (_) {}
                btn.click();
                return 'clicked';
              } catch (e) { return 'err:' + String(e).slice(0, 80); }
            })()
        """.trimIndent()
        val clicked = evalJsDecoded(js)
        // ⚠️ 只回「哪一步不成」，**絕不帶帳密**。
        if (clicked != "clicked") return JwFailure.FormNotFound(clicked.orEmpty().take(72))

        // 等跳轉（這個站的登入會做授權檢查，實測約 2~5 秒）
        repeat(LOGIN_POLLS) { attempt ->
            withContext(Dispatchers.Main) { kotlinx.coroutines.delay(LOGIN_POLL_MS) }
            val url = currentUrl()
            if (JwOriginPolicy.isLoginSuccess(url, loginPath) ||
                JwOriginPolicy.isAuthenticatedEvaluationRedirect(url, loginPath)
            ) {
                awaitTrustedDocumentReady(3_500L)
                return null
            }
            // 還停在登入頁 → 檢查是否出現驗證碼或提示文案
            if (url.contains("login_slogin") && attempt > 20) {
                val tip = evalJsDecoded(
                    "(function(){ var t = document.querySelector('#tips'); var y = document.querySelector('#yzm'); " +
                        "var s = t ? (t.innerText || '').trim() : ''; " +
                        "if (y && y.offsetParent !== null && !s) return '需要图形验证码'; return s; })()",
                ).orEmpty().take(60)
                if (tip.contains("验证码")) return JwFailure.Other(AppI18n.f(R.string.i18n_data_jw_0002, tip))
                return JwFailure.BadCredential
            }
        }
        val settledUrl = currentUrl()
        return if (JwOriginPolicy.isLoginSuccess(settledUrl, loginPath) ||
            JwOriginPolicy.isAuthenticatedEvaluationRedirect(settledUrl, loginPath)
        ) {
            awaitTrustedDocumentReady(3_500L)
            null
        } else JwFailure.BadCredential
    }

    private suspend fun awaitTrustedDocumentReady(maxWaitMs: Long): Boolean {
        val ready = kotlinx.coroutines.withTimeoutOrNull(maxWaitMs) {
            while (true) {
                val ok = evalJsDecoded("(${JwOriginPolicy.documentGuardJs}) ? 'ok' : 'wait'")
                if (ok == "ok") return@withTimeoutOrNull true
                withContext(Dispatchers.Main) { kotlinx.coroutines.delay(150L) }
            }
            @Suppress("UNREACHABLE_CODE")
            false
        }
        return ready == true
    }

    /**
     * 在頁面裡取一個資料介面，回**原始文字**（通常是 JSON）。
     *
     * ### ★★ 為什麼不能用「async IIFE + await」那套（真機踩到的）
     *
     * `WebView.evaluateJavascript` **不會等待 Promise**：
     * 它求值完就把**當下的值**序列化回傳。所以
     * `(async () => { const r = await fetch(...); return await r.text(); })()`
     * 回來的是一個 **Promise 物件**，序列化成 `{}`。
     *
     * 症狀極具誤導性：JSON 解析成功、`items` 是空的 →
     * 界面顯示「**沒有查到考試安排**」—— 而學校明明有 22 筆。
     * （第一版就是這樣；`docs/B18-WALKTHROUGH.md` 記了這個坑。）
     *
     * 正確做法分兩步（就是下面這樣）：
     * 1. 起一個 fetch，把結果與完成旗標寫進 `window`；
     * 2. 用 `evaluateJavascript` **輪詢**那個旗標，拿到才回。
     */
    suspend fun fetchText(path: String, formBody: String? = null): String? = work.run { fetchTextActive(path, formBody) }

    private suspend fun fetchTextActive(path: String, formBody: String?): String? {
        val requestPath = JwOriginPolicy.requestPath(path) ?: return null
        val fetchCall = if (formBody == null) {
            "fetch(requestUrl.href, { credentials: 'include', mode: 'same-origin', redirect: 'error', signal: controller.signal }).then(r => r.text())"
        } else {
            """
            fetch(requestUrl.href, {
              method: 'POST',
              headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
                         'X-Requested-With': 'XMLHttpRequest' },
              credentials: 'include', mode: 'same-origin', redirect: 'error', signal: controller.signal,
              body: ${jsString(formBody)}
            }).then(r => r.text())
            """.trimIndent()
        }
        for (attempt in 0 until 2) {
            if (!awaitTrustedDocumentReady(4_000L)) return null
            val key = "__jwFetch_${nextFetchId++}"
            val view = withContext(Dispatchers.Main) { webView }
            val kickoff = """
                (function(){
                  if (!${JwOriginPolicy.documentGuardJs}) return 'untrusted-document';
                  var requestUrl = new URL(${jsString(requestPath)}, window.location.href);
                  if (requestUrl.origin !== window.location.origin) return 'untrusted-request';
                  var controller = new AbortController();
                  var result = { done: false, text: null, controller: controller };
                  window.$key = result;
                  $fetchCall.then(function(t){ if (window.$key === result) { result.done = true; result.text = t; } })
                              .catch(function(e){ if (window.$key === result) { result.done = true; result.text = '__ERR__' + String(e).slice(0,120); } });
                  return 'started';
                })()
            """.trimIndent()
            var lostNavigation = false
            try {
                if (evalJsDecoded(kickoff) != "started") {
                    lostNavigation = true
                } else {
                    // 輪詢取回（上限約 18 秒；若页面跳转清空 window.$key 则立刻中止重试，不再白等 18 秒）
                    for (poll in 0 until FETCH_POLLS) {
                        withContext(Dispatchers.Main) { kotlinx.coroutines.delay(FETCH_POLL_MS) }
                        val probe = """
                            (function(){
                              var r = window.$key;
                              if (!r) return '__LOST__';
                              if (!r.done) return '__PENDING__';
                              delete window.$key;
                              return r.text === null ? '__ERR__no-text' : r.text;
                            })()
                        """.trimIndent()
                        val out = evalJsDecoded(probe)
                        if (out == "__LOST__") {
                            lostNavigation = true
                            break
                        }
                        if (out != null && out != "__PENDING__") return out
                    }
                }
            } finally {
                withContext(kotlinx.coroutines.NonCancellable + Dispatchers.Main) {
                    if (webView === view) view?.evaluateJavascript(
                        "(function(){ var r=window.$key; if(r && r.controller) r.controller.abort(); delete window.$key; })()",
                        null,
                    )
                }
            }
            if (!lostNavigation) return null
            withContext(Dispatchers.Main) { kotlinx.coroutines.delay(350L) }
        }
        return null
    }

    /**
     * 在頁面裡求值一段 JS，回**解碼後**的字串（呼叫方自己 `JSON.parse`）。
     *
     * 給課表那種「讀 DOM」的用。⚠️ 和 [fetchText] 一樣，
     * **不能**在這裡寫 `async`/`await` 等 Promise —— `evaluateJavascript`
     * 不等 Promise（會回 `{}`，見 [fetchText] 的說明）。課表那段 JS 是同步讀 DOM，
     * 所以直接求值就夠。
     */
    suspend fun eval(script: String): String? = evalJsDecoded(script)

    /**
     * 求值一段 JS 並回**解碼後**的字串結果。
     *
     * ### ★ 為什麼一定要「解碼」
     *
     * `evaluateJavascript` 回傳的不是原始字串，而是**JSON 編碼後的字面值**：
     * 例如 JS 回 `{"code":1}`，Kotlin 收到的是 `"{\"code\":1}"`（外層帶引號、內層轉義）。
     *
     * 直接把那個字串丟給 `Json.parseToJsonElement` 會**解析失敗或解析成字串**。
     * 正確做法是用 JSON 解析器把它**還原成一個字串** ——
     * 這也是唯一能正確處理內層所有轉義（引號、換行、Unicode）的辦法；
     * 自己寫 replace 一定漏。
     *
     * （先前踩過：不回解碼就當 JSON 解析，結果 `items` 永遠是空的。）
     */
    /**
     * 跑一段 JS 并拿回**解码后**的原文。同样必须带超时（理由见 [load]）。
     * 超时/没挂载都返回 null，调用方那条会照实记一句「没读到内容」。
     */
    private suspend fun evalJsDecoded(script: String): String? = work.run { evalJsDecodedActive(script) }

    private suspend fun evalJsDecodedActive(script: String): String? = try {
        withTimeout(EVAL_TIMEOUT_MS) {
            withContext(Dispatchers.Main) {
                val view = webView ?: return@withContext null
                suspendCancellableCoroutine { cont ->
                    view.evaluateJavascript(script) { raw ->
                        if (!cont.isActive) return@evaluateJavascript
                        cont.resume(decodeJsResult(raw))
                    }
                }
            }
        }
    } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
        null
    }

    companion object {
        /** `load` 等 `onPageFinished` 的上限（第 3 轮必修 4：没超时就会把 `isCrawling` 钉成真，
         *  首页与外观预览于是永远 WAIT、永远不画格子）。 */
        private const val LOAD_TIMEOUT_MS = 25_000L

        /** `evaluateJavascript` 回结果的上限。 */
        private const val EVAL_TIMEOUT_MS = 15_000L

        const val BASE = "http://ijw.hzcu.edu.cn"

        /** 功能頁所在的登入上下文（**兩個都要登入**，見類註釋）。 */
        const val JWGLXT_LOGIN_PATH = "/jwglxt/xtgl/login_slogin.html"

        /** 日誌標籤。**只記流程與結果，永不記帳密**。 */
        private const val TAG = "WanzaiJw"

        /** 登入輪詢次數與間隔（56 × 250ms ≈ 14 秒上限，跳转响应快 3 倍）。 */
        private const val LOGIN_POLLS = 56
        private const val LOGIN_POLL_MS = 250L

        /** 等 WebView 交進來的上限（Chromium 158 首次冷启可能耗时 >5s）。 */
        private const val ATTACH_TIMEOUT_MS = 12_000L
        private const val ATTACH_POLL_MS = 100L

        /** 取數輪詢（120 × 150ms = 18 秒上限，接口返回响应快 3 倍）。 */
        private const val FETCH_POLLS = 120
        private const val FETCH_POLL_MS = 150L

        /**
         * 把 `evaluateJavascript` 的原始回傳解成字串。
         *
         * `null` / `undefined` 會被回成字串 `"null"`，統一轉成 null。
         * 解析不出來就**原樣回傳**（寧可讓上層看到奇怪的內容，
         * 也不要靜默吞掉 —— 那會變成「永遠沒有資料」這種最難查的症狀）。
         */
        internal fun decodeJsResult(raw: String?): String? {
            val text = raw ?: return null
            if (text == "null" || text.isEmpty()) return null
            return runCatching {
                val el = kotlinx.serialization.json.Json.parseToJsonElement(text)
                when (el) {
                    is kotlinx.serialization.json.JsonPrimitive -> el.content
                    else -> el.toString()
                }
            }.getOrElse { text }
        }

        /** JS 字串字面值（含引號），轉義齊全。 */
        private fun jsString(v: String): String = buildString {
            append('"')
            for (ch in v) when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
            }
            append('"')
        }
    }
}
