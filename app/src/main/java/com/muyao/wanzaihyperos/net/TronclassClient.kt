package com.muyao.wanzaihyperos.net

import com.muyao.wanzaihyperos.data.tronclass.TronTodo
import com.muyao.wanzaihyperos.data.tronclass.TronTodoParser
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 學在城院（TronClass）的**原生**接口層。
 *
 * ### 鑑權鏈（真機探測 2026-10-12 00:3x，逐步驗證）
 *
 * ```
 * POST https://courses.hzcu.edu.cn/api/login?login=access_token
 *      Content-Type: application/json
 *      body {"user_name":"<學號>","access_token":"<Keycloak JWT>"}
 *   → HTTP 200，body {"user_id":36519}
 *            **X-SESSION-ID 在響應頭裡**（不在 body —— 第一版探測只讀 body，
 *              200 了還以為失敗，這是踩過的坑）
 *
 * GET https://courses.hzcu.edu.cn/api/todos
 *      頭 X-SESSION-ID: <91 字元>
 *          X-Requested-With: XMLHttpRequest
 *          Accept: application/json（外加 text/plain 與通配，見下方 getTodos 的實際寫法）
 *   → HTTP 200 JSON，實測 19 條
 * ```
 *
 * ⚠️ 上面這段註釋裡**不能**照抄那個 Accept 值的原文 ——
 * 它的結尾是「斜線星號」，寫進 KDoc 會提前把註釋塊閉合掉（真的編譯報過）。
 *
 * ### 三個容易搞錯的點（都實測過）
 *
 * 1. **接口域是 `courses.hzcu.edu.cn`，不是 `mobile.hzcu.edu.cn`** ——
 *    後者是 SPA 頁面，在它上面 fetch `/api/todos` 拿到的是 HTML（SPA 空殼）。
 * 2. **JSON 包體的欄位名是 `user_name` + `access_token`（蛇形）** ——
 *    用 `accessToken` 會回 `_NO_PASSWORD_`（服務端把沒認出的欄位當缺失處理，
 *    報錯消息還誤導人）。
 * 3. **不帶 `user_name` 會回 `_NO_USER_NAME_`** —— 所以學號是必需項。
 *
 * ### 為什麼不复用 [HzcuClient] 的 transport
 *
 * `HzcuClient` 是**為門戶域設計**的：它會給每個請求塞 `ACCESS_TOKEN` 表單欄位、
 * 按門戶的信封解碼。拿去打 courses 域會出亂子（實測三個變體全部異常）。
 * 所以這裡用裸 OkHttp，只借用全域的 [HzcuRateLimiter] 守 QPS 紅線。
 *
 * ### 憑據紀律
 *
 * - `access_token`（Keycloak JWT）與 `X-SESSION-ID` **都是憑據**：
 *   只放進包體/請求頭，**永不進日誌、異常、toString**；
 * - 日誌只記「拿到了/拿不到」與長度。
 */
class TronclassClient(
    private val http: OkHttpClient,
    private val accountProvider: () -> String?,
    private val accessTokenProvider: () -> String?,
    /** 讀到 sessionID 時回呼（讓上層快取進加密存儲）。**這是憑據**。 */
    private val onSessionId: (String) -> Unit = {},
    private val cachedSessionId: () -> String? = { null },
    private val limiter: HzcuRateLimiter = HzcuRateLimiter.instance,
    /**
     * 續期 Keycloak accessToken（可選）。
     *
     * ### 為什麼需要它
     *
     * accessToken 壽命約 1 小時。先前只有「打開學在城院磁貼」那條路會續期，
     * 而**待辦看板是另一條入口** —— 使用者直接點「全部待辦」時，
     * token 可能早就過期，於是換 sessionID 直接失敗。
     * 真機上表現成「學在城院·作業 → 取數失敗」，但看不出是過期。
     *
     * 回傳續期後的新 accessToken；續不了回 null（呼叫方據此報「請重新登入」）。
     */
    private val refreshAccessToken: suspend () -> String? = { null },
    /**
     * 這台設備的 `deviceId`（簽到包體裡要帶）。
     *
     * 生產由 [com.muyao.wanzaihyperos.session.TronclassSession.deviceId] 提供
     * （加密存儲裡永久保留同一個值）。給不出值時退回 [fallbackDeviceId]。
     */
    private val deviceIdProvider: () -> String? = { null },
    /** Null disables persistent response caching. Supply a non-secret owner key. */
    private val identityProvider: () -> RequestIdentity? = { null },
    private val onSessionIdForOwner: ((String, RequestIdentity?) -> Unit)? = null,
    private val refreshAccessTokenForOwner: (suspend (RequestIdentity?) -> String?)? = null,
) {
    private val reads = RequestSingleFlight<RequestKey, kotlinx.serialization.json.JsonElement>()
    private val sessions = RequestSingleFlight<RequestIdentity?, String>()
    private val sessionLock = Any()
    private var knownSession: Pair<RequestIdentity?, String>? = null

    private fun currentIdentity(): RequestIdentity? = identityProvider()

    private fun requireCurrent(identity: RequestIdentity?) {
        if (currentIdentity() != identity) throw HzcuException.Parse(AppI18n.s(R.string.i18n_net_0043))
    }

    /** `deviceIdProvider` 給不出值時的兜底：同一支 client 內穩定，換進程會變。 */
    private val fallbackDeviceId: String = java.util.UUID.randomUUID().toString()

    /**
     * 拿一個可用的 sessionID：優先复用快取的，沒有就去換一枚。
     *
     * 換取需要 Keycloak accessToken —— 它由登入/續期流程負責保持新鮮
     * （見 `WanzaiRoot` 的 TronclassFreeLogin 分支）。
     */
    suspend fun sessionId(forceRefresh: Boolean = false): String =
        obtainSession(currentIdentity(), forceRefresh)

    private fun availableSession(identity: RequestIdentity?): String? {
        requireCurrent(identity)
        synchronized(sessionLock) {
            knownSession?.takeIf { it.first == identity }?.second?.let { return it }
        }
        return cachedSessionId()?.takeIf { it.isNotBlank() }.also { requireCurrent(identity) }
    }

    private suspend fun obtainSession(
        identity: RequestIdentity?,
        forceRefresh: Boolean = false,
        rejected: String? = null,
    ): String {
        if (!forceRefresh) availableSession(identity)?.let { return it }
        if (rejected != null) availableSession(identity)?.takeIf { it != rejected }?.let { return it }
        return sessions.run(identity) {
            requireCurrent(identity)
            if (!forceRefresh) availableSession(identity)?.let { return@run it }
            if (rejected != null) availableSession(identity)?.takeIf { it != rejected }?.let { return@run it }
            exchangeSessionId(identity).also { sid ->
                requireCurrent(identity)
                synchronized(sessionLock) { knownSession = identity to sid }
            }
        }.also { requireCurrent(identity) }
    }

    private suspend fun exchangeSessionId(identity: RequestIdentity?): String {
        requireCurrent(identity)
        val account = accountProvider()?.takeIf { it.isNotBlank() }
            ?: throw HzcuException.LoginExpired(AppI18n.s(R.string.i18n_net_0044))
        val access = requireAccessToken()
        return try {
            exchangeWith(account, access, identity)
        } catch (error: HzcuException.LoginExpired) {
            requireCurrent(identity)
            val ownedRefresh = refreshAccessTokenForOwner
            val fresh = (if (ownedRefresh != null) ownedRefresh(identity) else refreshAccessToken())
                ?.takeIf { it.isNotBlank() }
                ?: throw HzcuException.LoginExpired(AppI18n.s(R.string.i18n_net_0045))
            requireCurrent(identity)
            exchangeWith(account, fresh, identity)
        }
    }

    private fun requireAccessToken(): String =
        accessTokenProvider()?.takeIf { it.isNotBlank() }
            ?: throw HzcuException.LoginExpired(AppI18n.s(R.string.i18n_net_0045))

    private suspend fun exchangeWith(account: String, access: String, identity: RequestIdentity?): String {
        val body = """{"user_name":${jsonString(account)},"access_token":${jsonString(access)}}"""
            .toRequestBody(JSON_TYPE)

        return limiter.gate("/api/login") {
            // ★ 必須在 IO 線程：這些是**同步**的 OkHttp 調用，
            //   在 Main 上跑會直接 NetworkOnMainThreadException。
            //   （真機第一次跑就是這個錯 —— 界面顯示「取數失敗（NetworkOnMainThreadException）」，
            //    把那句籠統的「取數失敗」改成帶異常類型之後一眼就看出來了。）
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val request = Request.Builder()
                    .url(TRON_BASE + "/api/login?login=access_token")
                    .header("Accept", "application/json")
                    .post(body)
                    .build()
                requireCurrent(identity)
                http.newCall(request).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    requireCurrent(identity)
                    if (TronRequestPolicy.authenticationFailure(resp.code, text, resp.header("Location"))) {
                        throw HzcuException.LoginExpired(AppI18n.s(R.string.i18n_net_0046))
                    }
                    when {
                        resp.code == 200 -> {
                            val sid = resp.header("X-SESSION-ID")
                            if (sid.isNullOrBlank()) {
                                throw HzcuException.Parse(AppI18n.s(R.string.i18n_net_0047))
                            }
                            val root = runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull()
                            if (root?.get("user_id").asIntOrNull() == null ||
                                root?.get("success").asBoolOrNull() == false ||
                                !root?.get("error_code").asStringOrNull().isNullOrBlank()) {
                                throw HzcuException.Parse(AppI18n.s(R.string.i18n_net_0048))
                            }
                            requireCurrent(identity)
                            val ownedPublish = onSessionIdForOwner
                            if (ownedPublish != null) ownedPublish(sid, identity) else onSessionId(sid)
                            requireCurrent(identity)
                            sid
                        }
                        else -> {
                            // ⚠️ 不把回應正文塞進異常：它可能含 token 片段。
                            //   只記狀態碼與長度。
                            throw HzcuException.HttpStatus(
                                statusCode = resp.code,
                                requestUri = TRON_BASE + "/api/login",
                                summary = "len=${text.length}",
                            )
                        }
                    }
                }
            }
        }
    }

    /** 待辦（作業）列表。 */
    suspend fun todos(forceRefresh: Boolean = false): List<TronTodo> =
        parseListOf("/api/todos", AppI18n.s(R.string.i18n_data_0060), forceRefresh) { TronTodoParser.parse(it) }

    /**
     * 「我的課」：本學期與歷來的**全部**課程。
     *
     * 端點是 `/api/my-courses`（實測 20 門），比 `/api/user/recently-visited-courses`
     * 多出教師、學分、學期三樣，而且是全量而不是「最近點過的」——
     * 見 [com.muyao.wanzaihyperos.data.tronclass.TronCourse] 的類註釋。
     *
     * ⚠️ `conditions={}` **必須帶**：不帶會 500（與公告那支同一個毛病）。
     *
     * ### ★ 頁大小原本是 30，那是**截斷**（真機驗證時抓到）
     *
     * 真機上「我的课（30）」看起來很合理，但用 `page_size=40` 探測時實際有
     * **37 門** —— 也就是說有 7 門課（多為較早的學期）**在 App 裡根本看不到**，
     * 而且症狀很隱蔽：列表沒有任何「還有更多」的提示，
     * 使用者只會以為自己沒選那些課。
     *
     * 這種「安靜截斷」比報錯更糟（報錯至少知道出事了）。
     * 所以放大到 [PAGE_SIZE] 並在界面顯示實際門數，兩邊對得上。
     */
    suspend fun myCourses(pageSize: Int = PAGE_SIZE, forceRefresh: Boolean = false):
        List<com.muyao.wanzaihyperos.data.tronclass.TronCourse> =
        parseListOf("/api/my-courses?conditions=%7B%7D&page=1&page_size=$pageSize", AppI18n.s(R.string.i18n_net_0049), forceRefresh) {
            com.muyao.wanzaihyperos.data.tronclass.TronCourseParser.parse(it)
        }

    /**
     * 一門課的詳情（含課程大綱欄位）。
     *
     * 取不到（解析不出必要欄位）回 null，由呼叫方決定顯示什麼 ——
     * **不丟一個空殼物件**（那會讓界面顯示一排空白鍵值）。
     */
    suspend fun courseDetail(courseId: Int, forceRefresh: Boolean = false):
        com.muyao.wanzaihyperos.data.tronclass.TronCourseDetail? =
        com.muyao.wanzaihyperos.data.tronclass.TronCourseDetailParser.parse(
            requestJson("/api/courses/$courseId", AppI18n.s(R.string.i18n_net_0050), method = "GET", forceRefresh = forceRefresh),
        )

    /** Official mobile CourseEnrollments baseline; only a real course id is accepted. */
    suspend fun courseMembers(courseId: Int, forceRefresh: Boolean = false):
        List<com.muyao.wanzaihyperos.data.tronclass.TronMember> {
        require(courseId > 0)
        val fields = "id,roles,aliases,total_score,published,instructor_score_time,user(id,name,user_no,avatar_small_url,comment,department,grade,klass)"
        val encoded = java.net.URLEncoder.encode(fields, "UTF-8")
        return com.muyao.wanzaihyperos.data.tronclass.TronMembersParser.parse(
            requestJson("/api/course/$courseId/enrollments?fields=$encoded", AppI18n.s(R.string.i18n_net_0051), forceRefresh = forceRefresh),
        )
    }

    /** Official personal uploads service; folder and file requests share this read contract. */
    suspend fun userResources(
        query: com.muyao.wanzaihyperos.data.tronclass.TronResourcesQuery,
        folders: Boolean,
        page: Int = 1,
        forceRefresh: Boolean = false,
    ): com.muyao.wanzaihyperos.data.tronclass.TronResourcesPageData {
        require(page in 1..1000)
        val conditions = java.net.URLEncoder.encode(query.conditions(folders).toString(), "UTF-8")
        return com.muyao.wanzaihyperos.data.tronclass.TronResourcesParser.parse(
            requestJson("/api/user/resources?conditions=$conditions&page_size=10&page=$page", AppI18n.s(R.string.i18n_net_0052), forceRefresh = forceRefresh),
        )
    }

    /**
     * 我在某門課的成績。
     *
     * 兩支端點（自評分 + 佔比）**各自 runCatching**：佔比那支掛了不該讓成績也不顯示。
     * 兩支都失敗才回 null。
     */
    suspend fun courseScore(courseId: Int, forceRefresh: Boolean = false):
        com.muyao.wanzaihyperos.data.tronclass.TronScore? {
        val self = com.muyao.wanzaihyperos.data.repo.catchingActive {
            requestJson("/api/course/$courseId/student-self-score", AppI18n.s(R.string.i18n_data_tron_0002), method = "GET", forceRefresh = forceRefresh)
        }
        val percent = com.muyao.wanzaihyperos.data.repo.catchingActive {
            requestJson("/api/course/$courseId/score-percentages", AppI18n.s(R.string.i18n_net_0053), method = "GET", forceRefresh = forceRefresh)
        }
        return com.muyao.wanzaihyperos.data.tronclass.TronScoreParser.parse(
            self.getOrNull(),
            percent.getOrNull(),
        )
    }

    /** 某門課的出勤彙總（老師點名幾次、我參與幾次）。 */
    suspend fun courseRollcallScore(courseId: Int, forceRefresh: Boolean = false):
        com.muyao.wanzaihyperos.data.tronclass.TronRollcallScore? =
        com.muyao.wanzaihyperos.data.tronclass.TronRollcallScoreParser.parse(
            requestJson("/api/course/$courseId/rollcall-score", AppI18n.s(R.string.i18n_net_0054), method = "GET", forceRefresh = forceRefresh),
        )

    /**
     * 某門課的**出勤記錄**（每一次點名我到了沒有）。
     *
     * ⚠️ 路徑是 `course`（**單數**）+ `/student/{我的 id}`：
     * 同站的 `/api/courses/{id}/rollcalls` 是老師端的（實測 403）。
     * 學號不能省 —— 這支問的就是「**我**出席狀況」。
     */
    suspend fun courseAttendance(courseId: Int, studentId: Int, forceRefresh: Boolean = false):
        List<com.muyao.wanzaihyperos.data.tronclass.TronAttendance> =
        parseElementOf("/api/course/$courseId/student/$studentId/rollcalls", AppI18n.s(R.string.i18n_data_tron_0004), forceRefresh) {
            com.muyao.wanzaihyperos.data.tronclass.TronAttendanceParser.parseList(it)
        }

    /**
     * 進行中的簽到（唯讀）。
     *
     * 端點是 `/api/radar/rollcalls` —— 名字叫 radar，但它回的是**所有**進行中的簽到
     * （實測 200 可用），不只是雷達那種。名稱是歷史遺留。
     *
     * ★ `api_version=1.1.0` 是**逐字抄源碼**的（`build/recon/tron/all3.txt`）：
     * ```js
     * getOngoingRollcalls:function(){return a().get(s.ZP.getOngoingRollcalls,{params:{api_version:"1.1.0"}})}
     * ```
     * 我之前沒帶這個參數。這正是「一直提示没有签到」最可能的原因之一 ——
     * 這個站的接口按 api_version 改回應結構（同一個客戶端裡
     * `answer?api_version=1.76`、`stop_radar?api_version=1.1.0` 都是這樣），
     * 少了參數就可能拿到一個**結構不同、我解析成空**的回應。
     */
    suspend fun ongoingRollcalls(myStudentId: Int?, forceRefresh: Boolean = false): List<com.muyao.wanzaihyperos.data.tronclass.TronRollcall> =
        requestJson("/api/radar/rollcalls?api_version=1.1.0", AppI18n.s(R.string.i18n_data_0059), method = "GET", forceRefresh = forceRefresh).let { root ->
            debugDump?.invoke("rollcalls", root.toString())
            com.muyao.wanzaihyperos.data.tronclass.TronRollcallParser.parseList(root, myStudentId)
        }

    /**
     * **掃碼認領**：把掃到的原串交給服務端，讓它說這是哪一次簽到。
     *
     * ★ 為什麼要有這一支（业主 2026-10-20：「谁让你设置有签到的时候才能扫码了，
     *   更何况你根本没判断准」）：
     *   原生 App 的掃碼流程就是**掃完直接把字串送上去**
     *   （`build/recon/tron/qr_todo2.txt` 逐字：`_scan()` 拿到結果後
     *   `(0,a.Y)({params:{codeStr:t}})`，而 `a.Y` 打的正是
     *   `scanRoomisQRCode:"/api/qr-code/scan"`）。
     *   也就是說**認碼的是服務端**，不需要客戶端先在「進行中」清單里认出那一條 ——
     *   我上一版拿清單當掃碼的門票，等於把順序做反了。
     *
     * ⚠️ 這一支的回應結構我**沒有真機樣本**（要真掃一次才知道）。
     * 所以這裡**不猜欄位**：把 HTTP 狀態與服務端原話回給界面，
     * 由界面顯示。成功與否只認服務端說的話。
     */

    /**
     * 只給**可調試構建**的原文落盤鉤子（由 `AppGraph` 在 debug 時裝上）。
     *
     * 用途單一：他反饋「判斷不準」時，我要看的不是我的解析器輸出了什麼，
     * 而是**服務端到底回了什麼**。沒有這個，我只能照猜改解析器。
     * release 構建這個子為 null，一點副作用都沒有。
     */
    var debugDump: ((String, String) -> Unit)? = null


    /**
     * 取自己的 user id（`/api/profile` 的 `id`）。
     *
     * 簽到資料裡的 `student_rollcalls[].student_id` 用它來比對「哪條是我」——
     * 沒有它就分不清「我簽了」與「別人簽了」。
     *
     * 取不到時回 null 由呼叫方決定怎麼顯示（**不猜一個 id**）。
     */
    suspend fun profileUserId(forceRefresh: Boolean = false): Int? =
        requestJson("/api/profile", AppI18n.s(R.string.i18n_net_0055), method = "GET", forceRefresh = forceRefresh)["id"].asIntOrNull()

    /**
     * 某門課的**我的提交狀態**（每項作業交了沒）。**只讀**。
     *
     * 作業清單本身不含「我交了沒」，所以先前那頁只能講截止時間。
     * 這一支補上那個缺口。能取不到時回空映射 —— 界面就退回「只顯示截止時間」，
     * **不假裝全部未交**。
     */
    suspend fun homeworkStatus(courseId: Int, forceRefresh: Boolean = false): Map<Int, com.muyao.wanzaihyperos.data.tronclass.TronHomeworkStatus> =
        com.muyao.wanzaihyperos.data.tronclass.TronHomeworkStatusParser.parse(
            requestJson("/api/course/$courseId/homework/submission-status", AppI18n.s(R.string.i18n_net_0056), method = "GET", forceRefresh = forceRefresh),
        )

    /**
     * 機構的**教學週**（第 N 週 = 哪段日期）。
     *
     * ⚠️ `orgId` 實測是 `1`（我們學校那一筆）。這是**機構層級**的設定，
     * 不是課程層級 —— 所以拿它來算「本週是第幾週」是對的。
     *
     * 取不到回空清單（呼叫方把「第幾週」顯示成「—」，**不猜**）。
     */
    suspend fun teachingWeeks(orgId: Int = 1, forceRefresh: Boolean = false):
        List<com.muyao.wanzaihyperos.data.tronclass.TronTeachingWeek> =
        com.muyao.wanzaihyperos.data.tronclass.TronTeachingWeekParser.parse(
            requestJson("/api/org/$orgId/teaching-weeks", AppI18n.s(R.string.i18n_net_0057), method = "GET", forceRefresh = forceRefresh),
        )

    /**
     * 某門課的**作業清單**（含要求說明）。
     *
     * ⚠️ 路徑是 `/api/courses/{id}/homework-activities`（**courses 複數**）。
     * 先前猜成 `/api/course/{id}/homeworks` 全 404 —— 這個站單複數混用，
     * 只能逐字照抄源碼，不能按慣例推。
     */
    suspend fun homeworks(courseId: Int, page: Int = 1, pageSize: Int = 20, forceRefresh: Boolean = false):
        List<com.muyao.wanzaihyperos.data.tronclass.TronHomework> =
        parseListOf("/api/courses/$courseId/homework-activities?page=$page&page_size=$pageSize", AppI18n.s(R.string.i18n_data_tron_0005), forceRefresh) {
            com.muyao.wanzaihyperos.data.tronclass.TronHomeworkParser.parseList(it)
        }

    /**
     * 我在某項作業上的**提交記錄**（交過幾份、哪份是最新的、評了幾分）。**只讀**。
     *
     * 端點逐字取自源碼：`getStudentSubmissionList` →
     * `/api/activities/{作业 id}/students/{user id}/submission_list`。
     * 注意 user id 有默認值（源碼 `void 0===t&&(t=p.Z.userID)`），
     * 但我們**必須顯式傳** —— 我們只知道自己的 id 從 `/api/profile` 取，
     * 不傳等於依賴「頁面裡那個全域變數」，原生端沒有它。
     *
     * id 取不到時**呼叫方不該調用本方法**（它會把 null 拼成字串 "null" 打到服務端）。
     */
    suspend fun submissions(homeworkId: Int, userId: Int, forceRefresh: Boolean = false):
        List<com.muyao.wanzaihyperos.data.tronclass.TronSubmission> =
        parseElementOf(
            "/api/activities/$homeworkId/students/$userId/submission_list",
            AppI18n.s(R.string.i18n_net_0058),
            forceRefresh,
        ) { com.muyao.wanzaihyperos.data.tronclass.TronSubmissionParser.parseList(it) }

    /**
     * **提交作業**（寫操作）。
     *
     * ⚠️ 與 [answerRollcall] 同一套紀律，而且這裡的後果更重（**記成績**）：
     *
     * 1. **只由使用者明確點擊觸發**；本方法**一次都不重試**
     *    （重試一次 = 可能多一筆記錄，而多那筆會**吃掉可交次數**）。
     *    所以刻意繞開 `parseListOf` 那條「會話失效自動重換再試」的路 ——
     *    那條路對 GET 是對的，對 POST 是錯的。
     * 2. 規則判定（截止、鎖定、次數上限、小組）全在**服務端**；
     *    這裡不預判、不猜，老實提交，把服務端的原話回報。
     * 3. 成功判據是 **HTTP 201**（源碼 `[2,201===i]` 逐字可見），
     *    不是 200。**把 200 當成功會顯示「提交成功」而服務端其實沒建記錄** ——
     *    那種假成功是最貴的一種錯（他會以為交了）。
     *
     * @param draft true = 存草稿（`is_draft`，**不算交过**）。
     */
    suspend fun submitHomework(
        homeworkId: Int,
        comment: String,
        draft: Boolean,
    ): com.muyao.wanzaihyperos.data.tronclass.HomeworkSubmitResult {
        val body = com.muyao.wanzaihyperos.data.tronclass.homeworkSubmissionPayload(comment, draft)
        val (status, text) = rawRequest(
            "/api/course/activities/$homeworkId/submissions",
            "POST",
            body,
        )
        return com.muyao.wanzaihyperos.data.tronclass.HomeworkSubmitResult(
            ok = status == 201,
            httpStatus = status,
            message = extractMessage(
                text,
                fallback = if (draft) AppI18n.s(R.string.i18n_net_0059) else AppI18n.s(R.string.i18n_net_0060),
            ),
        )
    }

    /**
     * 全校／機構**公告**（首頁「課程動態」的來源之一）。
     *
     * 回應外層是 `{bulletins:[...]}` 或 `{data:[...]}`，
     * 所以用 [requestElement] 取原始 JSON 再交給解析器（它三種外層都接）。
     */
    suspend fun orgBulletins(page: Int = 1, pageSize: Int = 20, forceRefresh: Boolean = false):
        List<com.muyao.wanzaihyperos.data.tronclass.TronBulletin> =
        parseElementOf(
            "/api/org-bulletin/bulletins?conditions=%7B%7D&page=$page&page_size=$pageSize",
            AppI18n.s(R.string.i18n_net_0061),
            forceRefresh,
        ) { com.muyao.wanzaihyperos.data.tronclass.TronBulletinParser.parseList(it) }

    /** 某門課的公告。 */
    suspend fun courseBulletins(courseId: Int, page: Int = 1, pageSize: Int = 20, forceRefresh: Boolean = false):
        List<com.muyao.wanzaihyperos.data.tronclass.TronBulletin> =
        parseElementOf(
            "/api/courses/$courseId/bulletins?page=$page&page_size=$pageSize",
            AppI18n.s(R.string.i18n_data_tron_0006),
            forceRefresh,
        ) { com.muyao.wanzaihyperos.data.tronclass.TronBulletinParser.parseList(it) }

    /**
     * 某門課的**考試**清單。
     *
     * ⚠️ 先前（B12）以為它對所有課都空 —— 那是只掃 8 門課的結論。
     * B14 掃全部 37 門後**6 門有考試**，見 [com.muyao.wanzaihyperos.data.tronclass.TronExam]。
     */
    suspend fun courseExams(courseId: Int, forceRefresh: Boolean = false):
        List<com.muyao.wanzaihyperos.data.tronclass.TronExam> =
        parseElementOf("/api/courses/$courseId/exams", AppI18n.s(R.string.i18n_data_tron_0007), forceRefresh) {
            com.muyao.wanzaihyperos.data.tronclass.TronExamParser.parseList(it)
        }

    /**
     * 某門課的**討論區主題**（只讀）。
     *
     * ⚠️ 回應裡只給貼文 `id` 與回覆數，**沒有貼文內容** ——
     * 要讀內容得逐條打 `/api/topics/{id}`。所以這一層只做「有哪些討論」，
     * 見 [com.muyao.wanzaihyperos.data.tronclass.TronTopicCategory] 的類註釋。
     */
    suspend fun courseTopicCategories(courseId: Int, forceRefresh: Boolean = false):
        List<com.muyao.wanzaihyperos.data.tronclass.TronTopicCategory> =
        parseElementOf("/api/courses/$courseId/topic-categories", AppI18n.s(R.string.i18n_net_0062), forceRefresh) {
            com.muyao.wanzaihyperos.data.tronclass.TronTopicCategoryParser.parseList(it)
        }

    /** 個人信息（「我的」頁）。 */
    suspend fun profile(forceRefresh: Boolean = false): com.muyao.wanzaihyperos.data.tronclass.TronProfile? =
        com.muyao.wanzaihyperos.data.tronclass.TronProfileParser.parse(
            requestJson("/api/profile", AppI18n.s(R.string.i18n_net_0055), method = "GET", forceRefresh = forceRefresh),
        )

    /**
     * **簽到動作**（寫操作）。
     *
     * ⚠️ 這是本專案**極少數的寫操作**之一，所以把紀律寫在這裡：
     *
     * 1. **只由使用者明確點擊觸發** —— 絕不自動呼叫、絕不重試。
     *    （重試一次簽到 ＝ 可能送出兩筆記錄。）
     * 2. 校驗在**服務端**（位置、二維碼時效、IP、雷達信号），
     *    所以這裡**不猜測、不預判**：老實提交，把服務端的原話回報給使用者。
     * 3. 失敗消息要用服務端說的（它比我們準），但要**去掉可能含憑據的片段**。
     *
     * @param rollcallId 簽到 id
     * @param kind 簽到方式（決定端點）：`number` / `self_registration` / `qr`
     * @param code 數字簽到的數字，或掃碼得到的字串。其餘方式可為 null。
     */
    suspend fun answerRollcall(
        rollcallId: Int,
        kind: com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind,
        code: String?,
    ): com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerResult {
        val path = when (kind) {
            com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind.NUMBER ->
                "/api/rollcall/$rollcallId/answer_number_rollcall"
            com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind.SELF_REGISTRATION ->
                "/api/rollcall/$rollcallId/answer_self_registration_rollcall"
            com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind.QR ->
                "/api/rollcall/$rollcallId/answer_qr_rollcall"
            com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind.PLAIN ->
                "/api/rollcall/$rollcallId/answer?api_version=1.76"
        }
        // 包體照官方 H5，不是猜的：
        //   數字簽到 -> {"deviceId":"<设备 uuid>","numberCode":"<老师报的数字>"}
        //   掃碼簽到 -> {"data":"<码里的 3 号段>","deviceId":"<设备 uuid>"}
        // 掃碼那份出自 `mobile.hzcu.edu.cn/js/1154.08a25277.js` 的 `re` 函數逐字：
        //   n = { data: r.data, deviceId: D.Z.deviceId }
        //   [4, p.Z.answerQRRollcall(r.rollcallId, n)]
        // 舊的 `{"code_str":...}` 是**錯的**（官方包裡 code_str 一次都沒出現），
        // 服務端只會回 no_request_data。
        //
        // ★ 數字那份是 2026-11-06 挖出來的（`/e/tmp/chunks/7748.js`，7872 B，
        //   `https://mobile.hzcu.edu.cn/js/7748.9d913ed8.js` 逐字，module 37748，
        //   组件 `NumberRollcallAnswer`）：
        //     e = { deviceId: w.Z.deviceId, numberCode: b.value.join("") }
        //     [4, i.Z.answerNumberRollcall(N, e)]
        //   ⇒ 字段名是 **`numberCode`（驼峰）**，且**必须带 `deviceId`**。
        //   我們之前發的是 `{"number_code":"..."}`（下劃線、無 deviceId），服務端收不到
        //   那個字段，於是判 `wrong_number_code` —— 業主 2026-11-06 07:56:37 的原文
        //   `files/tron_raw_answer_number_resp.txt` 逐字：
        //     {"error_code":"wrong_number_code","message":"wrong number code","number_code":null}
        //   「輸入正確數字卻說錯」就是這條。
        //
        // ⚠️ `runCatching`：deviceId 提供方一旦抛异常（加密存储坏了、Keystore 失效），
        //   旧版会在**发请求之前**就炸掉 —— 于是 debugDump 什么都没留、界面只能说
        //   「提交失败：Storage」，而他看到的是「按了没反应」。宁可换一个本次稳定的
        //   兜底 uuid 也要把请求发出去：服务端至少能回一句真话。
        val device = runCatching { deviceIdProvider() }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: fallbackDeviceId
        val bodyJson = when (kind) {
            com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind.NUMBER ->
                """{"deviceId":${jsonString(device)},"numberCode":${jsonString(code.orEmpty())}}"""
            // 自助簽到官方只帶 deviceId（`8424.4b25a4f1.js` 逐字：
            //   `e={deviceId:I.Z.deviceId}` / `[4,c.Z.answerSelfRegistionRollcall(n,e)]`）。
            // 我們先前發的是 `{}` —— 和數字簽到同一個毛病：少一個服務端要的欄位。
            com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind.SELF_REGISTRATION ->
                """{"deviceId":${jsonString(device)}}"""
            com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind.QR -> {
                val data = com.muyao.wanzaihyperos.data.tronclass.RollcallQrCode.submissionData(code)
                """{"data":${jsonString(data)},"deviceId":${jsonString(device)}}"""
            }
            // PLAIN（裸 `/answer`）包體我們**沒有憑據**，維持 `{}` 且不主動給按鈕。
            com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind.PLAIN -> "{}"
        }
        // 只给可调试构建：把他自己按下提交那一次真正发出去的包体留下（业主 2026-10-28 第⑤条）。
        // 没有这一条，签到码只能靠猜；有了它，服务端收到什么就是一串可查的原文。
        debugDump?.invoke("answer_" + kind.name.lowercase(), bodyJson)
        val (status, text) = rawRequest(path, "PUT", bodyJson)
        // 響應原文也留一份（只給可調試構建）：判斷「到底簽上了沒有」靠的就是它。
        debugDump?.invoke("answer_" + kind.name.lowercase() + "_resp", text)
        // 成功判據：**HTTP 200 且服務端把這次點名記成「到了」**。
        //
        // ⚠️ 這裡前後錯過兩次，兩次都是「在猜響應形狀」，記下來防止第三次：
        //
        // 第一版：`data.status == "on_call"` —— 假設響應是 `{"data":{"status":…}}`。
        // 第二版：改成「`data.status` 或 `data.student_status` 都認」，理由是觀察到
        //   清單端點裡 `status` 是細粒度（`on_call_fine`）、`student_status` 是粗粒度
        //   （`on_call`）—— 這個觀察本身對，但**用錯了地方**：那兩個欄位是清單端點
        //   `/api/radar/rollcalls` 裡 rollcall 對象的欄位，不是 `answer` 響應的欄位。
        //
        // ★ 真憑據（2026-11-04 15:16 那次真實提交，`files/tron_raw_answer_qr_resp.txt`，31 B）：
        //     {"id":null,"status":"on_call"}
        //   狀態就在**正文頂層**，沒有 `data` 這一層 —— 兩版都在 `root["data"]` 底下找，
        //   於是永遠取不到、永遠判失敗，界面就吐「服務端收到了，但沒確認簽到」。
        //   業主看到的「已上傳到服務器但是沒確認」正是這一句。
        //
        // ★ 官方 H5 原函數逐字（`https://mobile.hzcu.edu.cn/js/1154.08a25277.js`，
        //   2026-11-04 下載，`/e/tmp/c1154_new.js` 25982 B）：
        //     re=function(e){ … n={data:r.data,deviceId:D.Z.deviceId},
        //       [4,p.Z.answerQRRollcall(r.rollcallId,n)];
        //       case 1:return o=a.sent(), 200===o.status &&
        //         "on_call"===(null===(t=o.data)||void 0===t?void 0:t.status)
        //         ? (…"success"…) : (…ee(o)) }
        //   `o` 是 axios 響應對象：`o.status` 是 HTTP 碼，**`o.data` 就是響應正文**。
        //   所以 `o.data.status` = 正文頂層的 `status` —— 和上面那份 31 B 實樣完全對得上。
        //
        // ⇒ 判據：**正文頂層 `status` 優先**（官方語義），再回落 `data.status` /
        //   `data.student_status`（防禦服務端哪天真的包一層 `data`）。
        //
        // ★ 但**數字簽到與自助簽到不看這個**：這兩支端點的官方實現（`7748.9d913ed8.js`
        //   的 `NumberRollcallAnswer`、`8424.4b25a4f1.js` 的 `AnswerSelfRegistrationRollcall`）
        //   都是 `200===l.status ? (成功) : (失敗)` —— **只看 HTTP 碼，body 一律不解析**。
        //   我們先前拿 QR 那套「必須看到 status」去要求它們，等於自己造了一條服務端
        //   從沒承諾過的契約：哪天服務端回 `{"id":null,"status":null}` 或 `{}`，
        //   業主就會看到「簽到未成功」而他其實已經簽上了。
        //   ⇒ 200 且**沒有 error_code** 即成功（有 error_code 說明服務端確實拒了）。
        val answerState = answerStateOf(text)
        val onCall = answerState != null && answerState in SIGNED_STATUSES
        val errorCode = answerErrorCodeOf(text)
        val statusOnlySuccess = when (kind) {
            com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind.NUMBER,
            com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerKind.SELF_REGISTRATION,
            -> true
            else -> false
        }
        val ok = status == 200 && (onCall || (statusOnlySuccess && errorCode == null))
        return com.muyao.wanzaihyperos.data.tronclass.RollcallAnswerResult(
            ok = ok,
            httpStatus = status,
            // 服務端原話（校驗失敗時它會說「位置不對」「二維碼過期」等）。
            // ⚠️ 只保留短消息，且**不帶請求內容**。
            message = answerMessage(
                text = text,
                status = status,
                onCall = onCall,
                state = answerState,
                // 只認 HTTP 碼那兩支：成功了就別再讓 body 的缺席把它說成失敗。
                statusOnlyOk = statusOnlySuccess && ok,
            ),
        )
    }

    /**
     * 從簽到響應裡取出「這次簽到目前記成什麼狀態」。
     *
     * 三種形狀按**證據強弱**排隊試，第一種就是官方 H5 的語義：
     *
     * 1. **正文頂層 `status`** —— 官方 `o.data?.status`（`o` 是 axios 響應對象，
     *    `o.data` 即正文）。實樣 `{"id":null,"status":"on_call"}`（2026-11-04 15:16）。
     * 2. `data.status` / `data.student_status` —— 防禦性保留：萬一哪天服務端真的
     *    包一層 `data`，也不用再改一次判據。
     * 3. `student_rollcall_status` —— 少數端點用這個名字指同一件事。
     *
     * 一層都取不到就回 null（= 說不清），由 [answerMessage] 給出「說不清」的說法，
     * **不要靠猜**。
     */
    private fun answerStateOf(text: String): String? {
        val root = runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: return null
        root["status"].asStringOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
        (root["data"] as? JsonObject)?.let { body ->
            body["status"].asStringOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
            body["student_status"].asStringOrNull()?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return root["student_rollcall_status"].asStringOrNull()?.takeIf { it.isNotBlank() }
    }

    /**
     * 響應裡的錯誤碼（`error_code`），沒有就回 null。
     *
     * 用來區分「這次是服務端明確拒了」還是「只是 body 沒帶 status」：
     * 數字簽到與自助簽到的官方實現只看 HTTP 碼，body 缺席不等於失敗，
     * 但**有 `error_code` 就一定真的失敗了**。
     */
    private fun answerErrorCodeOf(text: String): String? {
        val obj = runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull()
        return obj?.get("error_code").asStringOrNull()?.takeIf { it.isNotBlank() }
    }

    /**
     * 把簽到響應翻成一句能給他看的話。
     *
     * 服務端的可讀消息在 `message` / `msg` / `error` 裡；校驗失敗時常常**只有**
     * `error_code`（例如 `qr_code_expired`），所以這裡兩邊都認。
     * 只吐短句，且**絕不寫日誌**（響應是外部文字）。
     *
     * @param state 響應裡讀到的考勤狀態原文（`on_call_fine` 這類）。**只用來查本地碼表**，
     *   原樣吐出服務端枚舉等於讓他讀英文，所以走 [attendanceStateText]。
     * @param statusOnlyOk 這支端點的成功判據只是 HTTP 200（數字簽到 / 自助簽到），
     *   且這次確實 200 了 —— 那麼 body 裡沒有一個「已到」的狀態**不是**問題，
     *   不要再說「沒確認簽到」。
     */
    private fun answerMessage(
        text: String,
        status: Int,
        onCall: Boolean,
        state: String?,
        statusOnlyOk: Boolean = false,
    ): String {
        val obj = runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull()
        val raw = obj?.get("message").asStringOrNull()
            ?: obj?.get("msg").asStringOrNull()
            ?: obj?.get("error").asStringOrNull()
        val human = obj?.get("error_code").asStringOrNull()?.let { rollcallErrorText(it) }
        val fallback = when {
            statusOnlyOk -> AppI18n.s(R.string.i18n_demo_0275)
            status != 200 -> AppI18n.s(R.string.i18n_net_0063)
            onCall -> AppI18n.s(R.string.i18n_demo_0275)
            else -> attendanceStateText(state)?.let { AppI18n.f(R.string.i18n_net_0064, it) }
                ?: AppI18n.s(R.string.i18n_net_0065)
        }
        return listOf(raw?.let { safeRequestText(it, 120) }?.takeIf { it.isNotBlank() }, human)
            .filterNotNull()
            .joinToString(" · ")
            .ifBlank { fallback }
    }

    /**
     * 考勤狀態原文 -> 一句中文（**只認官方枚舉**，認不出就回 null，不回顯原文）。
     *
     * 碼表逐字來自 `build/recon/tron/all3.txt` offset 1424349 那組枚舉：
     * `absent / on_call_fine / on_call_arrive_late / on_call_leave_early /
     *  on_call_arrive_late_leave_early / on_personal_leave / on_sick_leave / …`
     */
    private fun attendanceStateText(state: String?): String? = when (state) {
        "on_call", "on_call_fine" -> AppI18n.s(R.string.i18n_data_tron_0031)
        "on_call_arrive_late" -> AppI18n.s(R.string.i18n_data_tron_0034)
        "on_call_leave_early" -> AppI18n.s(R.string.i18n_data_tron_0081)
        "on_call_arrive_late_leave_early" -> AppI18n.s(R.string.i18n_data_tron_0082)
        "on_leave", "on_personal_leave" -> AppI18n.s(R.string.i18n_data_tron_0083)
        "on_sick_leave" -> AppI18n.s(R.string.i18n_data_tron_0084)
        "on_public_leave" -> AppI18n.s(R.string.i18n_data_tron_0085)
        "on_physiological_leave" -> AppI18n.s(R.string.i18n_data_tron_0086)
        "on_funeral_leave" -> AppI18n.s(R.string.i18n_data_tron_0087)
        "on_mental_health_leave" -> AppI18n.s(R.string.i18n_data_tron_0088)
        "absent" -> AppI18n.s(R.string.i18n_data_tron_0033)
        "other" -> AppI18n.s(R.string.i18n_demo_0121)
        else -> null
    }

    /** 官方錯誤碼 -> 一句中文（碼表逐字來自 mobile.hzcu.edu.cn 的錯誤碼枚舉）。 */
    private fun rollcallErrorText(code: String): String? = when (code) {
        // 官方 i18n 逐字：`errorMsg.wrongNumberCode` = 「签到密码错误，请重试」。
        // 這個碼只出現在數字簽到，叫「密碼」比叫「數字」貼近學校自己的說法。
        "wrong_number_code" -> AppI18n.s(R.string.i18n_net_0066)
        "rollcall_unknown_student" -> AppI18n.s(R.string.i18n_net_0067)
        "rollcall_already_closed" -> AppI18n.s(R.string.i18n_net_0068)
        "not_found_qr_rollcall" -> AppI18n.s(R.string.i18n_net_0069)
        "no_request_data" -> AppI18n.s(R.string.i18n_net_0070)
        "invalid_qr_create_time" -> AppI18n.s(R.string.i18n_net_0071)
        "invalid_create_time_hash" -> AppI18n.s(R.string.i18n_net_0072)
        "qr_code_expired" -> AppI18n.s(R.string.i18n_net_0073)
        "invalid_ip_address" -> AppI18n.s(R.string.i18n_net_0074)
        "rollcall_device_already_in_use" -> AppI18n.s(R.string.i18n_net_0075)
        "rollcall_position_invalid" -> AppI18n.s(R.string.i18n_net_0076)
        else -> null
    }

    // -------------------------------------------------------------------------
    // 共用的請求與重試（**只有一處**決定「會話失效了怎麼辦**）
    //
    // 先前 `todos` 與 `recentCourses` 各寫了一遍「首次失敗→重換 sessionID→再試」，
    // 加第三、第四個接口就會出現四份幾乎一樣的邏輯 —— 那種重複的代價不是行數，
    // 是**它們會各自演化**（有一處忘了重試、有一處重試兩次）。
    // 所以抽在這裡，新接口只寫「路徑 + 怎麼解析」。
    // -------------------------------------------------------------------------

    /**
     * 發一個帶 sessionID 的請求，**失敗且屬於會話問題時自動重換一次**。
     *
     * @param parse 解析器；只負責把 JSON 變成模型。
     */
    private suspend fun <T> parseListOf(
        path: String,
        label: String,
        forceRefresh: Boolean = false,
        parse: (JsonObject) -> List<T>,
    ): List<T> = parse(requestJson(path, label, forceRefresh = forceRefresh))

    /**
     * 與 [parseListOf] 相同，但解析器吃的是**原始 JSON 元素**。
     *
     * 為什麼需要它：這個站的回應外層不統一 —— 同類資料可能是
     * `{bulletins:[...]}`、`{data:[...]}` 或直接 `[...]`。
     * 把「認外層」的責任放在**解析器**（那裡能一次處理三種），
     * 而不是在這裡硬轉成 `JsonObject`（那會讓 `[...]` 直接失敗）。
     */
    private suspend fun <T> parseElementOf(
        path: String,
        label: String,
        forceRefresh: Boolean = false,
        parse: (kotlinx.serialization.json.JsonElement?) -> List<T>,
    ): List<T> = parse(requestElement(path, label, forceRefresh))

    private suspend fun requestElement(
        path: String,
        label: String,
        forceRefresh: Boolean = false,
    ): kotlinx.serialization.json.JsonElement {
        val identity = currentIdentity()
        return reads.run(RequestKey(identity, "GET", path, forceRefresh)) {
            requireCurrent(identity)
            val ttl = TronRequestPolicy.ttlMs(path)
            val store = cache?.takeIf { identity != null && ttl > 0 && it.cacheable(path, "GET") }
            val cacheGeneration = store?.writeGeneration()
            if (!forceRefresh && store != null && identity != null) {
                store.get("tronclass", identity, path, ttl)?.let { body ->
                    val parsed = runCatching { decodeResponse(path, label, 200, body) }.getOrNull()
                    if (parsed != null) {
                        requireCurrent(identity)
                        return@run parsed
                    }
                    store.invalidate("tronclass", identity, path)
                }
            }
            var sid = obtainSession(identity)
            val element = try {
                val (status, body) = netRequest(path, "GET", null, sid, identity)
                decodeResponse(path, label, status, body)
            } catch (error: HzcuException.LoginExpired) {
                requireCurrent(identity)
                sid = obtainSession(identity, forceRefresh = true, rejected = sid)
                val (status, body) = netRequest(path, "GET", null, sid, identity)
                decodeResponse(path, label, status, body)
            }
            requireCurrent(identity)
            if (store != null && identity != null && cacheGeneration != null) {
                store.putIfCurrent("tronclass", identity, path, element.toString(), cacheGeneration) {
                    currentIdentity() == identity
                }
            }
            requireCurrent(identity)
            element
        }.also { requireCurrent(identity) }
    }

    private fun decodeResponse(
        path: String, label: String, status: Int, body: String,
    ): kotlinx.serialization.json.JsonElement {
        if (TronRequestPolicy.authenticationFailure(status, body)) {
            throw HzcuException.LoginExpired(AppI18n.s(R.string.i18n_net_0077))
        }
        if (status != 200) throw HzcuException.HttpStatus(status, TRON_BASE + path, AppI18n.f(R.string.i18n_net_0078, label))
        if (body.trimStart().startsWith("<")) throw HzcuException.Parse(AppI18n.f(R.string.i18n_net_0079, label))
        val parsed = runCatching { Json.parseToJsonElement(body) }.getOrNull()
            ?: throw HzcuException.Parse(AppI18n.f(R.string.i18n_net_0080, label))
        if (!TronRequestPolicy.validContract(path, parsed)) throw HzcuException.Parse(AppI18n.f(R.string.i18n_net_0081, label))
        return parsed
    }

    private suspend fun requestJson(
        path: String,
        label: String,
        method: String = "GET",
        forceRefresh: Boolean = false,
    ): JsonObject {
        check(method == "GET")
        return requestElement(path, label, forceRefresh) as? JsonObject
            ?: throw HzcuException.Parse(AppI18n.f(R.string.i18n_net_0082, label))
    }

    /**
     * 最底層：發一個請求，回 (狀態碼, 正文)。
     *
     * ⚠️ 同步 OkHttp，**必須在 IO 線程**（Main 上會 NetworkOnMainThreadException，
     * 真機踩過）。
     */
    private suspend fun rawRequest(
        path: String,
        method: String,
        jsonBody: String?,
        sid: String? = null,
    ): Pair<Int, String> {
        val identity = currentIdentity()
        // Mutations are deliberately outside single-flight/cache and never retried.
        val result = netRequest(path, method, jsonBody, sid ?: obtainSession(identity), identity)
        if (TronRequestPolicy.authenticationFailure(result.first, result.second)) {
            throw HzcuException.LoginExpired(AppI18n.s(R.string.i18n_net_0077))
        }
        return result
    }

    /** 真正發網絡請求的那一層（緩存與後臺再取都複用它，**自己不看緩存**）。 */
    private suspend fun netRequest(
        path: String,
        method: String,
        jsonBody: String?,
        sid: String,
        identity: RequestIdentity?,
    ): Pair<Int, String> = limiter.gate(path.substringBefore('?')) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            requireCurrent(identity)
            val builder = Request.Builder()
                .url(TRON_BASE + path)
                .header("X-SESSION-ID", sid)
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Accept", "application/json, text/plain, */*")
            when (method) {
                "GET" -> builder.get()
                "PUT" -> builder.put((jsonBody ?: "{}").toRequestBody(JSON_TYPE))
                else -> builder.post((jsonBody ?: "{}").toRequestBody(JSON_TYPE))
            }
            http.newCall(builder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                requireCurrent(identity)
                if (TronRequestPolicy.authenticationFailure(resp.code, body, resp.header("Location"))) {
                    throw HzcuException.LoginExpired(AppI18n.s(R.string.i18n_net_0077))
                }
                resp.code to body
            }
        }
    }

    @Deprecated("Pass forceRefresh = true to the intended read instead")
    fun bypassCacheOnce() = Unit

    /** 只讀接口的本地緩存（由 `AppGraph` 裝上；null = 不緩存，單測與 preview 就是這個）。 */
    var cache: ResponseCache? = null

    /**
     * 從回應裡取服務端的短消息（給使用者看）。取不到就給個通用說法。
     *
     * @param fallback 兜底文字。**由呼叫方給**：簽到失敗與作業提交失敗是兩回事，
     *   把「签到未成功」顯示在作業提交失敗的橫幅上，使用者會以為按錯了地方。
     * ⚠️ 回傳值來自服務端：**限長、不帶請求內容、不寫日誌**（見 `Redaction`）。
     */
    private fun extractMessage(text: String, fallback: String): String {
        val obj = runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: return fallback
        val msg = obj["message"].asStringOrNull()
            ?: obj["msg"].asStringOrNull()
            ?: obj["error"].asStringOrNull()
        return msg?.let { safeRequestText(it, 120) }?.takeIf { it.isNotBlank() } ?: fallback
    }

    /** 最小 JSON 字串轉義（值可能含引號/反斜線）。**實作在 [jsonQuote]，這裡只是本類的別名。** */
    private fun jsonString(v: String): String = jsonQuote(v)

    companion object {
        /** 接口域（**不是** mobile.hzcu.edu.cn，見類註釋）。 */
        private const val TRON_BASE = "https://courses.hzcu.edu.cn"
        private val JSON_TYPE = "application/json".toMediaType()

        /**
         * 課程清單的頁大小。
         *
         * 實測我們學校是 37 門（含歷來學期）。取 60 是留一倍餘裕 ——
         * 寧可多要一點也不要有課看不到（見 [myCourses] 的註釋）。
         */
        private const val PAGE_SIZE = 60

        /**
         * 服務端把這次點名記成「人到了」的那些狀態。
         *
         * 為什麼是一個**集合**而不是一個字串：官方有粗細兩套考勤枚舉
         * （`on_call` / `on_call_fine` / `on_call_arrive_late` ……，見
         * `build/recon/tron/all3.txt` offset 1424349），而不管哪一套，
         * 「到了」都只有 `on_call` 這一個前綴；遲到早退仍是到了，只是有異常。
         *
         * 請假（`on_*_leave`）與缺勤（`absent`）**不算簽到**——那些是「沒到但被批准」，
         * 把請假判成功等於告訴他「你簽上了」，而實際上他一節課都沒出席。
         */
        private val SIGNED_STATUSES = setOf(
            "on_call",
            "on_call_fine",
            "on_call_arrive_late",
            "on_call_leave_early",
            "on_call_arrive_late_leave_early",
        )
    }
}
