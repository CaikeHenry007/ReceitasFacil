package com.receitasfacil.app.data.repository

import com.receitasfacil.app.data.model.AvaliacaoInsert
import com.receitasfacil.app.data.model.Categoria
import com.receitasfacil.app.data.model.FavoritoComReceita
import com.receitasfacil.app.data.model.FavoritoInsert
import com.receitasfacil.app.data.model.IdDto
import com.receitasfacil.app.data.model.IngredienteInsert
import com.receitasfacil.app.data.model.PreparoInsert
import com.receitasfacil.app.data.model.Receita
import com.receitasfacil.app.data.model.ReceitaDetalhe
import com.receitasfacil.app.data.model.ReceitaForm
import com.receitasfacil.app.data.model.ReceitaInsert
import com.receitasfacil.app.data.model.Subcategoria
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import java.util.UUID

class RecipeRepository(private val client: SupabaseClient) {

    private companion object {
        const val BUCKET = "receitas"

        // Receita + autor + notas (para calcular a média no app)
        const val CARD = "*, usuarios!receitas_usuario_id_fkey(nome), avaliacoes(nota)"

        // Receita completa
        const val DETALHE =
            "*, usuarios!receitas_usuario_id_fkey(nome), categorias(nome), subcategorias(nome), " +
                "ingredientes(*), preparo(*), avaliacoes(*, usuarios!avaliacoes_usuario_id_fkey(nome))"
    }

    fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    private fun uid(): String = currentUserId() ?: error("Usuário não autenticado")

    // ------------------------------------------------------------------
    // Categorias
    // ------------------------------------------------------------------

    suspend fun categorias(): List<Categoria> =
        client.from("categorias")
            .select { order("nome", Order.ASCENDING) }
            .decodeList<Categoria>()

    suspend fun subcategorias(): List<Subcategoria> =
        client.from("subcategorias")
            .select()
            .decodeList<Subcategoria>()

    suspend fun subcategoria(id: String): Subcategoria =
        client.from("subcategorias")
            .select { filter { eq("id", id) } }
            .decodeSingle<Subcategoria>()

    // ------------------------------------------------------------------
    // Consultas de receitas
    // ------------------------------------------------------------------

    suspend fun receitasRecentes(quantidade: Long = 30): List<Receita> =
        client.from("receitas")
            .select(Columns.raw(CARD)) {
                order("created_at", Order.DESCENDING)
                limit(quantidade)
            }
            .decodeList<Receita>()

    suspend fun buscar(texto: String): List<Receita> =
        client.from("receitas")
            .select(Columns.raw(CARD)) {
                filter { ilike("titulo", "%$texto%") }
                order("created_at", Order.DESCENDING)
                limit(40)
            }
            .decodeList<Receita>()

    suspend fun receitasDaSubcategoria(subcategoriaId: String): List<Receita> =
        client.from("receitas")
            .select(Columns.raw(CARD)) {
                filter { eq("subcategoria_id", subcategoriaId) }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Receita>()

    suspend fun minhasReceitas(): List<Receita> =
        client.from("receitas")
            .select(Columns.raw(CARD)) {
                filter { eq("usuario_id", uid()) }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<Receita>()

    suspend fun detalhe(id: String): ReceitaDetalhe =
        client.from("receitas")
            .select(Columns.raw(DETALHE)) { filter { eq("id", id) } }
            .decodeSingle<ReceitaDetalhe>()

    // ------------------------------------------------------------------
    // Cadastro, edição e exclusão
    // ------------------------------------------------------------------

    /** Cria a receita (com foto opcional) e devolve o id gerado. */
    suspend fun criarReceita(form: ReceitaForm, imagemBytes: ByteArray?): String {
        val urlImagem = imagemBytes?.let { uploadImagem(it) }

        val criada = client.from("receitas")
            .insert(
                ReceitaInsert(
                    titulo = form.titulo,
                    descricao = form.descricao.ifBlank { null },
                    categoriaId = form.categoriaId,
                    subcategoriaId = form.subcategoriaId,
                    tempoPreparo = form.tempoPreparo,
                    porcoes = form.porcoes,
                    imagem = urlImagem,
                    usuarioId = uid()
                )
            ) { select() }
            .decodeSingle<Receita>()

        try {
            salvarItens(criada.id, form)
        } catch (e: Exception) {
            // desfaz a receita para não deixar registro incompleto
            runCatching { client.from("receitas").delete { filter { eq("id", criada.id) } } }
            throw e
        }
        return criada.id
    }

    /** Atualiza a receita; se [novaImagem] for nulo, mantém a foto atual. */
    suspend fun atualizarReceita(id: String, form: ReceitaForm, novaImagem: ByteArray?) {
        val urlImagem = novaImagem?.let { uploadImagem(it) }

        client.from("receitas").update({
            set("titulo", form.titulo)
            set("descricao", form.descricao.ifBlank { null })
            set("categoria_id", form.categoriaId)
            set("subcategoria_id", form.subcategoriaId)
            set("tempo_preparo", form.tempoPreparo)
            set("porcoes", form.porcoes)
            if (urlImagem != null) set("imagem", urlImagem)
        }) {
            filter { eq("id", id) }
        }

        client.from("ingredientes").delete { filter { eq("receita_id", id) } }
        client.from("preparo").delete { filter { eq("receita_id", id) } }
        salvarItens(id, form)
    }

    suspend fun excluirReceita(id: String) {
        // ingredientes, preparo, avaliações e favoritos são removidos em cascata
        client.from("receitas").delete { filter { eq("id", id) } }
    }

    private suspend fun salvarItens(receitaId: String, form: ReceitaForm) {
        if (form.ingredientes.isNotEmpty()) {
            client.from("ingredientes").insert(
                form.ingredientes.mapIndexed { i, texto ->
                    IngredienteInsert(receitaId = receitaId, descricao = texto, ordem = i)
                }
            )
        }
        if (form.passos.isNotEmpty()) {
            client.from("preparo").insert(
                form.passos.mapIndexed { i, texto ->
                    PreparoInsert(receitaId = receitaId, etapa = texto, ordem = i)
                }
            )
        }
    }

    private suspend fun uploadImagem(bytes: ByteArray): String {
        val caminho = "${uid()}/${UUID.randomUUID()}.jpg"
        val bucket = client.storage.from(BUCKET)
        bucket.upload(caminho, bytes)
        return bucket.publicUrl(caminho)
    }

    // ------------------------------------------------------------------
    // Favoritos
    // ------------------------------------------------------------------

    suspend fun favoritos(): List<Receita> =
        client.from("favoritos")
            .select(
                Columns.raw("receitas(*, usuarios!receitas_usuario_id_fkey(nome), avaliacoes(nota))")
            ) {
                filter { eq("usuario_id", uid()) }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<FavoritoComReceita>()
            .map { it.receitas }

    suspend fun isFavorito(receitaId: String): Boolean =
        client.from("favoritos")
            .select(Columns.list("id")) {
                filter {
                    eq("usuario_id", uid())
                    eq("receita_id", receitaId)
                }
            }
            .decodeList<IdDto>()
            .isNotEmpty()

    suspend fun adicionarFavorito(receitaId: String) {
        client.from("favoritos").insert(FavoritoInsert(usuarioId = uid(), receitaId = receitaId))
    }

    suspend fun removerFavorito(receitaId: String) {
        client.from("favoritos").delete {
            filter {
                eq("usuario_id", uid())
                eq("receita_id", receitaId)
            }
        }
    }

    // ------------------------------------------------------------------
    // Avaliações
    // ------------------------------------------------------------------

    /** Cria a avaliação do usuário ou atualiza a existente (1 por receita). */
    suspend fun avaliar(receitaId: String, nota: Int, comentario: String?) {
        val usuario = uid()
        val existente = client.from("avaliacoes")
            .select(Columns.list("id")) {
                filter {
                    eq("usuario_id", usuario)
                    eq("receita_id", receitaId)
                }
            }
            .decodeList<IdDto>()
            .firstOrNull()

        if (existente == null) {
            client.from("avaliacoes").insert(
                AvaliacaoInsert(
                    usuarioId = usuario,
                    receitaId = receitaId,
                    nota = nota,
                    comentario = comentario?.ifBlank { null }
                )
            )
        } else {
            client.from("avaliacoes").update({
                set("nota", nota)
                set("comentario", comentario?.ifBlank { null })
            }) {
                filter { eq("id", existente.id) }
            }
        }
    }
}
