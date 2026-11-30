package com.receitasfacil.app.ui.publish

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receitasfacil.app.AppContainer
import com.receitasfacil.app.data.model.Categoria
import com.receitasfacil.app.data.model.ReceitaForm
import com.receitasfacil.app.data.model.Subcategoria
import com.receitasfacil.app.data.repository.RecipeRepository
import com.receitasfacil.app.util.ImageUtils
import com.receitasfacil.app.util.apiCall
import com.receitasfacil.app.util.friendlyMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PublishUiState(
    val editId: String? = null,
    val loading: Boolean = true,
    val erroCarga: String? = null,

    val titulo: String = "",
    val descricao: String = "",
    val categorias: List<Categoria> = emptyList(),
    val subcategorias: List<Subcategoria> = emptyList(),
    val categoriaId: String? = null,
    val subcategoriaId: String? = null,
    val tempo: String = "",
    val porcoes: String = "",
    val imagemUri: Uri? = null,
    val imagemAtual: String? = null,
    val ingredientes: List<String> = listOf(""),
    val passos: List<String> = listOf(""),

    /** Erros de validação por campo (RNF09). */
    val erros: Map<String, String> = emptyMap(),
    val salvando: Boolean = false,
    val erro: String? = null,
    val idSalvo: String? = null
) {
    val subcategoriasDaCategoria: List<Subcategoria>
        get() = subcategorias.filter { it.categoriaId == categoriaId }
    val categoriaNome: String get() = categorias.firstOrNull { it.id == categoriaId }?.nome.orEmpty()
    val subcategoriaNome: String get() = subcategorias.firstOrNull { it.id == subcategoriaId }?.nome.orEmpty()
}

/** Tela 5 - Publicar Receita (também usada para editar uma receita própria). */
class PublishViewModel(
    private val recipes: RecipeRepository = AppContainer.recipeRepository
) : ViewModel() {

    private val _state = MutableStateFlow(PublishUiState())
    val state: StateFlow<PublishUiState> = _state.asStateFlow()

    private var iniciado = false

    /** Carrega categorias e, no modo edição, os dados da receita. Só roda uma vez por ViewModel. */
    fun iniciar(editId: String?) {
        if (iniciado) return
        iniciado = true

        viewModelScope.launch {
            _state.update { it.copy(loading = true, erroCarga = null, editId = editId) }

            val resultado = apiCall {
                coroutineScope {
                    val categorias = async { recipes.categorias() }
                    val subcategorias = async { recipes.subcategorias() }
                    val detalhe = editId?.let { id -> async { recipes.detalhe(id) } }
                    Triple(categorias.await(), subcategorias.await(), detalhe?.await())
                }
            }

            resultado
                .onSuccess { (categorias, subcategorias, detalhe) ->
                    if (detalhe != null && detalhe.usuarioId != recipes.currentUserId()) {
                        _state.update {
                            it.copy(loading = false, erroCarga = "Você só pode editar as suas próprias receitas.")
                        }
                    } else {
                        _state.update {
                            it.copy(
                                loading = false,
                                categorias = categorias,
                                subcategorias = subcategorias,
                                titulo = detalhe?.titulo ?: it.titulo,
                                descricao = detalhe?.descricao ?: it.descricao,
                                categoriaId = detalhe?.categoriaId ?: it.categoriaId,
                                subcategoriaId = detalhe?.subcategoriaId ?: it.subcategoriaId,
                                tempo = detalhe?.tempoPreparo?.toString() ?: it.tempo,
                                porcoes = detalhe?.porcoes?.toString() ?: it.porcoes,
                                imagemAtual = detalhe?.imagem ?: it.imagemAtual,
                                ingredientes = detalhe?.ingredientesOrdenados
                                    ?.map { i -> i.descricao }
                                    ?.ifEmpty { listOf("") } ?: it.ingredientes,
                                passos = detalhe?.passosOrdenados
                                    ?.map { p -> p.etapa }
                                    ?.ifEmpty { listOf("") } ?: it.passos
                            )
                        }
                    }
                }
                .onFailure { e ->
                    iniciado = false // permite "Tentar novamente"
                    _state.update { it.copy(loading = false, erroCarga = e.friendlyMessage()) }
                }
        }
    }

    // ------------------------------------------------------------------
    // Edição dos campos
    // ------------------------------------------------------------------

    private fun limpaErro(campo: String): (PublishUiState) -> PublishUiState = { s ->
        s.copy(erros = s.erros - campo, erro = null)
    }

    fun onTitulo(v: String) = _state.update { limpaErro("titulo")(it).copy(titulo = v) }
    fun onDescricao(v: String) = _state.update { it.copy(descricao = v) }

    fun onCategoria(id: String) = _state.update {
        if (it.categoriaId == id) it
        else limpaErro("categoria")(it).copy(categoriaId = id, subcategoriaId = null)
    }

    fun onSubcategoria(id: String) = _state.update { limpaErro("subcategoria")(it).copy(subcategoriaId = id) }

    fun onTempo(v: String) = _state.update { limpaErro("tempo")(it).copy(tempo = v.filter(Char::isDigit).take(4)) }
    fun onPorcoes(v: String) = _state.update { limpaErro("porcoes")(it).copy(porcoes = v.filter(Char::isDigit).take(3)) }

    fun onImagem(uri: Uri?) {
        if (uri != null) _state.update { it.copy(imagemUri = uri) }
    }

    // Ingredientes e etapas dinâmicos

    fun setIngrediente(i: Int, v: String) = _state.update {
        limpaErro("ingredientes")(it).copy(ingredientes = it.ingredientes.replaceAt(i, v))
    }

    fun addIngrediente() = _state.update { it.copy(ingredientes = it.ingredientes + "") }

    fun removerIngrediente(i: Int) = _state.update {
        if (it.ingredientes.size <= 1) it else it.copy(ingredientes = it.ingredientes.filterIndexed { idx, _ -> idx != i })
    }

    fun setPasso(i: Int, v: String) = _state.update {
        limpaErro("passos")(it).copy(passos = it.passos.replaceAt(i, v))
    }

    fun addPasso() = _state.update { it.copy(passos = it.passos + "") }

    fun removerPasso(i: Int) = _state.update {
        if (it.passos.size <= 1) it else it.copy(passos = it.passos.filterIndexed { idx, _ -> idx != i })
    }

    private fun List<String>.replaceAt(i: Int, v: String): List<String> =
        mapIndexed { idx, atual -> if (idx == i) v else atual }

    // ------------------------------------------------------------------
    // Validação e envio
    // ------------------------------------------------------------------

    private fun validar(s: PublishUiState): Map<String, String> = buildMap {
        if (s.titulo.isBlank()) put("titulo", "Informe o nome da receita")
        if (s.categoriaId == null) put("categoria", "Escolha uma categoria")
        if (s.subcategoriaId == null) put("subcategoria", "Escolha uma subcategoria")
        if ((s.tempo.toIntOrNull() ?: 0) <= 0) put("tempo", "Informe o tempo (min)")
        if ((s.porcoes.toIntOrNull() ?: 0) <= 0) put("porcoes", "Informe as porções")
        if (s.ingredientes.none { it.isNotBlank() }) put("ingredientes", "Adicione ao menos um ingrediente")
        if (s.passos.none { it.isNotBlank() }) put("passos", "Adicione ao menos uma etapa")
    }

    fun salvar() {
        val s = _state.value
        if (s.salvando) return

        val erros = validar(s)
        _state.update { it.copy(erros = erros) }
        if (erros.isNotEmpty()) return

        val form = ReceitaForm(
            titulo = s.titulo.trim(),
            descricao = s.descricao.trim(),
            categoriaId = s.categoriaId.orEmpty(),
            subcategoriaId = s.subcategoriaId.orEmpty(),
            tempoPreparo = s.tempo.toInt(),
            porcoes = s.porcoes.toInt(),
            ingredientes = s.ingredientes.map { it.trim() }.filter { it.isNotEmpty() },
            passos = s.passos.map { it.trim() }.filter { it.isNotEmpty() }
        )

        viewModelScope.launch {
            _state.update { it.copy(salvando = true, erro = null) }

            val resultado = apiCall {
                val bytes = s.imagemUri?.let { uri ->
                    withContext(Dispatchers.IO) { ImageUtils.comprimir(AppContainer.appContext, uri) }
                }
                if (s.editId == null) {
                    recipes.criarReceita(form, bytes)
                } else {
                    recipes.atualizarReceita(s.editId, form, bytes)
                    s.editId
                }
            }

            resultado
                .onSuccess { id -> _state.update { it.copy(salvando = false, idSalvo = id) } }
                .onFailure { e -> _state.update { it.copy(salvando = false, erro = e.friendlyMessage()) } }
        }
    }

    /** Chamado pela tela depois de navegar; limpa o formulário no modo "nova receita". */
    fun consumirSalvo() = _state.update {
        if (it.editId == null) {
            PublishUiState(
                loading = false,
                categorias = it.categorias,
                subcategorias = it.subcategorias
            )
        } else {
            it.copy(idSalvo = null)
        }
    }
}
