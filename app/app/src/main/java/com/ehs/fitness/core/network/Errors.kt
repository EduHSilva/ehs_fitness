package com.ehs.fitness.core.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.io.IOException

private val errorJson = Json { ignoreUnknownKeys = true; isLenient = true }

/** Extrai a mensagem de `DefaultResponse {message}` de um erro HTTP, quando houver. */
internal fun parseApiErrorMessage(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
        errorJson.parseToJsonElement(raw)
            .jsonObject["message"]
            ?.jsonPrimitive
            ?.contentOrNull
            ?.takeIf { it.isNotBlank() && it != "ok" }
    }.getOrNull()
}

const val PLAN_LIMIT_CODE = "PLAN_LIMIT_EXCEEDED"

/**
 * 402 de limite do plano gratuito. O corpo chega cru
 * (`{code, feature, limit, current, message}`), sem o envelope `DefaultResponse`.
 */
class PlanLimitExceededException(
    override val message: String,
    val feature: String? = null,
    val limit: Int? = null,
    val current: Int? = null,
) : Exception(message)

internal fun parsePlanLimit(raw: String?): PlanLimitExceededException? {
    if (raw.isNullOrBlank()) return null
    return runCatching {
        val body = errorJson.parseToJsonElement(raw).jsonObject
        if (body["code"]?.jsonPrimitive?.contentOrNull != PLAN_LIMIT_CODE) return@runCatching null
        val feature = body["feature"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        val message = body["message"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: "Você atingiu um limite do plano gratuito."
        PlanLimitExceededException(
            message = message,
            feature = feature,
            limit = body["limit"]?.jsonPrimitive?.intOrNull,
            current = body["current"]?.jsonPrimitive?.intOrNull,
        )
    }.getOrNull()
}

/** Mensagem amigável para falhas de rede/API exibida nas telas. */
fun Throwable.userMessage(fallback: String): String = when (this) {
    is ApiException -> message.takeIf { it.isNotBlank() && it != "ok" } ?: fallback
    is PlanLimitExceededException -> message.takeIf { it.isNotBlank() } ?: fallback
    is HttpException -> parseApiErrorMessage(
        runCatching { response()?.errorBody()?.string() }.getOrNull(),
    ) ?: fallback
    is IOException -> "Não foi possível conectar. Verifique sua internet e tente novamente."
    else -> fallback
}
