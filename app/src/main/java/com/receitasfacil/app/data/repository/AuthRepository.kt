package com.receitasfacil.app.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepository(private val client: SupabaseClient) {

    val sessionStatus: Flow<SessionStatus> get() = client.auth.sessionStatus

    fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    suspend fun signIn(email: String, password: String) {
        client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    /**
     * Cria a conta no Supabase Auth. O perfil na tabela "usuarios" é criado
     * por um trigger no banco (ver supabase/schema.sql).
     *
     * @return true se o usuário já ficou logado; false se o projeto exige
     * confirmação de e-mail antes do primeiro login.
     */
    suspend fun signUp(nome: String, email: String, password: String): Boolean {
        client.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
            this.data = buildJsonObject { put("nome", nome.trim()) }
        }
        return client.auth.currentSessionOrNull() != null
    }

    suspend fun signOut() {
        client.auth.signOut()
    }
}
