package com.ehs.fitness.feature.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.fitness.core.network.userMessage
import com.ehs.fitness.data.model.Meal
import com.ehs.fitness.data.repository.DietRepository
import com.ehs.fitness.domain.shopping.ShoppingItem
import com.ehs.fitness.domain.shopping.ShoppingList
import com.ehs.fitness.domain.shopping.ShoppingPeriod
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShoppingListUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val period: ShoppingPeriod = ShoppingPeriod.WEEK,
    val meals: List<Meal> = emptyList(),
    val checked: Set<String> = emptySet(),
) {
    val items: List<ShoppingItem>
        get() = ShoppingList.build(meals, period.days)

    val totalLabel: String
        get() = ShoppingList.formatWeight(ShoppingList.totalGrams(items))

    val checkedCount: Int
        get() = ShoppingList.checkedCount(items, checked)
}

/**
 * Lista de compras gerada a partir das refeições do plano (`GET /fitness/diet/meals`).
 * As marcações são locais e zeram quando o período muda.
 */
class ShoppingListViewModel(
    private val repository: DietRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ShoppingListUiState())
    val state: StateFlow<ShoppingListUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(loading = true, error = null) }
            else _state.update { it.copy(refreshing = true) }
            try {
                val meals = repository.meals()
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = null,
                        meals = meals,
                        checked = emptySet(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = e.userMessage("Não foi possível carregar a lista de compras."),
                    )
                }
            }
        }
    }

    fun selectPeriod(period: ShoppingPeriod) {
        if (_state.value.period == period) return
        _state.update { it.copy(period = period, checked = emptySet()) }
    }

    fun toggle(key: String) {
        _state.update { state ->
            val checked = if (key in state.checked) state.checked - key else state.checked + key
            state.copy(checked = checked)
        }
    }
}
