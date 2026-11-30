package com.receitasfacil.app.util

import io.github.jan.supabase.exceptions.HttpRequestException
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

/**
 * Executa uma chamada de API devolvendo Result, sem engolir o cancelamento
 * de corrotinas (importante para o debounce da busca e para o ciclo de vida).
 */
inline fun <T> apiCall(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

/** Converte exceções técnicas em mensagens amigáveis (RNF07). */
fun Throwable.friendlyMessage(): String {
    val msg = message.orEmpty()
    return when {
        this is HttpRequestException || this is IOException ->
            "Sem conexão com a internet. Verifique sua rede e tente novamente."
        msg.contains("Invalid login credentials", ignoreCase = true) ->
            "E-mail ou senha incorretos."
        msg.contains("already registered", ignoreCase = true) ||
            msg.contains("already been registered", ignoreCase = true) ->
            "Este e-mail já está cadastrado."
        msg.contains("Email not confirmed", ignoreCase = true) ->
            "Confirme seu e-mail antes de entrar."
        msg.contains("rate limit", ignoreCase = true) ->
            "Muitas tentativas. Aguarde um instante e tente de novo."
        msg.contains("row-level security", ignoreCase = true) ||
            msg.contains("permission denied", ignoreCase = true) ->
            "Você não tem permissão para realizar esta ação."
        else -> "Algo deu errado. Tente novamente."
    }
}

fun Double.formatNota(): String =
    if (this <= 0.0) "Novo" else String.format(Locale.US, "%.1f", this)

fun emojiDaSubcategoria(nome: String): String = when (nome.trim().lowercase()) {
    "bolos" -> "🍰"
    "tortas" -> "🥧"
    "pudins" -> "🍮"
    "mousses" -> "🍫"
    "brigadeiros" -> "🍬"
    "massas" -> "🍝"
    "lanches" -> "🍔"
    "carnes" -> "🥩"
    "saladas" -> "🥗"
    "sopas" -> "🍲"
    else -> "🍽️"
}
