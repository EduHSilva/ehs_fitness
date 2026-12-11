package com.ehs.fitness.feature.plans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.fitness.core.network.userMessage
import com.ehs.fitness.data.model.ManagedLink
import com.ehs.fitness.data.model.PlanPhaseType
import com.ehs.fitness.data.model.PlanWorkout
import com.ehs.fitness.data.model.Workout
import com.ehs.fitness.data.repository.PlanRepository
import com.ehs.fitness.data.repository.StudentRepository
import com.ehs.fitness.data.repository.WorkoutRepository
import com.ehs.fitness.domain.plans.Periodization
import com.ehs.fitness.domain.plans.PhaseTimelineItem
import com.ehs.fitness.domain.plans.PlanDraft
import com.ehs.fitness.domain.plans.PlanPhaseDraft
import com.ehs.fitness.domain.students.ManagedPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlanFormUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
    val formError: String? = null,
    val readOnly: Boolean = false,
    val name: String = "",
    /** Data de início no formato da API (`YYYY-MM-DD`). */
    val startDate: String = "",
    val durationWeeks: String = "",
    val phases: List<PlanPhaseDraft> = emptyList(),
    val workouts: List<Workout> = emptyList(),
    val workoutsError: String? = null,
) {
    val phaseWeeks: Int
        get() = Periodization.sumPhaseWeeks(phases)

    val durationDays: Int
        get() = Periodization.planDays(durationWeeks.toIntOrNull() ?: 0)

    val durationMismatch: Boolean
        get() = phaseWeeks != (durationWeeks.toIntOrNull() ?: 0)

    val timeline: List<PhaseTimelineItem>
        get() = Periodization.phaseTimeline(startDate, phases)

    val draft: PlanDraft
        get() = PlanDraft(
            name = name,
            startDate = startDate,
            durationWeeks = durationWeeks.toIntOrNull() ?: 0,
            phases = phases,
        )
}

/**
 * Formulário de plano (criar/editar o plano do próprio usuário). O aluno com
 * personal ativo entra somente leitura, como no formulário de treino.
 */
class PlanFormViewModel(
    private val repository: PlanRepository,
    private val workouts: WorkoutRepository,
    private val students: StudentRepository,
    private val roles: List<String>,
    private val planId: Int?,
) : ViewModel() {
    private val _state = MutableStateFlow(PlanFormUiState())
    val state: StateFlow<PlanFormUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val links = linksOrNull()
            val manager = links?.let { ManagedPlan.manager(it, ManagedPlan.PERSONAL) }
            if (!ManagedPlan.canManage(roles, links, ManagedPlan.PERSONAL)) {
                _state.update {
                    it.copy(
                        loading = false,
                        readOnly = true,
                        error = manager?.let { name ->
                            "Gerenciado por $name. A edição acontece na versão web."
                        } ?: "A edição de planos acontece na versão web do EHS Fitness.",
                    )
                }
                return@launch
            }

            val availableWorkouts = try {
                workouts.workouts()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update {
                    it.copy(workoutsError = "Não foi possível carregar os treinos para vincular às fases.")
                }
                emptyList()
            }

            try {
                if (planId == null) {
                    val phases = Periodization.initialPhases()
                    _state.update {
                        it.copy(
                            loading = false,
                            error = null,
                            name = "",
                            startDate = Periodization.todayIso(),
                            durationWeeks = Periodization.sumPhaseWeeks(phases).toString(),
                            phases = phases,
                            workouts = availableWorkouts,
                        )
                    }
                } else {
                    val plan = repository.plan(planId)
                    _state.update {
                        it.copy(
                            loading = false,
                            error = null,
                            name = plan.name,
                            startDate = plan.startDate.ifBlank { Periodization.todayIso() },
                            durationWeeks = plan.durationWeeks.toString(),
                            phases = plan.phases.map(Periodization::toDraft),
                            workouts = availableWorkouts,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.userMessage("Não foi possível abrir o formulário do plano."),
                    )
                }
            }
        }
    }

    private suspend fun linksOrNull(): List<ManagedLink>? = try {
        students.links()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    fun onNameChange(value: String) {
        _state.update { it.copy(name = value.take(120), formError = null) }
    }

    /** Data escolhida no seletor (`YYYY-MM-DD`). */
    fun onStartDateChange(value: String) {
        _state.update { it.copy(startDate = value, formError = null) }
    }

    fun onDurationWeeksChange(value: String) {
        _state.update { it.copy(durationWeeks = digits(value, 3), formError = null) }
    }

    fun syncDuration() {
        _state.update { it.copy(durationWeeks = it.phaseWeeks.toString(), formError = null) }
    }

    fun addPhase(type: PlanPhaseType) {
        _state.update {
            it.copy(phases = Periodization.addPhase(it.phases, type), formError = null)
        }
    }

    fun removePhase(index: Int) {
        _state.update { it.copy(phases = Periodization.removePhase(it.phases, index), formError = null) }
    }

    fun movePhase(index: Int, offset: Int) {
        _state.update { it.copy(phases = Periodization.movePhase(it.phases, index, offset), formError = null) }
    }

    fun changePhaseType(index: Int, type: PlanPhaseType) {
        _state.update {
            it.copy(phases = Periodization.changePhaseType(it.phases, index, type), formError = null)
        }
    }

    fun setPhaseWeeks(index: Int, value: String) {
        updatePhase(index) { it.copy(durationWeeks = digits(value, 2).toIntOrNull() ?: 0) }
    }

    /** Ajuste escolhido na lista de opções (o sinal já vem no valor). */
    fun setPhaseLoad(index: Int, percent: Int) {
        updatePhase(index) { it.copy(loadAdjustmentPercent = percent) }
    }

    fun setPhaseNotes(index: Int, value: String) {
        updatePhase(index) { it.copy(notes = value.take(255)) }
    }

    fun toggleWorkout(index: Int, workout: Workout) {
        _state.update {
            it.copy(
                phases = Periodization.toggleWorkout(
                    it.phases,
                    index,
                    PlanWorkout(id = workout.id, name = workout.name, dayOfWeek = workout.dayOfWeek),
                ),
                formError = null,
            )
        }
    }

    private fun updatePhase(index: Int, transform: (PlanPhaseDraft) -> PlanPhaseDraft) {
        _state.update {
            it.copy(phases = Periodization.updatePhase(it.phases, index, transform), formError = null)
        }
    }

    fun save() {
        val state = _state.value
        if (state.saving || state.readOnly) return
        val error = Periodization.validate(state.draft)
        if (error != null) {
            _state.update { it.copy(formError = error) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(saving = true, formError = null) }
            try {
                if (planId != null) {
                    repository.update(planId, state.draft)
                } else {
                    repository.create(state.draft)
                }
                _state.update { it.copy(saving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(saving = false, formError = e.userMessage("Não foi possível salvar o plano."))
                }
            }
        }
    }

    private fun digits(value: String, max: Int): String = value.filter(Char::isDigit).take(max)
}
