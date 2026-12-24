package com.ehs.fitness.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Base64

class GoogleIdTokenTest {
    @Test
    fun `le email do payload do id token`() {
        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"email\":\"ana@gmail.com\",\"sub\":\"123\"}".toByteArray())
        val token = "header.$payload.signature"
        assertEquals("ana@gmail.com", GoogleIdToken.email(token))
    }

    @Test
    fun `retorna vazio quando token e invalido`() {
        assertEquals("", GoogleIdToken.email("token-invalido"))
        assertEquals("", GoogleIdToken.email("a.!!!.c"))
    }
}
