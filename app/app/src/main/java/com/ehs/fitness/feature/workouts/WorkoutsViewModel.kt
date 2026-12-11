package com.ehs.fitness.feature.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.fitness.core.network.userMessage
import com.ehs.fitness.data.model.ManagedLink
import com.ehs.fitness.data.model.TrainingPlan
import com.ehs.fitness.data.model.Workout
import com.ehs.fitness.data.repository.LoadOverrideRepository
import com.ehs.fitness.data.repository.PlanRepository
import com.ehs.fitness.data.repository.StudentRepository
import com.ehs.fitness.data.repository.TrainingSessionRepository
import com.ehs.fitness.data.repository.WorkoutRepository
import com.ehs.fitness.domain.students.ManagedPlan
import com.ehs.fitness.domain.workouts.TrainingLoads
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WorkoutsUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val actionError: String? = null,
    val workouts: List<Workout> = emptyList(),
    val expandedId: Int? = null,
    val activeWorkoutId: Int? = null,
    val activePlan: TrainingPlan? = null,
    val managedBy: String? = null,
    val canManage: Boolean = false,
    val deletingId: Int? = null,
)

class WorkoutsViewModel(
    private val repository: WorkoutRepository,
    private val training: TrainingSessionRepository,
    private val students: StudentRepository,
    private val loadOverrides: LoadOverrideRepository,
    private val plans: PlanRepository,
    private val roles: List<String> = emptyList(),
) : ViewModel() {
    private val _state = MutableStateFlow(WorkoutsUiState())
    val state: StateFlow<WorkoutsUiState> = _state.asStateFlow()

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
                val workouts = TrainingLoads.apply(repository.workouts(), loadOverrides.overrides())
                val activeWorkoutId = training.load()?.takeIf { !it.isFinished }?.workoutId
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = null,
                        actionError = null,
                        workouts = workouts,
                        expandedId = it.expandedId?.takeIf { id -> workouts.any { workout -> workout.id == id } },
                        activeWorkoutId = activeWorkoutId,
                        activePlan = activePlanOrNull(),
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
                        error = e.userMessage("Não foi possível carregar seus treinos."),
                        activePlan = activePlanOrNull(),
                        managedBy = managedBy,
                        canManage = canManage,
                    )
                }
            }
        }
    }

    /** Plano ativo é apenas um indicativo na lista; falha não impede os treinos. */
    private suspend fun activePlanOrNull(): TrainingPlan? = try {
        plans.activePlan()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /** Volta do formulário/execução: recarrega sem piscar a lista. */
    fun refreshOnResume() {
        if (!_state.value.loading) load(silent = true)
    }

    /**
     * Vínculos são a única fonte do modo somente leitura; falha (inclusive 403 de
     * conta profissional) devolve `null` e a decisão fica com [ManagedPlan.canManage].
     */
    private suspend fun linksOrNull(): List<ManagedLink>? = try {
        students.links()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    fun toggleExpanded(id: Int) {
        _state.update { it.copy(expandedId = if (it.expandedId == id) null else id) }
    }

    fun delete(workoutId: Int) {
        if (!_state.value.canManage || _state.value.deletingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(deletingId = workoutId, actionError = null) }
            try {
                repository.deleteWorkout(workoutId)
                _state.update { it.copy(deletingId = null) }
                load(silent = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        deletingId = null,
                        actionError = e.userMessage("Não foi possível excluir o treino."),
                    )
                }
            }
        }
    }

    fun refreshTrainingState() {
        val activeWorkoutId = training.load()?.takeIf { !it.isFinished }?.workoutId
        _state.update {
            it.copy(
                activeWorkoutId = activeWorkoutId,
                workouts = TrainingLoads.apply(it.workouts, loadOverrides.overrides()),
            )
        }
    }
}
