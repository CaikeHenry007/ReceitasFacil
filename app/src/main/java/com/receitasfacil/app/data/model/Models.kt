package com.receitasfacil.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------
// Tabelas do banco (leitura)
// ---------------------------------------------------------------------

@Serializable
data class Usuario(
    val id: String,
    val nome: String = "",
    val email: String = "",
    @SerialName("foto_perfil") val fotoPerfil: String? = null
)

@Serializable
data class Categoria(
    val id: String,
    val nome: String
)

@Serializable
data class Subcategoria(
    val id: String,
    @SerialName("categoria_id") val categoriaId: String,
    val nome: String
)

/** Objetos aninhados devolvidos pelo PostgREST (ex.: usuarios(nome)). */
@Serializable
data class NomeDto(val nome: String? = null)

@Serializable
data class NotaDto(val nota: Int = 0)

@Serializable
data class IdDto(val id: String)

/** Receita para listagens (card), já com autor e notas embutidos. */
@Serializable
data class Receita(
    val id: String,
    val titulo: String,
    val descricao: String? = null,
    @SerialName("categoria_id") val categoriaId: String? = null,
    @SerialName("subcategoria_id") val subcategoriaId: String? = null,
    @SerialName("tempo_preparo") val tempoPreparo: Int = 0,
    val porcoes: Int = 1,
    val imagem: String? = null,
    @SerialName("usuario_id") val usuarioId: String,
    val usuarios: NomeDto? = null,
    val avaliacoes: List<NotaDto> = emptyList()
) {
    val autor: String get() = usuarios?.nome?.takeIf { it.isNotBlank() } ?: "Anônimo"
    val totalAvaliacoes: Int get() = avaliacoes.size
    val notaMedia: Double
        get() = if (avaliacoes.isEmpty()) 0.0 else avaliacoes.sumOf { it.nota }.toDouble() / avaliacoes.size
}

@Serializable
data class Ingrediente(
    val id: String,
    @SerialName("receita_id") val receitaId: String,
    val descricao: String,
    val ordem: Int = 0
)

@Serializable
data class Preparo(
    val id: String,
    @SerialName("receita_id") val receitaId: String,
    val etapa: String,
    val ordem: Int = 0
)

@Serializable
data class Avaliacao(
    val id: String,
    @SerialName("usuario_id") val usuarioId: String,
    @SerialName("receita_id") val receitaId: String,
    val nota: Int,
    val comentario: String? = null,
    val usuarios: NomeDto? = null
) {
    val autor: String get() = usuarios?.nome?.takeIf { it.isNotBlank() } ?: "Anônimo"
}

/** Receita completa para a tela de detalhes. */
@Serializable
data class ReceitaDetalhe(
    val id: String,
    val titulo: String,
    val descricao: String? = null,
    @SerialName("categoria_id") val categoriaId: String? = null,
    @SerialName("subcategoria_id") val subcategoriaId: String? = null,
    @SerialName("tempo_preparo") val tempoPreparo: Int = 0,
    val porcoes: Int = 1,
    val imagem: String? = null,
    @SerialName("usuario_id") val usuarioId: String,
    val usuarios: NomeDto? = null,
    val categorias: NomeDto? = null,
    val subcategorias: NomeDto? = null,
    val ingredientes: List<Ingrediente> = emptyList(),
    val preparo: List<Preparo> = emptyList(),
    val avaliacoes: List<Avaliacao> = emptyList()
) {
    val autor: String get() = usuarios?.nome?.takeIf { it.isNotBlank() } ?: "Anônimo"
    val categoria: String get() = categorias?.nome.orEmpty()
    val subcategoria: String get() = subcategorias?.nome.orEmpty()
    val totalAvaliacoes: Int get() = avaliacoes.size
    val notaMedia: Double
        get() = if (avaliacoes.isEmpty()) 0.0 else avaliacoes.sumOf { it.nota }.toDouble() / avaliacoes.size
    val ingredientesOrdenados: List<Ingrediente> get() = ingredientes.sortedBy { it.ordem }
    val passosOrdenados: List<Preparo> get() = preparo.sortedBy { it.ordem }
}

/** Linha de "favoritos" com a receita embutida. */
@Serializable
data class FavoritoComReceita(val receitas: Receita)

// ---------------------------------------------------------------------
// DTOs de escrita (sem "id", que é gerado pelo banco)
// ---------------------------------------------------------------------

@Serializable
data class ReceitaInsert(
    val titulo: String,
    val descricao: String?,
    @SerialName("categoria_id") val categoriaId: String,
    @SerialName("subcategoria_id") val subcategoriaId: String,
    @SerialName("tempo_preparo") val tempoPreparo: Int,
    val porcoes: Int,
    val imagem: String?,
    @SerialName("usuario_id") val usuarioId: String
)

@Serializable
data class IngredienteInsert(
    @SerialName("receita_id") val receitaId: String,
    val descricao: String,
    val ordem: Int
)

@Serializable
data class PreparoInsert(
    @SerialName("receita_id") val receitaId: String,
    val etapa: String,
    val ordem: Int
)

@Serializable
data class AvaliacaoInsert(
    @SerialName("usuario_id") val usuarioId: String,
    @SerialName("receita_id") val receitaId: String,
    val nota: Int,
    val comentario: String?
)

@Serializable
data class FavoritoInsert(
    @SerialName("usuario_id") val usuarioId: String,
    @SerialName("receita_id") val receitaId: String
)

/** Dados do formulário de publicação/edição já validados. */
data class ReceitaForm(
    val titulo: String,
    val descricao: String,
    val categoriaId: String,
    val subcategoriaId: String,
    val tempoPreparo: Int,
    val porcoes: Int,
    val ingredientes: List<String>,
    val passos: List<String>
)
