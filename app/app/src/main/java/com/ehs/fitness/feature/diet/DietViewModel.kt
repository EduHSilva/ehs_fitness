package com.ehs.fitness.feature.diet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.fitness.core.network.userMessage
import com.ehs.fitness.data.model.ManagedLink
import com.ehs.fitness.data.model.Meal
import com.ehs.fitness.data.repository.DietRepository
import com.ehs.fitness.data.repository.StudentRepository
import com.ehs.fitness.domain.students.ManagedPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DietUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val actionError: String? = null,
    val meals: List<Meal> = emptyList(),
    val managedBy: String? = null,
    val canManage: Boolean = false,
    val deletingId: Int? = null,
)

class DietViewModel(
    private val repository: DietRepository,
    private val students: StudentRepository,
    private val roles: List<String> = emptyList(),
) : ViewModel() {
    private val _state = MutableStateFlow(DietUiState())
    val state: StateFlow<DietUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(loading = true, error = null) }
            else _state.update { it.copy(refreshing = true) }
            val links = linksOrNull()
            val managedBy = links?.let { ManagedPlan.manager(it, ManagedPlan.NUTRITIONIST) }
                ?: _state.value.managedBy
            val canManage = ManagedPlan.canManage(roles, links, ManagedPlan.NUTRITIONIST)
            try {
                val meals = repository.meals()
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = null,
                        actionError = null,
                        meals = meals,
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
                        error = e.userMessage("Não foi possível carregar suas refeições."),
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

    /** Falha (inclusive 403 de conta profissional) deixa a decisão para [ManagedPlan.canManage]. */
    private suspend fun linksOrNull(): List<ManagedLink>? = try {
        students.links()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    fun delete(mealId: Int) {
        if (!_state.value.canManage || _state.value.deletingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(deletingId = mealId, actionError = null) }
            try {
                repository.deleteMeal(mealId)
                _state.update { it.copy(deletingId = null) }
                load(silent = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        deletingId = null,
                        actionError = e.userMessage("Não foi possível excluir a refeição."),
                    )
                }
            }
        }
    }
}
