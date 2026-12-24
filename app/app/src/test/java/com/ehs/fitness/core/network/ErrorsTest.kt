package com.ehs.fitness.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ErrorsTest {
    @Test
    fun `extrai mensagem do envelope de erro`() {
        assertEquals(
            "CPF já cadastrado.",
            parseApiErrorMessage("{\"message\":\"CPF já cadastrado.\",\"data\":null}"),
        )
    }

    @Test
    fun `ignora corpo vazio ou sem mensagem util`() {
        assertNull(parseApiErrorMessage(null))
        assertNull(parseApiErrorMessage(""))
        assertNull(parseApiErrorMessage("{\"message\":\"ok\"}"))
        assertNull(parseApiErrorMessage("texto puro"))
    }
}
