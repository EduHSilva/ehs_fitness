package com.ehs.fitness.feature.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.fitness.core.network.userMessage
import com.ehs.fitness.data.model.ExerciseCatalogItem
import com.ehs.fitness.data.model.ManagedLink
import com.ehs.fitness.data.repository.StudentRepository
import com.ehs.fitness.data.repository.WorkoutRepository
import com.ehs.fitness.domain.students.ManagedPlan
import com.ehs.fitness.domain.workouts.ExerciseDraft
import com.ehs.fitness.domain.workouts.WorkoutDraft
import com.ehs.fitness.domain.workouts.WorkoutFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WorkoutFormUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val formError: String? = null,
    val readOnly: Boolean = false,
    val name: String = "",
    val exercises: List<ExerciseDraft> = emptyList(),
    val catalog: List<ExerciseCatalogItem> = emptyList(),
    val catalogQuery: String = "",
    val catalogBodyPart: String = "",
    val saved: Boolean = false,
    val exerciseFormOpen: Boolean = false,
    val exerciseName: String = "",
    val exerciseBodyPart: String = "chest",
    val exerciseFormError: String? = null,
    val savingExercise: Boolean = false,
) {
    val filteredCatalog: List<ExerciseCatalogItem>
        get() = WorkoutDraft.filterCatalog(catalog, catalogQuery, catalogBodyPart)

    val bodyPartOptions: List<Pair<String, String>>
        get() = WorkoutFormat.bodyPartOptions()
}

/**
 * Formulário de treino (criar/editar o plano do próprio usuário). Aluno com
 * personal ativo entra em modo somente leitura, como na listagem.
 */
class WorkoutFormViewModel(
    private val repository: WorkoutRepository,
    private val students: StudentRepository,
    private val roles: List<String>,
    private val workoutId: Int?,
) : ViewModel() {
    private val _state = MutableStateFlow(WorkoutFormUiState())
    val state: StateFlow<WorkoutFormUiState> = _state.asStateFlow()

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
                        } ?: "A edição de treinos acontece na versão web do EHS Fitness.",
                    )
                }
                return@launch
            }

            try {
                val catalog = repository.catalog()
                val workout = workoutId?.let { id -> repository.workouts().firstOrNull { it.id == id } }
                if (workoutId != null && workout == null) {
                    _state.update {
                        it.copy(loading = false, error = "Treino não encontrado. Volte e tente novamente.")
                    }
                    return@launch
                }
                _state.update {
                    it.copy(
                        loading = false,
                        error = null,
                        name = workout?.name.orEmpty(),
                        exercises = workout?.exercises?.map(WorkoutDraft::fromExercise).orEmpty(),
                        catalog = catalog,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.userMessage("Não foi possível abrir o formulário."),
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
        _state.update { it.copy(name = value, formError = null) }
    }

    fun onCatalogQueryChange(value: String) {
        _state.update { it.copy(catalogQuery = value) }
    }

    fun onCatalogBodyPartChange(value: String) {
        _state.update { it.copy(catalogBodyPart = value) }
    }

    fun addExercise(item: ExerciseCatalogItem) {
        _state.update { it.copy(exercises = WorkoutDraft.add(it.exercises, item), formError = null) }
    }

    fun removeExercise(exerciseId: Int) {
        updateDrafts { drafts -> WorkoutDraft.remove(drafts, exerciseId) }
    }

    fun moveExercise(exerciseId: Int, offset: Int) {
        _state.update {
            val index = it.exercises.indexOfFirst { draft -> draft.exerciseId == exerciseId }
            if (index < 0) it else it.copy(exercises = WorkoutDraft.move(it.exercises, index, offset))
        }
    }

    /** Troca a técnica avançada do exercício (cardio permanece sem técnica). */
    fun setTechnique(exerciseId: Int, technique: String) {
        updateDrafts { drafts -> WorkoutDraft.applyTechnique(drafts, exerciseId, technique) }
    }

    fun pairBiSet(exerciseId: Int, partnerId: Int) {
        updateDrafts { drafts -> WorkoutDraft.pairBiSet(drafts, exerciseId, partnerId) }
    }

    fun setTechniqueSets(exerciseId: Int, value: String) =
        updateDraft(exerciseId) { it.copy(techniqueSets = digits(value)) }

    fun setDropPercent(exerciseId: Int, value: String) =
        updateDraft(exerciseId) { it.copy(dropPercent = digits(value)) }

    fun setRestPauseSeconds(exerciseId: Int, value: String) =
        updateDraft(exerciseId) { it.copy(restPauseSeconds = digits(value)) }

    fun setRestPauseReps(exerciseId: Int, value: String) =
        updateDraft(exerciseId) { it.copy(restPauseReps = digits(value)) }

    fun setSeries(exerciseId: Int, value: String) = updateDraft(exerciseId) { it.copy(series = digits(value)) }

    fun setRepetitions(exerciseId: Int, value: String) =
        updateDraft(exerciseId) { it.copy(repetitions = digits(value)) }

    fun setLoad(exerciseId: Int, value: String) = updateDraft(exerciseId) { it.copy(load = decimalInput(value)) }

    fun setRest(exerciseId: Int, value: String) = updateDraft(exerciseId) { it.copy(rest = digits(value)) }

    fun setMinutes(exerciseId: Int, value: String) = updateDraft(exerciseId) { it.copy(minutes = digits(value)) }

    fun setNotes(exerciseId: Int, value: String) = updateDraft(exerciseId) { it.copy(notes = value) }

    private fun updateDraft(exerciseId: Int, transform: (ExerciseDraft) -> ExerciseDraft) {
        updateDrafts { drafts ->
            drafts.map { draft -> if (draft.exerciseId == exerciseId) transform(draft) else draft }
        }
    }

    private fun updateDrafts(transform: (List<ExerciseDraft>) -> List<ExerciseDraft>) {
        _state.update { state ->
            state.copy(exercises = transform(state.exercises), formError = null)
        }
    }

    fun save() {
        val state = _state.value
        if (state.saving || state.readOnly) return
        val error = WorkoutDraft.validate(state.name, state.exercises)
        if (error != null) {
            _state.update { it.copy(formError = error) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(saving = true, formError = null) }
            try {
                val exercises = WorkoutDraft.normalizeGroups(state.exercises).map(WorkoutDraft::toExercise)
                if (workoutId != null) {
                    repository.updateWorkout(workoutId, state.name, exercises)
                } else {
                    repository.createWorkout(state.name, exercises)
                }
                _state.update { it.copy(saving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(saving = false, formError = e.userMessage("Não foi possível salvar o treino."))
                }
            }
        }
    }

    fun openExerciseForm() {
        _state.update {
            it.copy(exerciseFormOpen = true, exerciseName = "", exerciseFormError = null)
        }
    }

    fun closeExerciseForm() {
        if (_state.value.savingExercise) return
        _state.update { it.copy(exerciseFormOpen = false, exerciseFormError = null) }
    }

    fun onExerciseNameChange(value: String) {
        _state.update { it.copy(exerciseName = value, exerciseFormError = null) }
    }

    fun onExerciseBodyPartChange(value: String) {
        _state.update { it.copy(exerciseBodyPart = value) }
    }

    fun saveExercise() {
        val state = _state.value
        if (state.savingExercise) return
        val name = state.exerciseName.trim()
        if (name.isBlank()) {
            _state.update { it.copy(exerciseFormError = "Informe o nome do exercício.") }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(savingExercise = true, exerciseFormError = null) }
            try {
                val item = repository.createExercise(name, state.exerciseBodyPart)
                _state.update {
                    it.copy(
                        savingExercise = false,
                        exerciseFormOpen = false,
                        exerciseName = "",
                        catalog = it.catalog.filterNot { exercise -> exercise.id == item.id } + item,
                        exercises = WorkoutDraft.add(it.exercises, item),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        savingExercise = false,
                        exerciseFormError = e.userMessage("Não foi possível criar o exercício."),
                    )
                }
            }
        }
    }

    private fun digits(value: String): String = value.filter(Char::isDigit).take(4)

    private fun decimalInput(value: String): String {
        val filtered = value.filter { it.isDigit() || it == ',' || it == '.' }.take(7)
        val normalized = filtered.replace(',', '.')
        return if (normalized.count { it == '.' } > 1) {
            normalized.dropLast(1)
        } else {
            filtered
        }
    }
}
