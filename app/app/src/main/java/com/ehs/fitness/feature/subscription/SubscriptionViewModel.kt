package com.ehs.fitness.feature.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.fitness.core.network.userMessage
import com.ehs.fitness.data.model.SubscriptionOverview
import com.ehs.fitness.data.repository.SubscriptionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubscriptionUiState(
    val loading: Boolean = true,
    val overview: SubscriptionOverview? = null,
    val error: String? = null,
)

class SubscriptionViewModel(
    private val repository: SubscriptionRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SubscriptionUiState())
    val state: StateFlow<SubscriptionUiState> = _state.asStateFlow()

    private var job: Job? = null

    /** Recarrega o status da assinatura; chamado ao entrar e ao voltar do site. */
    fun refresh() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            if (_state.value.overview == null) _state.update { it.copy(loading = true) }
            try {
                val overview = repository.me()
                _state.value = SubscriptionUiState(loading = false, overview = overview, error = null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.userMessage("Não foi possível carregar o plano e a assinatura."),
                    )
                }
            }
        }
    }
}
