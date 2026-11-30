package com.receitasfacil.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receitasfacil.app.AppContainer
import com.receitasfacil.app.data.model.Avaliacao
import com.receitasfacil.app.data.model.ReceitaDetalhe
import com.receitasfacil.app.data.repository.RecipeRepository
import com.receitasfacil.app.util.apiCall
import com.receitasfacil.app.util.friendlyMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailUiState(
    val loading: Boolean = true,
    val erro: String? = null,
    val receita: ReceitaDetalhe? = null,
    val favorito: Boolean = false,
    val isOwner: Boolean = false,
    val minhaAvaliacao: Avaliacao? = null,
    // estado dos checklists (RF13 e RF14); mantido no ViewModel para sobreviver a rotação
    val ingredientesMarcados: Set<String> = emptySet(),
    val passosMarcados: Set<String> = emptySet(),
    val enviandoAvaliacao: Boolean = false,
    val excluida: Boolean = false,
    val mensagem: String? = null
)

/** Tela 4 - Detalhes da Receita. */
class DetailViewModel(
    private val recipes: RecipeRepository = AppContainer.recipeRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    private var receitaId: String? = null

    fun carregar(id: String) {
        receitaId = id
        viewModelScope.launch {
            if (_state.value.receita == null) _state.update { it.copy(loading = true, erro = null) }

            val resultado = apiCall {
                coroutineScope {
                    val detalhe = async { recipes.detalhe(id) }
                    val favorito = async { recipes.isFavorito(id) }
                    detalhe.await() to favorito.await()
                }
            }

            resultado
                .onSuccess { (detalhe, favorito) ->
                    val meuId = recipes.currentUserId()
                    _state.update {
                        it.copy(
                            loading = false,
                            erro = null,
                            receita = detalhe,
                            favorito = favorito,
                            isOwner = detalhe.usuarioId == meuId,
                            minhaAvaliacao = detalhe.avaliacoes.firstOrNull { a -> a.usuarioId == meuId }
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, erro = e.friendlyMessage()) }
                }
        }
    }

    fun alternarFavorito() {
        val id = receitaId ?: return
        val novo = !_state.value.favorito
        _state.update { it.copy(favorito = novo) } // atualização otimista

        viewModelScope.launch {
            apiCall {
                if (novo) recipes.adicionarFavorito(id) else recipes.removerFavorito(id)
            }.onSuccess {
                _state.update {
                    it.copy(mensagem = if (novo) "Adicionada aos favoritos" else "Removida dos favoritos")
                }
            }.onFailure { e ->
                _state.update { it.copy(favorito = !novo, mensagem = e.friendlyMessage()) }
            }
        }
    }

    fun alternarIngrediente(id: String) = _state.update {
        it.copy(ingredientesMarcados = it.ingredientesMarcados.toggle(id))
    }

    fun alternarPasso(id: String) = _state.update {
        it.copy(passosMarcados = it.passosMarcados.toggle(id))
    }

    fun enviarAvaliacao(nota: Int, comentario: String) {
        val id = receitaId ?: return
        if (nota !in 1..5) return

        viewModelScope.launch {
            _state.update { it.copy(enviandoAvaliacao = true) }
            apiCall { recipes.avaliar(id, nota, comentario) }
                .onSuccess {
                    _state.update { it.copy(enviandoAvaliacao = false, mensagem = "Avaliação enviada!") }
                    carregar(id)
                }
                .onFailure { e ->
                    _state.update { it.copy(enviandoAvaliacao = false, mensagem = e.friendlyMessage()) }
                }
        }
    }

    fun excluirReceita() {
        val id = receitaId ?: return
        viewModelScope.launch {
            apiCall { recipes.excluirReceita(id) }
                .onSuccess { _state.update { it.copy(excluida = true) } }
                .onFailure { e -> _state.update { it.copy(mensagem = e.friendlyMessage()) } }
        }
    }

    fun mensagemExibida() = _state.update { it.copy(mensagem = null) }

    private fun Set<String>.toggle(id: String): Set<String> =
        if (id in this) this - id else this + id
}
