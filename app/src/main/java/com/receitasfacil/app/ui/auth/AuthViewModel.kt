package com.receitasfacil.app.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receitasfacil.app.AppContainer
import com.receitasfacil.app.data.repository.AuthRepository
import com.receitasfacil.app.util.apiCall
import com.receitasfacil.app.util.friendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val modoLogin: Boolean = true,
    val nome: String = "",
    val email: String = "",
    val senha: String = "",
    val confirmarSenha: String = "",
    val nomeErro: String? = null,
    val emailErro: String? = null,
    val senhaErro: String? = null,
    val confirmarErro: String? = null,
    val loading: Boolean = false,
    val erro: String? = null,
    val info: String? = null
)

/** Tela 1 - Autenticação (alterna entre Entrar e Cadastrar sem trocar de tela). */
class AuthViewModel(
    private val repo: AuthRepository = AppContainer.authRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun setModoLogin(login: Boolean) = _state.update {
        it.copy(
            modoLogin = login,
            nomeErro = null, emailErro = null, senhaErro = null, confirmarErro = null,
            erro = null, info = null
        )
    }

    fun onNome(v: String) = _state.update { it.copy(nome = v, nomeErro = null, erro = null) }
    fun onEmail(v: String) = _state.update { it.copy(email = v, emailErro = null, erro = null) }
    fun onSenha(v: String) = _state.update { it.copy(senha = v, senhaErro = null, erro = null) }
    fun onConfirmar(v: String) = _state.update { it.copy(confirmarSenha = v, confirmarErro = null, erro = null) }

    /** Valida o formulário (RNF09). Devolve true se estiver tudo certo. */
    private fun validar(): Boolean {
        val s = _state.value
        val nomeErro = if (!s.modoLogin && s.nome.isBlank()) "Informe seu nome" else null
        val emailErro = when {
            s.email.isBlank() -> "Informe seu e-mail"
            !Patterns.EMAIL_ADDRESS.matcher(s.email.trim()).matches() -> "E-mail inválido"
            else -> null
        }
        val senhaErro = when {
            s.senha.isBlank() -> "Informe sua senha"
            !s.modoLogin && s.senha.length < 6 -> "A senha deve ter ao menos 6 caracteres"
            else -> null
        }
        val confirmarErro = when {
            s.modoLogin -> null
            s.confirmarSenha.isBlank() -> "Confirme sua senha"
            s.confirmarSenha != s.senha -> "As senhas não conferem"
            else -> null
        }
        _state.update {
            it.copy(
                nomeErro = nomeErro,
                emailErro = emailErro,
                senhaErro = senhaErro,
                confirmarErro = confirmarErro
            )
        }
        return listOf(nomeErro, emailErro, senhaErro, confirmarErro).all { it == null }
    }

    fun enviar() {
        if (_state.value.loading || !validar()) return
        val s = _state.value

        viewModelScope.launch {
            _state.update { it.copy(loading = true, erro = null, info = null) }

            val resultado = apiCall {
                if (s.modoLogin) {
                    repo.signIn(s.email, s.senha)
                    true
                } else {
                    repo.signUp(s.nome, s.email, s.senha)
                }
            }

            resultado
                .onSuccess { sessaoIniciada ->
                    // Se a sessão iniciou, o SessionViewModel leva o usuário para a Home.
                    _state.update { atual ->
                        if (sessaoIniciada) {
                            atual.copy(loading = false, senha = "", confirmarSenha = "")
                        } else {
                            atual.copy(
                                loading = false,
                                modoLogin = true,
                                senha = "",
                                confirmarSenha = "",
                                info = "Conta criada! Confirme seu e-mail e depois faça login."
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, erro = e.friendlyMessage()) }
                }
        }
    }
}
