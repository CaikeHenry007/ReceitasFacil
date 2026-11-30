package com.receitasfacil.app.data.repository

import com.receitasfacil.app.data.model.IdDto
import com.receitasfacil.app.data.model.Usuario
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import java.util.UUID

class ProfileRepository(private val client: SupabaseClient) {

    private fun uid(): String =
        client.auth.currentUserOrNull()?.id ?: error("Usuário não autenticado")

    suspend fun usuario(): Usuario =
        client.from("usuarios")
            .select { filter { eq("id", uid()) } }
            .decodeSingle<Usuario>()

    suspend fun atualizarNome(nome: String) {
        client.from("usuarios").update({ set("nome", nome) }) {
            filter { eq("id", uid()) }
        }
    }

    suspend fun totalReceitasPublicadas(): Int =
        client.from("receitas")
            .select(Columns.list("id")) { filter { eq("usuario_id", uid()) } }
            .decodeList<IdDto>()
            .size

    /** Envia a nova foto de perfil para o Storage e grava a URL em usuarios.foto_perfil. */
    suspend fun atualizarFoto(bytes: ByteArray) {
        val caminho = "${uid()}/avatar-${UUID.randomUUID()}.jpg"
        val bucket = client.storage.from("receitas")
        bucket.upload(caminho, bytes)
        val url = bucket.publicUrl(caminho)
        client.from("usuarios").update({ set("foto_perfil", url) }) {
            filter { eq("id", uid()) }
        }
    }

    suspend fun totalAvaliacoesRealizadas(): Int =
        client.from("avaliacoes")
            .select(Columns.list("id")) { filter { eq("usuario_id", uid()) } }
            .decodeList<IdDto>()
            .size
}
