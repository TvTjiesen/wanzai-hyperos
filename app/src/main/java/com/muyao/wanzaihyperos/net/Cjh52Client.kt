package com.muyao.wanzaihyperos.net

import com.muyao.wanzaihyperos.data.repo.AccountEpoch
import com.muyao.wanzaihyperos.ui.web.Cjh52Recovery
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.muyao.wanzaihyperos.R
import com.muyao.wanzaihyperos.data.AppI18n

/**
 * 「浙大城市学院场景管理」（CJH52）的接口层。
 *
 * ### 为什么单独一个客户端
 *
 * CJH52 是**另一套系统**，与门户/学在城院三套并存。它与门户的差别（全部来自
 * `docs/B0-CJH52-CONTRACT.md` 的真机取证，不是猜的）：
 *
 * 1. **回应信封不同** —— `{code, error, msg, data, version, path, requestId, timestamp, msgCode}`，
 *    而不是门户的 `{code, success, message, data}`。
 *    **HTTP 状态几乎恒为 200，成败在 `code`**。所以不能复用 [HzcuClient.unwrap]。
 * 2. **认证方式不同** —— 只要 `Authorization: Bearer <token>`。
 *    实测证明：`X-QW` 签名的**值不被校验**（正确与乱填结果一致），`App-Code` 也不是必需的。
 *    所以这里**不实现签名** —— 实现了也是自欺（见契约文档 §1）。
 * 3. **token 形态不同** —— 是 **UUID(36)**，不是 JWT。
 *
 * ### 复用什么
 *
 * 复用 [HzcuClient] 的**传输层**（`send`）：限流器、Cookie 罐、脱敏、超时、重试策略
 * 都在那一层，没必要重造。本类只负责「拼请求 + 解析这家的信封 + 映射成模型」。
 *
 * ### 凭据纪律
 *
 * token 只作为 `Authorization` 头传出去，**永不进日志、不进异常**。
 * [toString] 与所有日志只印长度。
 */
class Cjh52Client(
    private val transport: HzcuClient,
    private val tokenProvider: () -> String?,
    private val onUnauthorized: () -> Unit = {},
    private val epoch: AccountEpoch? = null,
) {
    internal var recovery: Cjh52Recovery? = null

    /**
     * 调一个 CJH52 接口并解析它的信封。
     *
     * @param path `/dapi/v2/...` 形式
     * @param body JSON 包体（该站的读接口几乎都是 POST + JSON）
     */
    suspend fun post(path: String, body: JsonObject = buildJsonObject { }): JsonObject {
        val ownerToken = epoch?.token()
        currentCoroutineContext().ensureActive()
        requireCurrent(ownerToken)
        val coordinator = recovery
        if (coordinator != null && ownerToken != null) {
            val canReplay = path in RECOVERABLE_READS
            var credential = coordinator.current(ownerToken)
                ?: (if (canReplay) coordinator.ensure(ownerToken) else null)
                ?: throw HzcuException.LoginExpired(AppI18n.s(R.string.i18n_net_0001))
            repeat(2) { attempt ->
                try {
                    return postInner(path, body, ownerToken, credential.token).also { requireCurrent(ownerToken) }
                } catch (error: HzcuException.LoginExpired) {
                    currentCoroutineContext().ensureActive()
                    requireCurrent(ownerToken)
                    coordinator.reject(ownerToken, credential, allowRecovery = canReplay && attempt == 0)
                    if (!canReplay || attempt != 0) throw error
                    credential = coordinator.ensure(ownerToken) ?: throw error
                }
            }
            error("Unreachable")
        }
        val used = tokenProvider()
        return try {
            postInner(path, body, ownerToken, used).also { requireCurrent(ownerToken) }
        } catch (error: HzcuException.LoginExpired) {
            currentCoroutineContext().ensureActive()
            requireCurrent(ownerToken)
            if (epoch == null) {
                if (tokenProvider() == used) onUnauthorized()
            } else if (ownerToken == null || !epoch.publish(ownerToken) {
                if (tokenProvider() == used) onUnauthorized()
            }) {
                throw CancellationException("Account changed")
            }
            requireCurrent(ownerToken)
            throw error
        }
    }

    private fun requireCurrent(token: Long?) {
        if (epoch != null && (token == null || !epoch.isCurrent(token))) throw CancellationException("Account changed")
    }

    private suspend fun postInner(path: String, body: JsonObject, ownerToken: Long?, token: String?): JsonObject {
        requireCurrent(ownerToken)
        if (token.isNullOrEmpty()) {
            // 没有 token 就别发请求：实测无 Authorization 会回 code=401，
            // 提前抛出能给出更准确的文案（「需要先登录」而不是「没有权限」）。
            // ★ 日志只记「没有 token」这个事实，不记任何值 —— 便于排查
            //   「是没存进去，还是存了但没带上」这两件完全不同的事。
            throw HzcuException.LoginExpired(AppI18n.s(R.string.i18n_net_0002))
        }

        val raw = transport.send(
            HzcuRequest.url(
                url = HzcuEndpoints.CJH52_BASE_URL.trimEnd('/') + path,
                method = "POST",
                jsonBody = body,
                headers = mapOf(
                    "Authorization" to "Bearer $token",
                    // 租户参数。实测学生端为 "6"；带上更稳妥（服务端当前不校验，
                    // 但契约文档 §9 提示多校环境可能需要）。
                    "App-Code" to appCode,
                    "platform" to "H5",
                    "lang" to "zh-CN",
                ) + Cjh52Signature.sign(
                    path = path,
                    bodyJson = body.toString(),
                    appCode = appCode,
                    timestampMillis = System.currentTimeMillis(),
                    nonce = Cjh52Signature.randomNonce(),
                ).asMap(),
            ),
            context = "CJH52 $path",
            maxAttempts = 1,
            ownerToken = ownerToken,
        )
        currentCoroutineContext().ensureActive()
        requireCurrent(ownerToken)

        if (raw.statusCode == CODE_UNAUTHORIZED) throw HzcuException.LoginExpired(AppI18n.s(R.string.i18n_net_0003), details = raw.logShape)
        val bodyText = raw.body
        val root = runCatching {
            kotlinx.serialization.json.Json.parseToJsonElement(bodyText) as? JsonObject
        }.getOrNull() ?: throw HzcuException.Parse(
            AppI18n.s(R.string.i18n_net_0004),
            details = raw.logShape,
        )

        val code = root["code"].asIntOrNull()
            ?: throw HzcuException.Parse(AppI18n.s(R.string.i18n_net_0005), details = raw.logShape)

        if (code != CODE_OK) {
            // 401 是这家表达「没权限 / 没登录」的方式 —— 归到 LoginExpired，
            // 让上层走「重新登录」而不是「网络错误」（与门户的判据保持一致）。
            if (code == CODE_UNAUTHORIZED) {
                throw HzcuException.LoginExpired(
                    safeRequestText(root["msg"].asStringOrNull() ?: AppI18n.s(R.string.i18n_net_0003), 160),
                    details = raw.logShape,
                )
            }
            // 其余业务码用服务端原文 —— 学校写的「查无用户」比我们翻译的准。
            throw HzcuException.Api(
                code = code,
                message = safeRequestText(root["msg"].asStringOrNull() ?: AppI18n.f(R.string.i18n_net_0006, code), 160),
                details = raw.logShape,
            )
        }

        return root
    }

    /** 取 `data` 对象；不是对象就抛 Parse。 */
    suspend fun postForObject(path: String, body: JsonObject = buildJsonObject { }): JsonObject =
        post(path, body)["data"].asObjectOrNull()
            ?: throw HzcuException.Parse(AppI18n.s(R.string.i18n_net_0007))

    /**
     * 取 `data` 数组。
     *
     * ⚠️ **空态是 `[]` 而不是 `null`**（考勤接口实测如此）。
     * 所以这里把「data 为 null」与「data 为 []」都归一成**空列表**，
     * 而不是让 null 变成一个需要上层特殊处理的第三种状态。
     */
    suspend fun postForArray(path: String, body: JsonObject = buildJsonObject { }): List<JsonObject> {
        val element = post(path, body)["data"]
        if (element == null || element is kotlinx.serialization.json.JsonNull) return emptyList()
        val array = element.asArrayOrNull()
            ?: throw HzcuException.Parse(AppI18n.s(R.string.i18n_net_0008))
        return array.mapNotNull { it.asObjectOrNull() }
    }

    /**
     * 租户参数。**不写死成 "6"** —— 契约文档 §9 提到这是多校共用 SaaS，
     * 写死会让多校环境出错。实际取值链在 [Cjh52Tenant]。
     */
    private val appCode: String get() = Cjh52Tenant.appCode()

    override fun toString(): String =
        AppI18n.f(R.string.i18n_net_0009, tokenProvider()?.length ?: 0)

    companion object {
        private val RECOVERABLE_READS = setOf(
            HzcuEndpoints.CJH52_GET_USER_BY_TOKEN_PATH,
            HzcuEndpoints.CJH52_CLASS_INFO_BY_UID_PATH,
            HzcuEndpoints.CJH52_CURRENT_ATTENDANCE_PATH,
            HzcuEndpoints.CJH52_NOTICE_READER_PATH,
            HzcuEndpoints.CJH52_EXAM_LIST_PATH,
            HzcuEndpoints.CJH52_KQA_SCORE_PATH,
            HzcuEndpoints.CJH52_PHYSIQUE_PATH,
            HzcuEndpoints.CJH52_CREDIT_PROGRESS_PATH,
            HzcuEndpoints.CJH52_ACTIVITY_MONTHS_PATH,
            HzcuEndpoints.CJH52_USER_INFO_PATH,
            HzcuEndpoints.CJH52_CLAZZ_INFO_PATH,
            "/dapi/v2/activity/lecture_service/find_lectures",
            "/dapi/v2/activity/lecture_service/find_lecture",
            "/dapi/v2/activity/lecture_service/find_my_register",
            "/dapi/v2/activity/lecture_service/is_evaluated",
            "/dapi/v2/activity/activity_service/find_activity_abstract",
            "/dapi/v2/activity/activity_service/find_registration",
            "/dapi/v2/activity/activity_service/find_registration_count",
            "/dapi/v2/activity/activity_service/find_is_must",
            "/dapi/v2/activity/activity_service/find_kind",
            "/dapi/v2/activity/activity_service/find_activities_with_self_scope",
            "/dapi/v2/activity/labour_service/find_labour",
            "/dapi/v2/activity/labour_service/is_registered",
            "/dapi/v2/activity/labour_service/find_labours_with_self_scope",
            "/dapi/v2/school_manager/student_evaluate_service/find_student_if_write_by_batch_id_and_teacher_id",
            "/dapi/v2/school_manager/direct_information_service/get_my_direct_information_list_for_app",
            "/dapi/v2/school_manager/direct_information_service/get_direct_information_detail_for_app",
            "/dapi/v2/autoform/autoform_service/query_group_schema",
            "/dapi/v2/autoform/document_service/find_document_by_id",
        )

        /** 该站的「成功」。注意这是**业务码**，不是 HTTP 状态。 */
        const val CODE_OK = 200

        /** 该站表达「没权限 / 没登录」。 */
        const val CODE_UNAUTHORIZED = 401

        /** Legacy diagnostic API; never exposes credential characters or a reusable checksum. */
        fun fingerprint(token: String?): String =
            if (token.isNullOrEmpty()) AppI18n.s(R.string.i18n_net_0010) else AppI18n.f(R.string.i18n_net_0011, token.length)
    }
}

/**
 * 租户参数取值链。
 *
 * 实测学生端 `localStorage["school"] = "6"`、`window.__ENV_APPCODE__ = 6`。
 * 但那是**浏览器里**的值；原生侧没有 localStorage，
 * 所以这里保留一个可注入的取值点，默认回落 `"6"`（当前唯一在用的租户）。
 *
 * **刻意不做成全局可变单例**（那会让并发测试互相污染）；
 * 需要换租户时构造 [Cjh52Client] 前设置。
 */
object Cjh52Tenant {
    /**
     * 当前租户码。默认 `"6"`（浙大城市学院，appCode=6）。
     *
     * 之所以敢给默认值：契约文档 §1 的实测证明**服务端当前不校验它**，
     * 所以默认值不会导致请求失败；给默认值只是为了让代码不必处理 null。
     */
    @Volatile
    var override: String? = null

    fun appCode(): String = override ?: DEFAULT

    const val DEFAULT = "6"
}
