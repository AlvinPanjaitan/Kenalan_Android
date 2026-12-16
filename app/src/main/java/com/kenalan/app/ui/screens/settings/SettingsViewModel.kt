package com.kenalan.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.local.SettingsDataStore
import com.kenalan.app.data.repository.AuthRepository
import com.kenalan.app.data.repository.SocialRepository
import com.kenalan.app.domain.model.BlockedUser
import com.kenalan.app.domain.model.StampAudience
import com.kenalan.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsAccountUiState(
    val showPasswordDialog: Boolean = false,
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isChangingPassword: Boolean = false,
    val passwordError: String? = null,
    val showBlockedSheet: Boolean = false,
    val blockedUsers: List<BlockedUser> = emptyList(),
    val isLoadingBlocked: Boolean = false,
    val unblockingUserId: String? = null,
    val snackbarMessage: String? = null
)

class SettingsViewModel(
    private val userId: String,
    private val settingsDataStore: SettingsDataStore,
    private val authRepository: AuthRepository,
    private val socialRepository: SocialRepository
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsDataStore.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.LIGHT
    )

    val defaultStampAudience: StateFlow<StampAudience> = settingsDataStore.defaultStampAudience.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StampAudience.PUBLIC
    )

    private val _accountState = MutableStateFlow(SettingsAccountUiState())
    val accountState: StateFlow<SettingsAccountUiState> = _accountState.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsDataStore.setThemeMode(mode)
        }
    }

    fun setDefaultStampAudience(audience: StampAudience) {
        viewModelScope.launch {
            settingsDataStore.setDefaultStampAudience(audience)
        }
    }

    fun openPasswordDialog() {
        _accountState.update {
            it.copy(
                showPasswordDialog = true,
                currentPassword = "",
                newPassword = "",
                confirmPassword = "",
                passwordError = null
            )
        }
    }

    fun dismissPasswordDialog() {
        _accountState.update { it.copy(showPasswordDialog = false, passwordError = null) }
    }

    fun onCurrentPasswordChange(v: String) =
        _accountState.update { it.copy(currentPassword = v, passwordError = null) }

    fun onNewPasswordChange(v: String) =
        _accountState.update { it.copy(newPassword = v, passwordError = null) }

    fun onConfirmPasswordChange(v: String) =
        _accountState.update { it.copy(confirmPassword = v, passwordError = null) }

    fun submitPasswordChange() {
        val state = _accountState.value
        if (state.isChangingPassword) return
        if (state.newPassword.length < 8) {
            _accountState.update { it.copy(passwordError = "Password baru minimal 8 karakter.") }
            return
        }
        if (state.newPassword != state.confirmPassword) {
            _accountState.update { it.copy(passwordError = "Konfirmasi password tidak cocok.") }
            return
        }

        viewModelScope.launch {
            _accountState.update { it.copy(isChangingPassword = true, passwordError = null) }
            try {
                authRepository.changePassword(
                    currentPassword = state.currentPassword,
                    newPassword = state.newPassword
                )
                _accountState.update {
                    it.copy(
                        isChangingPassword = false,
                        showPasswordDialog = false,
                        snackbarMessage = "Password berhasil diperbarui."
                    )
                }
            } catch (e: Exception) {
                _accountState.update {
                    it.copy(
                        isChangingPassword = false,
                        passwordError = e.message ?: "Gagal memperbarui password."
                    )
                }
            }
        }
    }

    fun openBlockedUsersSheet() {
        _accountState.update { it.copy(showBlockedSheet = true, isLoadingBlocked = true) }
        viewModelScope.launch {
            try {
                val blocked = socialRepository.fetchBlockedUsers(userId)
                _accountState.update {
                    it.copy(blockedUsers = blocked, isLoadingBlocked = false)
                }
            } catch (e: Exception) {
                _accountState.update {
                    it.copy(
                        isLoadingBlocked = false,
                        snackbarMessage = e.message ?: "Gagal memuat daftar blokir."
                    )
                }
            }
        }
    }

    fun dismissBlockedUsersSheet() {
        _accountState.update { it.copy(showBlockedSheet = false) }
    }

    fun unblockUser(target: BlockedUser) {
        if (_accountState.value.unblockingUserId != null) return
        viewModelScope.launch {
            _accountState.update { it.copy(unblockingUserId = target.profile.id) }
            try {
                socialRepository.unblockUser(userId, target.profile.id)
                _accountState.update {
                    it.copy(
                        blockedUsers = it.blockedUsers.filterNot { b -> b.profile.id == target.profile.id },
                        unblockingUserId = null,
                        snackbarMessage = "Blokir ke @${target.profile.username} dibuka."
                    )
                }
            } catch (e: Exception) {
                _accountState.update {
                    it.copy(
                        unblockingUserId = null,
                        snackbarMessage = e.message ?: "Gagal membuka blokir."
                    )
                }
            }
        }
    }

    fun clearSnackbar() = _accountState.update { it.copy(snackbarMessage = null) }

    companion object {
        fun factory(
            userId: String,
            settingsDataStore: SettingsDataStore,
            authRepository: AuthRepository,
            socialRepository: SocialRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    userId = userId,
                    settingsDataStore = settingsDataStore,
                    authRepository = authRepository,
                    socialRepository = socialRepository
                ) as T
            }
        }
    }
}
