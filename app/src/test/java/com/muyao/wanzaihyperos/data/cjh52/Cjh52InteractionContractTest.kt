package com.muyao.wanzaihyperos.data.cjh52

import com.muyao.wanzaihyperos.net.Cjh52Signature
import com.muyao.wanzaihyperos.net.HzcuException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class Cjh52InteractionContractTest {
    private fun obj(text: String): JsonObject = Json.parseToJsonElement(text) as JsonObject

    @Test fun activityDetailUsesIdAndParsesIsoAndFormGroup() = runBlocking {
        val calls = mutableListOf<Pair<String, JsonObject>>()
        val service = Cjh52InteractionService(Cjh52JsonCaller { path, body ->
            calls += path to body
            obj("""{"data":{"id":"abcdef0123456789abcdef01","name":"活动","startTime":"2026-12-20T18:00:00+08:00","endTime":"2026-12-20T20:00:00+08:00","registrationDeadline":"2026-12-19T23:59:59+08:00","formGroupId":"abcdef0123456789abcdef01","introduction":"<p>介绍</p>"}}""")
        })
        val detail = service.findActivityAbstract("abcdef0123456789abcdef01")!!
        assertEquals("abcdef0123456789abcdef01", calls.single().second["id"]?.toString()?.trim('"'))
        assertNull(calls.single().second["activityId"])
        assertEquals("2026-12-20T18:00:00+08:00", detail.startTimeIso)
        assertEquals("abcdef0123456789abcdef01", detail.formGroupId)
        assertEquals("介绍", detail.introduction)
    }

    @Test fun registrationMaps513AndRegisteredData() = runBlocking {
        var registeredResponse = false
        var request: JsonObject? = null
        val service = Cjh52InteractionService(Cjh52JsonCaller { _, body ->
            request = body
            if (registeredResponse) obj("""{"data":{"userId":123456,"name":"用户","time":"now","formId":"abcdef0123456789abcdef01","cancelled":false}}""")
            else throw HzcuException.Api(513, "not registered")
        })
        assertEquals(ActivityRegistrationState.NotRegistered, service.findRegistration("abcdef0123456789abcdef01").getOrThrow())
        assertEquals("abcdef0123456789abcdef01", request!!["activityId"]?.toString()?.trim('"'))
        registeredResponse = true
        val state = service.findRegistration("abcdef0123456789abcdef01").getOrThrow()
        assertTrue(state is ActivityRegistrationState.Registered)
        assertEquals(123456L, (state as ActivityRegistrationState.Registered).userId)
    }

    @Test fun activityWritesUseExactBodies() = runBlocking {
        val calls = mutableListOf<Pair<String, JsonObject>>()
        val service = Cjh52InteractionService(Cjh52JsonCaller { path, body -> calls += path to body; obj("""{"data":null}""") })
        service.registerActivityWithoutForm("abcdef0123456789abcdef01")
        service.cancelRegistration("abcdef0123456789abcdef01")
        assertEquals(Cjh52InteractionService.ACTIVITY_REGISTER_PATH, calls[0].first)
        assertEquals(JsonNull, calls[0].second["formId"])
        assertEquals("abcdef0123456789abcdef01", calls[0].second["activityId"]?.toString()?.trim('"'))
        assertEquals(Cjh52InteractionService.ACTIVITY_CANCEL_PATH, calls[1].first)
        assertEquals(setOf("activityId"), calls[1].second.keys)
    }

    @Test fun labourSelfRegistrationUsesNumericSid() = runBlocking {
        lateinit var body: JsonObject
        val service = Cjh52InteractionService(Cjh52JsonCaller { _, sent -> body = sent; obj("{}") })
        service.registerLabourSelf("abcdef0123456789abcdef01", 123456L)
        assertEquals("abcdef0123456789abcdef01", body["id"]?.toString()?.trim('"'))
        val sid = (body["fellows"] as kotlinx.serialization.json.JsonArray).single() as JsonPrimitive
        assertEquals("123456", sid.content)
        assertFalse(sid.isString)
    }

    @Test fun schemaUsesLowercaseGroupidAndEvaluationHasTwoOrderedSteps() = runBlocking {
        val calls = mutableListOf<Pair<String, JsonObject>>()
        val service = Cjh52InteractionService(Cjh52JsonCaller { path, body ->
            calls += path to body
            if (path == Cjh52InteractionService.SURVEY_SCHEMA_PATH) obj("""{"data":{"id":"abcdef0123456789abcdef01","bizType":"type","schema":{}}}""") else obj("{}")
        })
        assertEquals("type", service.queryGroupSchema("abcdef0123456789abcdef01")?.bizType)
        assertEquals(setOf("groupid"), calls[0].second.keys)
        calls.clear()
        val value = obj("""{"q":{"label":"yes","value":"yes"}}""")
        assertTrue(service.submitEvaluation("type", "abcdef0123456789abcdef01", "abcdef0123456789abcdef01", "123456", value).ok)
        assertEquals(listOf(Cjh52InteractionService.AUTOFORM_INSERT_DOC_PATH, Cjh52InteractionService.SURVEY_INSERT_EVAL_PATH), calls.map { it.first })
        assertEquals("abcdef0123456789abcdef01", calls[0].second["groupId"]?.toString()?.trim('"'))
        assertEquals("type", calls[0].second["bizType"]?.toString()?.trim('"'))
        assertFalse("formId" in calls[1].second)
        assertEquals("123456", calls[1].second["teacherId"]?.toString()?.trim('"'))
    }

    @Test fun documentInsertFailureAbortsEvaluationInsert() = runBlocking {
        var calls = 0
        val service = Cjh52InteractionService(Cjh52JsonCaller { _, _ ->
            calls++
            throw HzcuException.Api(513, "failed")
        })
        assertFalse(service.submitEvaluation("type", "abcdef0123456789abcdef01", "abcdef0123456789abcdef01", "123456", buildJsonObject {}).ok)
        assertEquals(1, calls)
    }

    @Test fun writtenDocumentIdAcceptsOnlyNonblankStrings() {
        assertEquals("abcdef0123456789abcdef01", Cjh52SurveyParser.parseWrittenDocId(obj("""{"data":" abcdef0123456789abcdef01 "}""")))
        assertNull(Cjh52SurveyParser.parseWrittenDocId(obj("""{"data":""}""")))
        assertNull(Cjh52SurveyParser.parseWrittenDocId(obj("""{"data":null}""")))
        assertNull(Cjh52SurveyParser.parseWrittenDocId(obj("""{"data":false}""")))
    }

    @Test fun signatureHeadersAreNonblankAndSha256Sha512Deterministic() {
        val path = "/dapi/v2/test"
        val body = "{}"
        val appCode = "6"
        val timestamp = 123456L
        val nonce = "ABCDEFGHIJKLMNOP"
        val headers = Cjh52Signature.sign(path, body, appCode, timestamp, nonce)
        assertNotNull(headers.xBd.takeIf { it.isNotBlank() })
        assertNotNull(headers.xXw.takeIf { it.isNotBlank() })
        assertNotNull(headers.xQw.takeIf { it.isNotBlank() })
        fun hex(alg: String, value: String) = MessageDigest.getInstance(alg).digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        val expected = hex("SHA-512", "\$4holys**t" + appCode + hex("SHA-256", body) + nonce.substring(3, 11) + timestamp + path)
        assertEquals(expected, headers.xQw)
    }
}
