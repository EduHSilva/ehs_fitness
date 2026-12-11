package com.ehs.fitness.feature.plans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.fitness.core.network.userMessage
import com.ehs.fitness.data.model.ManagedLink
import com.ehs.fitness.data.model.TrainingPlan
import com.ehs.fitness.data.repository.PlanRepository
import com.ehs.fitness.data.repository.StudentRepository
import com.ehs.fitness.domain.students.ManagedPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlansUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val actionError: String? = null,
    val plans: List<TrainingPlan> = emptyList(),
    val managedBy: String? = null,
    val canManage: Boolean = false,
    val activatingId: Int? = null,
    val deletingId: Int? = null,
)

/**
 * Lista de planos de periodização do próprio aluno. Com personal ativo no
 * domínio a tela fica somente leitura ("Gerenciado por <nome>"), como treinos
 * e dieta.
 */
class PlansViewModel(
    private val repository: PlanRepository,
    private val students: StudentRepository,
    private val roles: List<String> = emptyList(),
) : ViewModel() {
    private val _state = MutableStateFlow(PlansUiState())
    val state: StateFlow<PlansUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(loading = true, error = null) }
            else _state.update { it.copy(refreshing = true) }
            val links = linksOrNull()
            val managedBy = links?.let { ManagedPlan.manager(it, ManagedPlan.PERSONAL) }
                ?: _state.value.managedBy
            val canManage = ManagedPlan.canManage(roles, links, ManagedPlan.PERSONAL)
            try {
                val plans = repository.plans()
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = null,
                        actionError = null,
                        plans = plans,
                        managedBy = managedBy,
                        canManage = canManage,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = e.userMessage("Não foi possível carregar os planos de treino."),
                        managedBy = managedBy,
                        canManage = canManage,
                    )
                }
            }
        }
    }

    /** Volta do formulário: recarrega sem piscar a lista. */
    fun refreshOnResume() {
        if (!_state.value.loading) load(silent = true)
    }

    private suspend fun linksOrNull(): List<ManagedLink>? = try {
        students.links()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    fun activate(planId: Int) {
        if (!_state.value.canManage || _state.value.activatingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(activatingId = planId, actionError = null) }
            try {
                repository.activate(planId)
                _state.update { it.copy(activatingId = null) }
                load(silent = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        activatingId = null,
                        actionError = e.userMessage("Não foi possível ativar o plano."),
                    )
                }
            }
        }
    }

    fun delete(planId: Int) {
        if (!_state.value.canManage || _state.value.deletingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(deletingId = planId, actionError = null) }
            try {
                repository.delete(planId)
                _state.update { it.copy(deletingId = null) }
                load(silent = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        deletingId = null,
                        actionError = e.userMessage("Não foi possível excluir o plano."),
                    )
                }
            }
        }
    }
}
