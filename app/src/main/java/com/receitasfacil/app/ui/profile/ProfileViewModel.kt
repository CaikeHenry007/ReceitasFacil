package com.receitasfacil.app.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receitasfacil.app.AppContainer
import com.receitasfacil.app.data.model.Usuario
import com.receitasfacil.app.data.repository.AuthRepository
import com.receitasfacil.app.data.repository.ProfileRepository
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

data class ProfileUiState(
    val usuario: Usuario? = null,
    val receitasPublicadas: Int = 0,
    val avaliacoesFeitas: Int = 0,
    val loading: Boolean = true,
    val erro: String? = null,
    val salvando: Boolean = false,
    val mensagem: String? = null
)

/** Tela 7 - Perfil. */
class ProfileViewModel(
    private val profile: ProfileRepository = AppContainer.profileRepository,
    private val auth: AuthRepository = AppContainer.authRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    fun carregar() {
        viewModelScope.launch {
            if (_state.value.usuario == null) _state.update { it.copy(loading = true, erro = null) }

            val resultado = apiCall {
                coroutineScope {
                    val usuario = async { profile.usuario() }
                    val receitas = async { profile.totalReceitasPublicadas() }
                    val avaliacoes = async { profile.totalAvaliacoesRealizadas() }
                    Triple(usuario.await(), receitas.await(), avaliacoes.await())
                }
            }

            resultado
                .onSuccess { (usuario, receitas, avaliacoes) ->
                    _state.update {
                        it.copy(
                            usuario = usuario,
                            receitasPublicadas = receitas,
                            avaliacoesFeitas = avaliacoes,
                            loading = false,
                            erro = null
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, erro = e.friendlyMessage()) }
                }
        }
    }

    fun salvarNome(nome: String) {
        val novo = nome.trim()
        if (novo.isEmpty()) return

        viewModelScope.launch {
            _state.update { it.copy(salvando = true) }
            apiCall { profile.atualizarNome(novo) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            salvando = false,
                            usuario = it.usuario?.copy(nome = novo),
                            mensagem = "Perfil atualizado!"
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(salvando = false, mensagem = e.friendlyMessage()) }
                }
        }
    }

    fun trocarFoto(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(salvando = true) }
            apiCall {
                val bytes = withContext(Dispatchers.IO) {
                    ImageUtils.comprimir(AppContainer.appContext, uri, maxSize = 512)
                }
                profile.atualizarFoto(bytes)
            }.onSuccess {
                _state.update { it.copy(salvando = false, mensagem = "Foto atualizada!") }
                carregar()
            }.onFailure { e ->
                _state.update { it.copy(salvando = false, mensagem = e.friendlyMessage()) }
            }
        }
    }

    /** Encerra a sessão; o SessionViewModel detecta e volta para a tela de autenticação. */
    fun sair() {
        viewModelScope.launch {
            apiCall { auth.signOut() }
                .onFailure { e -> _state.update { it.copy(mensagem = e.friendlyMessage()) } }
        }
    }

    fun mensagemExibida() = _state.update { it.copy(mensagem = null) }
}
