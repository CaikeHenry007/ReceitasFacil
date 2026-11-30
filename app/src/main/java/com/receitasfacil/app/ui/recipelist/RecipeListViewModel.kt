package com.receitasfacil.app.ui.recipelist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receitasfacil.app.AppContainer
import com.receitasfacil.app.data.model.Receita
import com.receitasfacil.app.data.repository.RecipeRepository
import com.receitasfacil.app.util.apiCall
import com.receitasfacil.app.util.friendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecipeListUiState(
    val titulo: String = "",
    val receitas: List<Receita> = emptyList(),
    val loading: Boolean = true,
    val erro: String? = null
)

/**
 * Tela 3 - Lista de Receitas. Também é reutilizada para
 * "Minhas receitas" (receitas publicadas pelo usuário, no Perfil).
 */
class RecipeListViewModel(
    private val recipes: RecipeRepository = AppContainer.recipeRepository
) : ViewModel() {

    private val _state = MutableStateFlow(RecipeListUiState())
    val state: StateFlow<RecipeListUiState> = _state.asStateFlow()

    fun carregarSubcategoria(subcategoriaId: String) {
        viewModelScope.launch {
            if (_state.value.receitas.isEmpty()) _state.update { it.copy(loading = true, erro = null) }

            val resultado = apiCall {
                val sub = recipes.subcategoria(subcategoriaId)
                sub.nome to recipes.receitasDaSubcategoria(subcategoriaId)
            }
            resultado
                .onSuccess { (nome, lista) ->
                    _state.update { it.copy(titulo = nome, receitas = lista, loading = false, erro = null) }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, erro = e.friendlyMessage()) }
                }
        }
    }

    fun carregarMinhas() {
        viewModelScope.launch {
            if (_state.value.receitas.isEmpty()) _state.update { it.copy(loading = true, erro = null) }

            apiCall { recipes.minhasReceitas() }
                .onSuccess { lista ->
                    _state.update { it.copy(titulo = "Minhas receitas", receitas = lista, loading = false, erro = null) }
                }
                .onFailure { e ->
                    _state.update { it.copy(titulo = "Minhas receitas", loading = false, erro = e.friendlyMessage()) }
                }
        }
    }
}
