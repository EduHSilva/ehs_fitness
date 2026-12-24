package com.ehs.fitness.domain.auth

object Cpf {
    const val INVALID_MESSAGE = "CPF inválido: informe 11 dígitos válidos"

    /** Apenas dígitos, limitados a 11. */
    fun digits(value: String): String = value.filter(Char::isDigit).take(11)

    /** Máscara progressiva 000.000.000-00. */
    fun format(value: String): String {
        val digits = digits(value)
        val builder = StringBuilder()
        digits.forEachIndexed { index, char ->
            if (index == 3 || index == 6) builder.append('.')
            if (index == 9) builder.append('-')
            builder.append(char)
        }
        return builder.toString()
    }

    /** Valida os dígitos verificadores; o backend continua sendo a fonte da verdade. */
    fun isValid(value: String): Boolean {
        val digits = digits(value)
        if (digits.length != 11 || digits.all { it == digits.first() }) return false
        for (size in listOf(9, 10)) {
            var sum = 0
            for (index in 0 until size) {
                sum += digits[index].digitToInt() * (size + 1 - index)
            }
            val check = ((sum * 10) % 11) % 10
            if (check != digits[size].digitToInt()) return false
        }
        return true
    }
}
