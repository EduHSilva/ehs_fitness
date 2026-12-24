package com.ehs.fitness.feature.subscription

import com.ehs.fitness.core.network.PlanLimitExceededException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlanLimitPrompt(
    val feature: String?,
    val limit: Int?,
    val current: Int?,
    val message: String?,
)

/**
 * Estado global do diálogo de limite do plano gratuito. As ações bloqueadas com 402
 * (`PLAN_LIMIT_EXCEEDED`) chamam [handle] no catch específico e o shell exibe o
 * [PlanLimitDialog] com o atalho para o site, onde a assinatura é contratada.
 */
object PlanLimitCenter {
    private val _prompt = MutableStateFlow<PlanLimitPrompt?>(null)
    val prompt: StateFlow<PlanLimitPrompt?> = _prompt.asStateFlow()

    fun show(error: PlanLimitExceededException) {
        _prompt.value = PlanLimitPrompt(
            feature = error.feature,
            limit = error.limit,
            current = error.current,
            message = error.message,
        )
    }

    /** Retorna `true` quando a exceção era 402 de limite (já exibida); `false` para outros erros. */
    fun handle(error: Throwable): Boolean {
        val planLimit = error as? PlanLimitExceededException ?: return false
        show(planLimit)
        return true
    }

    fun dismiss() {
        _prompt.value = null
    }
}
