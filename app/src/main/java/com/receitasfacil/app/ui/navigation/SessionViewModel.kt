package com.receitasfacil.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receitasfacil.app.AppContainer
import com.receitasfacil.app.data.repository.AuthRepository
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class SessionState { Loading, LoggedIn, LoggedOut }

/** Observa a sessão do Supabase Auth e informa ao app se há usuário logado. */
class SessionViewModel(
    private val repo: AuthRepository = AppContainer.authRepository
) : ViewModel() {

    val state: StateFlow<SessionState> = repo.sessionStatus
        .map { status ->
            when (status) {
                is SessionStatus.Authenticated -> SessionState.LoggedIn
                is SessionStatus.NotAuthenticated -> SessionState.LoggedOut
                is SessionStatus.Initializing -> SessionState.Loading
                // falha de refresh (ex.: sem internet): mantém quem já tinha sessão salva
                else -> if (repo.currentUserId() != null) SessionState.LoggedIn else SessionState.LoggedOut
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)
}
