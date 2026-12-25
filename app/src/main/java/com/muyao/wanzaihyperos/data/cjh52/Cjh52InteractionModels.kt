package com.muyao.wanzaihyperos.data.cjh52

import com.muyao.wanzaihyperos.net.asBoolOrNull
import com.muyao.wanzaihyperos.net.asIntOrNull
import com.muyao.wanzaihyperos.net.asLongOrNull
import com.muyao.wanzaihyperos.net.asObjectOrNull
import com.muyao.wanzaihyperos.net.asStringOrNull
import kotlinx.serialization.json.JsonObject

/** Result of a user-triggered CJH52 action. */
data class Cjh52ActionResult(val ok: Boolean, val message: String)

data class ActivityDetail(
    val id: String,
    val name: String,
    val state: String,
    val type: String,
    val address: String,
    val startTimeIso: String,
    val endTimeIso: String,
    val registrationDeadlineIso: String,
    val introduction: String,
    val unlimitedRegistration: Boolean,
    val registrationNumber: Int?,
    val registeredCount: Int?,
    val formGroupId: String?,
    val toScore: Boolean,
    val participation: String,
    val level: String,
    val approveStateName: String,
)

sealed interface ActivityRegistrationState {
    data object NotRegistered : ActivityRegistrationState
    data class Registered(
        val userId: Long?,
        val name: String,
        val time: String,
        val formId: String?,
        val cancelled: Boolean,
    ) : ActivityRegistrationState
}

object Cjh52ActivityParser {
    fun parseAbstract(root: JsonObject?): ActivityDetail? {
        val data = root?.get("data").asObjectOrNull() ?: return null
        val id = (data["id"].asStringOrNull() ?: data["key"].asStringOrNull())?.takeIf { it.isNotBlank() } ?: return null
        return ActivityDetail(
            id = id,
            name = data["name"].asStringOrNull().orEmpty(),
            state = data["state"].asStringOrNull().orEmpty(),
            type = data["type"].asStringOrNull() ?: data["kind"].asStringOrNull().orEmpty(),
            address = data["address"].asStringOrNull().orEmpty(),
            startTimeIso = data["startTime"].asStringOrNull().orEmpty(),
            endTimeIso = data["endTime"].asStringOrNull().orEmpty(),
            registrationDeadlineIso = data["registrationDeadline"].asStringOrNull().orEmpty(),
            introduction = htmlToPlainText(data["introduction"].asStringOrNull().orEmpty()),
            unlimitedRegistration = data["unlimitedRegistration"].asBoolOrNull() ?: false,
            registrationNumber = data["registrationNumber"].asIntOrNull(),
            registeredCount = data["registeredCount"].asIntOrNull(),
            formGroupId = data["formGroupId"].asStringOrNull()?.takeIf { it.isNotBlank() },
            toScore = data["toScore"].asBoolOrNull() ?: false,
            participation = data["participation"].asStringOrNull().orEmpty(),
            level = data["level"].asStringOrNull().orEmpty(),
            approveStateName = data["approveStateName"].asStringOrNull().orEmpty(),
        )
    }

    fun parseRegistration(root: JsonObject?): ActivityRegistrationState {
        val data = root?.get("data").asObjectOrNull() ?: return ActivityRegistrationState.NotRegistered
        return ActivityRegistrationState.Registered(
            userId = data["userId"].asLongOrNull(),
            name = data["name"].asStringOrNull().orEmpty(),
            time = data["time"].asStringOrNull().orEmpty(),
            formId = data["formId"].asStringOrNull()?.takeIf { it.isNotBlank() },
            cancelled = data["cancelled"].asBoolOrNull() ?: false,
        )
    }
}

data class LabourDetail(
    val id: String,
    val name: String,
    val state: String,
    val address: String,
    val startMillis: Long?,
    val endMillis: Long?,
    val deadlineMillis: Long?,
    val capacity: Int?,
    val registeredCount: Int?,
    val content: String,
)

object Cjh52LabourParser {
    fun parseDetail(root: JsonObject?): LabourDetail? {
        val data = root?.get("data").asObjectOrNull() ?: return null
        val id = data["id"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: return null
        return LabourDetail(
            id = id,
            name = data["name"].asStringOrNull().orEmpty(),
            state = data["state"].asStringOrNull().orEmpty(),
            address = data["address"].asStringOrNull().orEmpty(),
            startMillis = (data["startTime"] ?: data["startMillis"]).asLongOrNull(),
            endMillis = (data["endTime"] ?: data["endMillis"]).asLongOrNull(),
            deadlineMillis = (data["registrationDeadline"] ?: data["deadline"]).asLongOrNull(),
            capacity = data["registrationNumber"].asIntOrNull(),
            registeredCount = data["registeredCount"].asIntOrNull(),
            content = htmlToPlainText(data["content"].asStringOrNull().orEmpty()),
        )
    }

    fun parseIsRegistered(root: JsonObject?): Boolean {
        val data = root?.get("data") ?: return false
        return data.asBoolOrNull() ?: data.asObjectOrNull()?.get("registered").asBoolOrNull() ?: false
    }
}

data class SurveySchema(val id: String, val bizType: String, val schema: JsonObject)
data class SurveyDocument(
    val id: String,
    val groupId: String,
    val groupTitle: String,
    val value: JsonObject,
    val evaluationScore: Int?,
)

object Cjh52SurveyParser {
    fun parseSchema(root: JsonObject?): SurveySchema? {
        val data = root?.get("data").asObjectOrNull() ?: return null
        val bizType = data["bizType"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: return null
        val schema = data["schema"].asObjectOrNull() ?: return null
        return SurveySchema(data["id"].asStringOrNull().orEmpty(), bizType, schema)
    }

    fun parseWrittenDocId(root: JsonObject?): String? =
        (root?.get("data") as? kotlinx.serialization.json.JsonPrimitive)
            ?.takeIf { it.isString }
            ?.content
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    fun parseDocument(root: JsonObject?): SurveyDocument? {
        val data = root?.get("data").asObjectOrNull() ?: return null
        val id = data["id"].asStringOrNull()?.takeIf { it.isNotBlank() } ?: return null
        return SurveyDocument(
            id = id,
            groupId = (data["groupid"].asStringOrNull() ?: data["groupId"].asStringOrNull()).orEmpty(),
            groupTitle = data["groupTitle"].asStringOrNull().orEmpty(),
            value = data["value"].asObjectOrNull() ?: JsonObject(emptyMap()),
            evaluationScore = data["evaluationScore"].asIntOrNull(),
        )
    }
}
