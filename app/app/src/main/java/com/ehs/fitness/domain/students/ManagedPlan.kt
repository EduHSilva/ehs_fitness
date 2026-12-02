package com.ehs.fitness.domain.students

import com.ehs.fitness.data.model.ManagedLink

/** Vínculos ativos do aluno; o nome do profissional substitui o "acesse a web". */
object ManagedPlan {
    const val PERSONAL = "PERSONAL"
    const val NUTRITIONIST = "NUTRITIONIST"

    const val ROLE_PERSONAL = "HEALTH_PERSONAL"
    const val ROLE_NUTRITIONIST = "HEALTH_NUTRITIONIST"

    fun manager(links: List<ManagedLink>, domain: String): String? =
        links.firstOrNull { it.domain.equals(domain, ignoreCase = true) }
            ?.professionalName
            ?.takeIf { it.isNotBlank() }

    /** O papel do próprio usuário no domínio (personal ou nutricionista). */
    fun isProfessional(roles: List<String>, domain: String): Boolean =
        roles.contains(
            if (domain.equals(NUTRITIONIST, ignoreCase = true)) ROLE_NUTRITIONIST else ROLE_PERSONAL,
        )

    /**
     * O usuário gerencia o próprio plano no app? Profissional do domínio sempre
     * pode; o aluno só quando os vínculos foram consultados e não há
     * profissional ativo. Sem a consulta, o aluno permanece somente leitura.
     */
    fun canManage(roles: List<String>, links: List<ManagedLink>?, domain: String): Boolean {
        if (links != null && manager(links, domain) != null) return false
        if (isProfessional(roles, domain)) return true
        return links != null
    }
}
