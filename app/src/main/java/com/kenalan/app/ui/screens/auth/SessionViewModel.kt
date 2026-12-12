package com.kenalan.app.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.local.SettingsDataStore
import com.kenalan.app.data.repository.AuthRepository
import com.kenalan.app.domain.model.ThemeMode
import com.kenalan.app.domain.model.UserProfile
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionUiState {
    data object Loading : SessionUiState
    data object Unauthenticated : SessionUiState
    data class Authenticated(
        val userId: String,
        val email: String,
        val profile: UserProfile?
    ) : SessionUiState
}

class SessionViewModel(
    private val authRepository: AuthRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _sessionState = MutableStateFlow<SessionUiState>(SessionUiState.Loading)
    val sessionState: StateFlow<SessionUiState> = _sessionState.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = settingsDataStore.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.SYSTEM
    )

    init {
        observeSession()
    }

    private fun observeSession() {
        if (!authRepository.isConfigured) {
            _sessionState.value = SessionUiState.Unauthenticated
            return
        }

        viewModelScope.launch {
            authRepository.awaitInitialization()
            authRepository.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val user = status.session.user
                        val uid = user?.id
                        if (uid != null) {
                            val profile = runCatching { authRepository.fetchProfile(uid) }.getOrNull()
                            _sessionState.value = SessionUiState.Authenticated(
                                userId = uid,
                                email = user.email.orEmpty(),
                                profile = profile
                            )
                        } else {
                            _sessionState.value = SessionUiState.Unauthenticated
                        }
                    }

                    is SessionStatus.NotAuthenticated -> {
                        _sessionState.value = SessionUiState.Unauthenticated
                    }

                    SessionStatus.Initializing -> {
                        _sessionState.value = SessionUiState.Loading
                    }

                    is SessionStatus.RefreshFailure -> {
                        val uid = authRepository.currentUserId()
                        if (uid == null) {
                            _sessionState.value = SessionUiState.Unauthenticated
                        }
                    }
                }
            }
        }
    }

    fun refreshProfile() {
        val current = _sessionState.value as? SessionUiState.Authenticated ?: return
        viewModelScope.launch {
            val updated = runCatching { authRepository.fetchProfile(current.userId) }.getOrNull()
            if (updated != null) {
                _sessionState.value = current.copy(profile = updated)
            }
        }
    }

    fun updateProfileInSession(profile: UserProfile) {
        val current = _sessionState.value as? SessionUiState.Authenticated ?: return
        _sessionState.value = current.copy(profile = profile)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsDataStore.setThemeMode(mode)
        }
    }

    fun signOut(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { authRepository.signOut() }
            _sessionState.value = SessionUiState.Unauthenticated
            onComplete()
        }
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            settingsDataStore: SettingsDataStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SessionViewModel(authRepository, settingsDataStore) as T
            }
        }
    }
}
