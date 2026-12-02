package com.ehs.fitness.feature.diet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.fitness.core.network.userMessage
import com.ehs.fitness.data.model.FoodOption
import com.ehs.fitness.data.model.ManagedLink
import com.ehs.fitness.data.repository.DietRepository
import com.ehs.fitness.data.repository.StudentRepository
import com.ehs.fitness.domain.diet.MealDraft
import com.ehs.fitness.domain.diet.MealFoodDraft
import com.ehs.fitness.domain.students.ManagedPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class DietFormUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val formError: String? = null,
    val readOnly: Boolean = false,
    val name: String = "",
    val hour: String = "",
    val foods: List<MealFoodDraft> = emptyList(),
    val query: String = "",
    val searching: Boolean = false,
    val results: List<FoodOption> = emptyList(),
    val searchError: String? = null,
    val saved: Boolean = false,
) {
    val totals: String
        get() = MealDraft.totals(foods)
}

/**
 * Formulário de refeição (criar/editar a dieta do próprio usuário). Aluno com
 * nutricionista ativo entra em modo somente leitura, como na listagem.
 */
class DietFormViewModel(
    private val repository: DietRepository,
    private val students: StudentRepository,
    private val roles: List<String>,
    private val mealId: Int?,
) : ViewModel() {
    private val _state = MutableStateFlow(DietFormUiState())
    val state: StateFlow<DietFormUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val links = linksOrNull()
            val manager = links?.let { ManagedPlan.manager(it, ManagedPlan.NUTRITIONIST) }
            if (!ManagedPlan.canManage(roles, links, ManagedPlan.NUTRITIONIST)) {
                _state.update {
                    it.copy(
                        loading = false,
                        readOnly = true,
                        error = manager?.let { name ->
                            "Gerenciado por $name. A edição acontece na versão web."
                        } ?: "A edição da dieta acontece na versão web do EHS Fitness.",
                    )
                }
                return@launch
            }

            try {
                val meal = mealId?.let { id -> repository.meals().firstOrNull { it.id == id } }
                if (mealId != null && meal == null) {
                    _state.update {
                        it.copy(loading = false, error = "Refeição não encontrada. Volte e tente novamente.")
                    }
                    return@launch
                }
                _state.update {
                    it.copy(
                        loading = false,
                        error = null,
                        name = meal?.name.orEmpty(),
                        hour = meal?.hour.orEmpty(),
                        foods = meal?.let(MealDraft::drafts).orEmpty(),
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

    fun onHourChange(value: String) {
        _state.update { it.copy(hour = hourInput(value), formError = null) }
    }

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value, searchError = null) }
        searchJob?.cancel()
        val term = value.trim()
        if (term.length < 2) {
            _state.update { it.copy(results = emptyList(), searching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(350)
            _state.update { it.copy(searching = true) }
            try {
                val results = repository.searchFoods(term)
                _state.update { it.copy(results = results, searching = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        searching = false,
                        results = emptyList(),
                        searchError = e.userMessage("Não foi possível buscar alimentos."),
                    )
                }
            }
        }
    }

    fun addFood(food: FoodOption) {
        _state.update {
            it.copy(
                foods = MealDraft.add(it.foods, food),
                query = "",
                results = emptyList(),
                formError = null,
            )
        }
    }

    fun removeFood(foodId: Int) {
        _state.update { it.copy(foods = MealDraft.remove(it.foods, foodId)) }
    }

    fun setQuantity(foodId: Int, value: String) {
        val quantity = value.filter(Char::isDigit).take(4)
        _state.update { state ->
            state.copy(
                foods = state.foods.map { draft ->
                    if (draft.food.id == foodId) draft.copy(quantity = quantity) else draft
                },
                formError = null,
            )
        }
    }

    fun setObservation(foodId: Int, value: String) {
        _state.update { state ->
            state.copy(
                foods = state.foods.map { draft ->
                    if (draft.food.id == foodId) draft.copy(observation = value) else draft
                },
            )
        }
    }

    /** Atalho da medida caseira ("1 fatia ≈ 25 g") preenche a quantidade. */
    fun applyPortion(foodId: Int, count: Int) {
        _state.update { state ->
            state.copy(
                foods = state.foods.map { draft ->
                    if (draft.food.id != foodId) {
                        draft
                    } else {
                        val grams = (draft.food.portionGrams * count).roundToInt()
                        draft.copy(quantity = grams.toString())
                    }
                },
            )
        }
    }

    fun save() {
        val state = _state.value
        if (state.saving || state.readOnly) return
        val error = MealDraft.validate(state.name, state.hour, state.foods)
        if (error != null) {
            _state.update { it.copy(formError = error) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(saving = true, formError = null) }
            try {
                val foods = state.foods.map(MealDraft::toMealFood)
                if (mealId != null) {
                    repository.updateMeal(mealId, state.name, state.hour, foods)
                } else {
                    repository.createMeal(state.name, state.hour, foods)
                }
                _state.update { it.copy(saving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(saving = false, formError = e.userMessage("Não foi possível salvar a refeição."))
                }
            }
        }
    }

    /** Máscara "HH:mm" com dois-pontos automático ao digitar os minutos. */
    private fun hourInput(value: String): String {
        val digits = value.filter(Char::isDigit).take(4)
        if (value.length < digits.length) return digits
        return if (digits.length <= 2) digits else "${digits.take(2)}:${digits.drop(2)}"
    }
}
