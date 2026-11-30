package com.receitasfacil.app

import android.content.Context
import com.receitasfacil.app.data.repository.AuthRepository
import com.receitasfacil.app.data.repository.ProfileRepository
import com.receitasfacil.app.data.repository.RecipeRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

/**
 * Contêiner simples de dependências (singleton).
 * Os ViewModels recebem os repositórios por parâmetro com estes valores padrão.
 */
object AppContainer {

    lateinit var appContext: Context
        private set

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val supabase: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY
        ) {
            install(Auth)
            install(Postgrest)
            install(Storage)
        }
    }

    val authRepository: AuthRepository by lazy { AuthRepository(supabase) }
    val recipeRepository: RecipeRepository by lazy { RecipeRepository(supabase) }
    val profileRepository: ProfileRepository by lazy { ProfileRepository(supabase) }
}
