package com.ehs.fitness.feature.professionals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.fitness.core.network.userMessage
import com.ehs.fitness.data.model.Professional
import com.ehs.fitness.data.repository.ProfessionalRepository
import com.ehs.fitness.domain.professionals.ProfessionalDirectory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfessionalsUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val professionals: List<Professional> = emptyList(),
    val query: String = "",
    val domain: String = ProfessionalDirectory.ALL,
) {
    val filtered: List<Professional>
        get() = ProfessionalDirectory.filter(professionals, query, domain)
}

/** Diretório de personal trainers e nutricionistas (somente listagem). */
class ProfessionalsViewModel(
    private val repository: ProfessionalRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfessionalsUiState())
    val state: StateFlow<ProfessionalsUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(loading = true, error = null) }
            else _state.update { it.copy(refreshing = true) }
            try {
                val professionals = repository.professionals()
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = null,
                        professionals = professionals,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = e.userMessage("Não foi possível carregar os profissionais."),
                    )
                }
            }
        }
    }

    fun refreshOnResume() {
        if (!_state.value.loading) load(silent = true)
    }

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value) }
    }

    fun onDomainChange(domain: String) {
        _state.update { it.copy(domain = domain) }
    }
}
