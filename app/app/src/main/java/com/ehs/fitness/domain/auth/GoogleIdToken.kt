package com.ehs.fitness.domain.auth

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Base64

/** Utilitários para o ID token do Google (leitura de exibição; validação é do backend). */
object GoogleIdToken {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    /** Lê o e-mail do payload apenas para mostrar qual conta será vinculada. */
    fun email(token: String): String = runCatching {
        val payload = token.split('.').getOrNull(1) ?: return ""
        val decoded = String(Base64.getUrlDecoder().decode(payload), Charsets.UTF_8)
        json.parseToJsonElement(decoded).jsonObject["email"]?.jsonPrimitive?.content.orEmpty()
    }.getOrDefault("")
}
