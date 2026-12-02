package com.ehs.fitness.domain.professionals

import com.ehs.fitness.data.model.Professional
import java.text.Normalizer
import java.util.Locale

/** Filtro da aba de profissionais: domínio (personal/nutri) e busca por nome. */
object ProfessionalDirectory {
    const val ALL = ""
    const val PERSONAL = "PERSONAL"
    const val NUTRITIONIST = "NUTRITIONIST"

    fun domainLabel(domain: String): String = when (domain.uppercase()) {
        PERSONAL -> "Personal trainer"
        NUTRITIONIST -> "Nutricionista"
        else -> "Profissional"
    }

    fun domainShortLabel(domain: String): String = when (domain.uppercase()) {
        PERSONAL -> "Treinos e agenda"
        NUTRITIONIST -> "Dieta"
        else -> "Plano"
    }

    /** "Personal trainer · Nutricionista" com o domínio principal primeiro. */
    fun labels(professional: Professional): String {
        val ordered = professional.domains.sortedBy { if (it == PERSONAL) 0 else 1 }
        if (ordered.isEmpty()) return "Profissional"
        return ordered.joinToString(" · ") { domainLabel(it) }
    }

    fun matchesDomain(professional: Professional, domain: String): Boolean =
        domain.isBlank() || professional.domains.any { it.equals(domain, ignoreCase = true) }

    fun filter(list: List<Professional>, query: String, domain: String): List<Professional> {
        val term = normalize(query)
        return list.filter { professional ->
            matchesDomain(professional, domain) &&
                (term.isEmpty() || normalize(professional.name).contains(term))
        }
    }

    private val PT_BR = Locale.forLanguageTag("pt-BR")

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(PT_BR)
            .trim()
}
