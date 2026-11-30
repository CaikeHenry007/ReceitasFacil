package com.receitasfacil.app.ui.favorites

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

data class FavoritesUiState(
    val receitas: List<Receita> = emptyList(),
    val loading: Boolean = true,
    val erro: String? = null,
    val mensagem: String? = null
)

/** Tela 6 - Favoritos. */
class FavoritesViewModel(
    private val recipes: RecipeRepository = AppContainer.recipeRepository
) : ViewModel() {

    private val _state = MutableStateFlow(FavoritesUiState())
    val state: StateFlow<FavoritesUiState> = _state.asStateFlow()

    fun carregar() {
        viewModelScope.launch {
            if (_state.value.receitas.isEmpty()) _state.update { it.copy(loading = true, erro = null) }

            apiCall { recipes.favoritos() }
                .onSuccess { lista ->
                    _state.update { it.copy(receitas = lista, loading = false, erro = null) }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, erro = e.friendlyMessage()) }
                }
        }
    }

    fun remover(receitaId: String) {
        val anterior = _state.value.receitas
        _state.update { it.copy(receitas = anterior.filterNot { r -> r.id == receitaId }) }

        viewModelScope.launch {
            apiCall { recipes.removerFavorito(receitaId) }
                .onFailure { e ->
                    _state.update { it.copy(receitas = anterior, mensagem = e.friendlyMessage()) }
                }
        }
    }

    fun mensagemExibida() = _state.update { it.copy(mensagem = null) }
}
