package com.muyao.wanzaihyperos.data.cjh52

import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.metaOrNull
import com.muyao.wanzaihyperos.data.portal.NOTICE_REFRESH_INTERVAL_MS
import com.muyao.wanzaihyperos.data.repo.AccountEpoch
import com.muyao.wanzaihyperos.net.Cjh52Client
import com.muyao.wanzaihyperos.net.HzcuClient
import com.muyao.wanzaihyperos.net.HzcuRateLimiter
import com.muyao.wanzaihyperos.session.InMemorySecureStore
import com.muyao.wanzaihyperos.session.PortalSession
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

class CampusFeedRepositoriesTest {

    private class FakeRig(
        private val handler: (path: String, body: String) -> Pair<Int, String>,
    ) : AutoCloseable {
        val epoch = AccountEpoch().apply { activate("synthetic-A") }
        val calls = CopyOnWriteArrayList<Pair<String, String>>()

        private val http = OkHttpClient.Builder().retryOnConnectionFailure(false).addInterceptor { chain ->
            val request = chain.request()
            val path = request.url.encodedPath
            val buffer = Buffer()
            request.body?.writeTo(buffer)
            val bodyText = buffer.readUtf8()
            calls += path to bodyText
            val (code, reply) = handler(path, bodyText)
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("OK")
                .body(reply.toResponseBody("application/json".toMediaType()))
                .build()
        }.build()

        private val session = PortalSession(InMemorySecureStore()).apply {
            save("synthetic-portal", "synthetic-A", "{}")
        }

        val client = Cjh52Client(
            transport = HzcuClient.create(
                session,
                portalBaseUrl = "https://synthetic.invalid",
                epoch = epoch,
                rateLimiter = HzcuRateLimiter.forTesting(0, 0),
                maxAttempts = 1,
                httpClient = http,
            ).apply { renewLog = {} },
            tokenProvider = { "synthetic-token" },
            epoch = epoch,
        )

        override fun close() {
            http.dispatcher.executorService.shutdownNow()
            http.connectionPool.evictAll()
        }
    }

    @Test fun noticeRefreshIntervalIsOneMinute() {
        assertEquals(60 * 1000L, NOTICE_REFRESH_INTERVAL_MS)
    }

    @Test fun activityListUsesPageOneParsesKeyFallbackAndSurfacesSilentRefreshErrors() = runBlocking {
        withTimeout(8000) {
            var failNext = false
            FakeRig { path, body ->
                if (failNext) {
                    200 to """{"code":500,"msg":"service busy","data":null}"""
                } else {
                    val req = Json.parseToJsonElement(body).jsonObject
                    assertEquals(0, req["pageNum"]!!.jsonPrimitive.int)
                    assertEquals(20, req["pageSize"]!!.jsonPrimitive.int)
                    200 to """{"code":200,"msg":"ok","data":{"data":[{"key":"abcdef0123456789abcdef01","name":"春季市集","state":"published","kind":"鼓励参加","address":"中心广场","startTime":"2027-04-18T09:00:00+08:00","endTime":"2027-04-18T12:00:00+08:00","registrationDeadline":"2027-04-17T20:00:00+08:00","introduction":"<p>公益活动</p>","unlimitedRegistration":true,"registeredCount":12}]}}"""
                }
            }.use { rig ->
                val repo = LiveCampusActivityRepository(rig.client, clock = { 1000L }, epoch = rig.epoch)
                repo.refresh(silent = false)
                val first = repo.state.value as ListState.Content
                assertEquals(1, first.items.size)
                assertEquals("abcdef0123456789abcdef01", first.items.single().id)
                assertEquals("鼓励参加", first.items.single().type)
                assertEquals("春季市集", first.items.single().name)
                assertTrue(first.items.single().unlimitedRegistration)
                assertEquals("公益活动", first.items.single().introduction)

                failNext = true
                repo.refresh(silent = true)
                val after = repo.state.value as ListState.Content
                assertEquals(1, after.items.size)
                assertTrue(after.meta.stale)
                assertNotNull(after.meta.lastRefreshError)
            }
        }
    }

    @Test fun labourListUsesPageOneAndRegisterSelfSendsNumericUserSid() = runBlocking {
        withTimeout(8000) {
            var failList = false
            FakeRig { path, body ->
                when (path) {
                    "/dapi/v2/activity/labour_service/find_labours_with_self_scope" -> {
                        if (failList) {
                            200 to """{"code":500,"msg":"temporary failure","data":null}"""
                        } else {
                            val req = Json.parseToJsonElement(body).jsonObject
                            assertEquals(0, req["pageNum"]!!.jsonPrimitive.int)
                            200 to """{"code":200,"msg":"ok","data":{"data":[{"id":"abcdef0123456789abcdef02","name":"绿地养护","state":"published","address":"生态园","startTime":1808285400000,"endTime":1808294400000,"registrationDeadline":1808215200000,"registrationNumber":30,"registeredCount":10,"content":"<p>整理环境</p>"}]}}"""
                        }
                    }
                    "/dapi/v2/activity/labour_service/multi_register" -> {
                        val req = Json.parseToJsonElement(body).jsonObject
                        assertEquals("abcdef0123456789abcdef02", req["id"]!!.jsonPrimitive.content)
                        val fellow = req["fellows"]!!.jsonArray.single().jsonPrimitive
                        assertFalse(fellow.isString)
                        assertEquals(987654L, fellow.long)
                        200 to """{"code":200,"msg":"ok","data":null}"""
                    }
                    else -> {
                        200 to """{"code":200,"msg":"ok","data":{"user":{"sid":"987654"},"school":{"sid":"1"}}}"""
                    }
                }
            }.use { rig ->
                val repo = LiveCampusLabourRepository(rig.client, clock = { 2000L }, epoch = rig.epoch)
                repo.refresh(silent = false)
                val first = repo.state.value as ListState.Content
                assertEquals("绿地养护", first.items.single().name)
                assertEquals(1808285400000L, first.items.single().startMillis)

                val result = repo.registerSelf("abcdef0123456789abcdef02")
                assertTrue(result.ok)

                failList = true
                repo.refresh(silent = true)
                val after = repo.state.value as ListState.Content
                assertEquals(1, after.items.size)
                assertTrue(after.meta.stale)
                assertNotNull(after.metaOrNull?.lastRefreshError)
            }
        }
    }

    @Test fun cjh52SignatureUsesSha256BodyAndSha512Qw() {
        val headers = com.muyao.wanzaihyperos.net.Cjh52Signature.sign(
            path = "/dapi/v2/activity/lecture_service/find_lectures",
            bodyJson = """{"pageNum":1,"pageSize":20}""",
            appCode = "6",
            timestampMillis = 1700000000000L,
            nonce = "AbCdEfGhIjKlMnOp",
        )
        assertEquals("AbCdEfGhIjKlMnOp", headers.xBd)
        assertEquals("1700000000000", headers.xXw)
        assertEquals(128, headers.xQw.length)
        val expectedBody = java.security.MessageDigest.getInstance("SHA-256")
            .digest("""{"pageNum":1,"pageSize":20}""".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val expectedQw = java.security.MessageDigest.getInstance("SHA-512")
            .digest(("${'$'}4holys**t6${expectedBody}dEfGhIjK1700000000000/dapi/v2/activity/lecture_service/find_lectures").toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        assertEquals(expectedQw, headers.xQw)
    }

    @Test fun directInfoRepositoryMergesActiveAndFinishedAndUsesDirectInformationId() = runBlocking {
        withTimeout(8000) {
            FakeRig { path, body ->
                when (path) {
                    "/dapi/v2/school_manager/direct_information_service/get_my_direct_information_list_for_app" -> {
                        val req = Json.parseToJsonElement(body).jsonObject
                        val finished = req["finished"]!!.jsonPrimitive.content.toBoolean()
                        if (!finished) {
                            200 to """{"code":200,"msg":"ok","data":{"data":[{"id":"d1","title":"活跃直达","publishTime":"2026-12-25 10:00","read":false}]}}"""
                        } else {
                            200 to """{"code":200,"msg":"ok","data":{"data":[{"id":"d1","title":"活跃直达","publishTime":"2026-12-25 10:00","read":false},{"id":"d2","title":"历史直达","publishTime":"2026-12-20 09:00","read":true}]}}"""
                        }
                    }
                    "/dapi/v2/school_manager/direct_information_service/get_direct_information_detail_for_app" -> {
                        val req = Json.parseToJsonElement(body).jsonObject
                        assertEquals("d1", req["directInformationId"]!!.jsonPrimitive.content)
                        200 to """{"code":200,"msg":"ok","data":{"id":"d1","title":"活跃直达","memo":"<p>正文内容</p>","collegeName":"学工部","read":false}}"""
                    }
                    else -> 200 to """{"code":200,"msg":"ok","data":{}}"""
                }
            }.use { rig ->
                val repo = LiveDirectInfoRepository(rig.client, clock = { 3000L }, epoch = rig.epoch)
                repo.refresh(silent = false)
                val list = (repo.state.value as ListState.Content).items
                assertEquals(listOf("d1", "d2"), list.map { it.id })
                assertFalse(list.first().read)

                val detail = repo.fetchDetail("d1").getOrThrow()
                assertEquals("正文内容", detail.memo)
                assertEquals("学工部", detail.collegeName)
            }
        }
    }

    @Test fun demoRepositoriesToggleRegistrationInMemory() = runBlocking {
        val activities = DemoCampusActivityRepository()
        val actId = (activities.state.value as ListState.Content).items.first().id
        assertTrue(activities.fetchRegistration(actId).getOrThrow() is ActivityRegistrationState.NotRegistered)
        assertTrue(activities.register(actId).ok)
        assertTrue(activities.fetchRegistration(actId).getOrThrow() is ActivityRegistrationState.Registered)
        assertTrue(activities.cancelRegister(actId).ok)
        assertTrue(activities.fetchRegistration(actId).getOrThrow() is ActivityRegistrationState.NotRegistered)

        val labours = DemoCampusLabourRepository()
        val labId = (labours.state.value as ListState.Content).items.first().id
        assertFalse(labours.fetchIsRegistered(labId).getOrThrow())
        assertTrue(labours.registerSelf(labId).ok)
        assertTrue(labours.fetchIsRegistered(labId).getOrThrow())
        assertTrue(labours.cancelRegister(labId).ok)
        assertFalse(labours.fetchIsRegistered(labId).getOrThrow())
    }
}
