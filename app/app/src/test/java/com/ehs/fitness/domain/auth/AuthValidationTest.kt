package com.ehs.fitness.domain.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {
    private val validCpf = "529.982.247-25"

    @Test
    fun `login exige email e senha`() {
        assertNotNull(AuthValidation.loginError("", ""))
        assertNotNull(AuthValidation.loginError("aluno@ehs.com", ""))
    }

    @Test
    fun `login recusa email invalido`() {
        assertEquals(
            "Informe um e-mail válido.",
            AuthValidation.loginError("aluno@", "123456"),
        )
    }

    @Test
    fun `login aceita credenciais validas`() {
        assertNull(AuthValidation.loginError("aluno@ehs.com", "123456"))
    }

    @Test
    fun `cadastro exige nome email senha e cpf`() {
        assertNotNull(AuthValidation.registerError("", "aluno@ehs.com", "123456", validCpf))
        assertNotNull(AuthValidation.registerError("A", "aluno@ehs.com", "123456", validCpf))
        assertNotNull(AuthValidation.registerError("Ana", "ana@ehs.com", "123456", ""))
    }

    @Test
    fun `cadastro exige senha com seis caracteres`() {
        assertNotNull(AuthValidation.registerError("Ana", "ana@ehs.com", "12345", validCpf))
        assertNull(AuthValidation.registerError("Ana", "ana@ehs.com", "123456", validCpf))
    }

    @Test
    fun `cadastro recusa cpf invalido`() {
        assertEquals(
            Cpf.INVALID_MESSAGE,
            AuthValidation.registerError("Ana", "ana@ehs.com", "123456", "111.111.111-11"),
        )
        assertEquals(
            Cpf.INVALID_MESSAGE,
            AuthValidation.registerError("Ana", "ana@ehs.com", "123456", "123"),
        )
    }

    @Test
    fun `cpf aplica mascara progressiva e normaliza digitos`() {
        assertEquals("529", Cpf.format("529"))
        assertEquals("529.982", Cpf.format("529982"))
        assertEquals("529.982.247-25", Cpf.format("52998224725"))
        assertEquals("52998224725", Cpf.digits("529.982.247-25"))
        assertEquals("52998224725", Cpf.digits("529.982.247-25999"))
    }

    @Test
    fun `cpf valida digitos verificadores`() {
        assertEquals(true, Cpf.isValid("52998224725"))
        assertEquals(true, Cpf.isValid("529.982.247-25"))
        assertEquals(false, Cpf.isValid("52998224724"))
        assertEquals(false, Cpf.isValid("00000000000"))
        assertEquals(false, Cpf.isValid("5299822472"))
    }
}
