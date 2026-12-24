package com.muyao.wanzaihyperos.data.cjh52

import com.muyao.wanzaihyperos.net.Cjh52Client
import com.muyao.wanzaihyperos.net.HzcuException
import com.muyao.wanzaihyperos.net.asBoolOrNull
import com.muyao.wanzaihyperos.net.asIntOrNull
import com.muyao.wanzaihyperos.net.asStringOrNull
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal fun interface Cjh52JsonCaller {
    suspend fun post(path: String, body: JsonObject): JsonObject
}

class Cjh52InteractionService internal constructor(private val caller: Cjh52JsonCaller) {
    constructor(client: Cjh52Client) : this(Cjh52JsonCaller(client::post))

    suspend fun findActivityAbstract(id: String): ActivityDetail? = Cjh52ActivityParser.parseAbstract(
        caller.post(ACTIVITY_ABSTRACT_PATH, buildJsonObject { put("id", id) }),
    )

    suspend fun findRegistration(activityId: String): Result<ActivityRegistrationState> = try {
        Result.success(Cjh52ActivityParser.parseRegistration(
            caller.post(ACTIVITY_REGISTRATION_PATH, buildJsonObject { put("activityId", activityId) }),
        ))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: HzcuException.Api) {
        if (error.code == 513) Result.success(ActivityRegistrationState.NotRegistered) else Result.failure(error)
    } catch (error: HzcuException) {
        Result.failure(error)
    }

    suspend fun findRegistrationCount(activityId: String): Int? =
        caller.post(ACTIVITY_REGISTRATION_COUNT_PATH, buildJsonObject { put("activityId", activityId) })["data"]?.let {
            it.asIntOrNull()
        }

    suspend fun findIsMust(activityId: String): Boolean? =
        caller.post(ACTIVITY_IS_MUST_PATH, buildJsonObject { put("activityId", activityId) })["data"].asBoolOrNull()

    suspend fun findKind(activityId: String): String? =
        caller.post(ACTIVITY_KIND_PATH, buildJsonObject { put("activityId", activityId) })["data"].asStringOrNull()

    suspend fun registerActivityWithoutForm(activityId: String): Cjh52ActionResult = action("报名成功") {
        caller.post(ACTIVITY_REGISTER_PATH, buildJsonObject {
            put("activityId", activityId)
            put("formId", JsonNull)
        })
    }

    suspend fun cancelRegistration(activityId: String): Cjh52ActionResult = action("取消成功") {
        caller.post(ACTIVITY_CANCEL_PATH, buildJsonObject { put("activityId", activityId) })
    }

    suspend fun findLabour(id: String): LabourDetail? = Cjh52LabourParser.parseDetail(
        caller.post(LABOUR_DETAIL_PATH, buildJsonObject { put("id", id) }),
    )

    suspend fun isLabourRegistered(id: String): Boolean = Cjh52LabourParser.parseIsRegistered(
        caller.post(LABOUR_IS_REGISTERED_PATH, buildJsonObject { put("id", id) }),
    )

    suspend fun registerLabourSelf(id: String, userSid: Long): Cjh52ActionResult = action("报名成功") {
        caller.post(LABOUR_MULTI_REGISTER_PATH, buildJsonObject {
            put("id", id)
            put("fellows", JsonArray(listOf(JsonPrimitive(userSid))))
        })
    }

    suspend fun cancelLabourRegistration(id: String): Cjh52ActionResult = action("取消成功") {
        caller.post(LABOUR_CANCEL_PATH, buildJsonObject { put("id", id) })
    }

    suspend fun queryGroupSchema(formGroupId: String): SurveySchema? = Cjh52SurveyParser.parseSchema(
        caller.post(SURVEY_SCHEMA_PATH, buildJsonObject { put("groupid", formGroupId) }),
    )

    suspend fun findWrittenDocId(batchId: String, teacherId: String): String? = Cjh52SurveyParser.parseWrittenDocId(
        caller.post(SURVEY_IF_WRITTEN_PATH, buildJsonObject {
            put("counsellorSatisfactionBatchId", batchId)
            put("teacherId", teacherId)
        }),
    )

    suspend fun findSurveyDocument(docId: String): SurveyDocument? = Cjh52SurveyParser.parseDocument(
        caller.post(SURVEY_DOCUMENT_PATH, buildJsonObject { put("id", docId) }),
    )

    suspend fun submitEvaluation(
        bizType: String,
        formGroupId: String,
        batchId: String,
        teacherId: String,
        value: JsonObject,
    ): Cjh52ActionResult {
        val first = try {
            caller.post(AUTOFORM_INSERT_DOC_PATH, buildJsonObject {
                put("bizType", bizType)
                put("groupId", formGroupId)
                put("value", value)
            })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: HzcuException) {
            return Cjh52ActionResult(false, error.userText)
        }
        try {
            caller.post(SURVEY_INSERT_EVAL_PATH, buildJsonObject {
                put("counsellorSatisfactionBatchId", batchId)
                put("teacherId", teacherId)
                put("value", value)
            })
            return Cjh52ActionResult(true, "提交成功")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: HzcuException) {
            return Cjh52ActionResult(false, error.userText)
        }
    }

    private suspend fun action(successMessage: String, request: suspend () -> JsonObject): Cjh52ActionResult = try {
        request()
        Cjh52ActionResult(true, successMessage)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: HzcuException) {
        Cjh52ActionResult(false, error.userText)
    }

    companion object {
        const val ACTIVITY_ABSTRACT_PATH = "/dapi/v2/activity/activity_service/find_activity_abstract"
        const val ACTIVITY_REGISTRATION_PATH = "/dapi/v2/activity/activity_service/find_registration"
        const val ACTIVITY_REGISTRATION_COUNT_PATH = "/dapi/v2/activity/activity_service/find_registration_count"
        const val ACTIVITY_IS_MUST_PATH = "/dapi/v2/activity/activity_service/find_is_must"
        const val ACTIVITY_KIND_PATH = "/dapi/v2/activity/activity_service/find_kind"
        const val ACTIVITY_REGISTER_PATH = "/dapi/v2/activity/activity_service/register"
        const val ACTIVITY_CANCEL_PATH = "/dapi/v2/activity/activity_service/cancel_registration"
        const val LABOUR_DETAIL_PATH = "/dapi/v2/activity/labour_service/find_labour"
        const val LABOUR_IS_REGISTERED_PATH = "/dapi/v2/activity/labour_service/is_registered"
        const val LABOUR_MULTI_REGISTER_PATH = "/dapi/v2/activity/labour_service/multi_register"
        const val LABOUR_CANCEL_PATH = "/dapi/v2/activity/labour_service/cancel_register"
        const val SURVEY_SCHEMA_PATH = "/dapi/v2/autoform/autoform_service/query_group_schema"
        const val SURVEY_IF_WRITTEN_PATH = "/dapi/v2/school_manager/student_evaluate_service/find_student_if_write_by_batch_id_and_teacher_id"
        const val SURVEY_DOCUMENT_PATH = "/dapi/v2/autoform/document_service/find_document_by_id"
        const val AUTOFORM_INSERT_DOC_PATH = "/dapi/v2/autoform/document_service/insert_document"
        const val SURVEY_INSERT_EVAL_PATH = "/dapi/v2/school_manager/student_evaluate_service/insert_student_evaluate"
    }
}
