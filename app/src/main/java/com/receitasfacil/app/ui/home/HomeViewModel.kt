package com.receitasfacil.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receitasfacil.app.AppContainer
import com.receitasfacil.app.data.model.Categoria
import com.receitasfacil.app.data.model.Receita
import com.receitasfacil.app.data.model.Subcategoria
import com.receitasfacil.app.data.model.Usuario
import com.receitasfacil.app.data.repository.ProfileRepository
import com.receitasfacil.app.data.repository.RecipeRepository
import com.receitasfacil.app.util.apiCall
import com.receitasfacil.app.util.friendlyMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val nome: String = "",
    val fotoPerfil: String? = null,
    val categorias: List<Categoria> = emptyList(),
    val subcategorias: List<Subcategoria> = emptyList(),
    val categoriaId: String? = null,
    val populares: List<Receita> = emptyList(),
    val query: String = "",
    val resultados: List<Receita> = emptyList(),
    val buscando: Boolean = false,
    val loading: Boolean = true,
    val erro: String? = null
) {
    val subcategoriasDaCategoria: List<Subcategoria>
        get() = subcategorias.filter { it.categoriaId == categoriaId }
}

private data class HomeData(
    val categorias: List<Categoria>,
    val subcategorias: List<Subcategoria>,
    val populares: List<Receita>,
    val usuario: Usuario?
)

/** Tela 2 - Home: categorias, subcategorias, receitas populares e busca. */
class HomeViewModel(
    private val recipes: RecipeRepository = AppContainer.recipeRepository,
    private val profile: ProfileRepository = AppContainer.profileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    fun carregar() {
        viewModelScope.launch {
            // só mostra o spinner na primeira carga; depois atualiza em silêncio
            if (_state.value.categorias.isEmpty()) {
                _state.update { it.copy(loading = true, erro = null) }
            }

            val resultado = apiCall {
                coroutineScope {
                    val categorias = async { recipes.categorias() }
                    val subcategorias = async { recipes.subcategorias() }
                    val populares = async { recipes.receitasRecentes() }
                    val usuario = async { runCatching { profile.usuario() }.getOrNull() }
                    HomeData(
                        categorias = categorias.await(),
                        subcategorias = subcategorias.await(),
                        populares = populares.await(),
                        usuario = usuario.await()
                    )
                }
            }

            resultado
                .onSuccess { dados ->
                    _state.update {
                        it.copy(
                            loading = false,
                            erro = null,
                            categorias = dados.categorias,
                            subcategorias = dados.subcategorias,
                            categoriaId = it.categoriaId ?: dados.categorias.firstOrNull()?.id,
                            populares = dados.populares
                                .sortedByDescending { r -> r.notaMedia }
                                .take(12),
                            nome = dados.usuario?.nome ?: it.nome,
                            fotoPerfil = dados.usuario?.fotoPerfil ?: it.fotoPerfil
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, erro = e.friendlyMessage()) }
                }
        }
    }

    fun selecionarCategoria(id: String) = _state.update { it.copy(categoriaId = id) }

    /** Busca por título com debounce para não consultar a API a cada tecla. */
    fun onQueryChange(texto: String) {
        _state.update { it.copy(query = texto) }
        searchJob?.cancel()

        if (texto.isBlank()) {
            _state.update { it.copy(resultados = emptyList(), buscando = false) }
            return
        }

        searchJob = viewModelScope.launch {
            delay(400)
            _state.update { it.copy(buscando = true) }
            apiCall { recipes.buscar(texto.trim()) }
                .onSuccess { lista ->
                    _state.update { it.copy(resultados = lista, buscando = false, erro = null) }
                }
                .onFailure { e ->
                    _state.update { it.copy(buscando = false, erro = e.friendlyMessage()) }
                }
        }
    }
}
