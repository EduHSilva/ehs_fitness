package com.ehs.fitness.core.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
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

/** Mensagem amigável para falhas de rede/API exibida nas telas. */
fun Throwable.userMessage(fallback: String): String = when (this) {
    is ApiException -> message.takeIf { it.isNotBlank() && it != "ok" } ?: fallback
    is HttpException -> parseApiErrorMessage(
        runCatching { response()?.errorBody()?.string() }.getOrNull(),
    ) ?: fallback
    is IOException -> "Não foi possível conectar. Verifique sua internet e tente novamente."
    else -> fallback
}
