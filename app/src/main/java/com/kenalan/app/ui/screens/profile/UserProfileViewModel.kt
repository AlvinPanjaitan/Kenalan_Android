package com.kenalan.app.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.repository.ProfileRepository
import com.kenalan.app.data.repository.SocialRepository
import com.kenalan.app.data.repository.StampRepository
import com.kenalan.app.domain.model.UserProfile
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UserProfileUiState(
    val profile: UserProfile? = null,
    val mutualCount: Int = 0,
    val isMutual: Boolean = false,
    val hasPendingPing: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val showPingDialog: Boolean = false,
    val pingMessage: String = "",
    val isSendingPing: Boolean = false,
    val showReportDialog: Boolean = false,
    val reportReason: String = "",
    val isReporting: Boolean = false,
    val showRemoveMutualDialog: Boolean = false,
    val showBlockDialog: Boolean = false,
    val isModerating: Boolean = false,
    val snackbarMessage: String? = null
)

class UserProfileViewModel(
    private val targetUserId: String,
    private val currentUserId: String,
    private val profileRepository: ProfileRepository,
    private val socialRepository: SocialRepository,
    private val stampRepository: StampRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UserProfileUiState())
    val uiState: StateFlow<UserProfileUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.profile == null, errorMessage = null) }
            try {
                val profile = profileRepository.fetchProfile(targetUserId)
                if (profile == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Profil ini tidak ada atau sudah dihapus."
                        )
                    }
                    return@launch
                }

                val countDef = async {
                    runCatching { profileRepository.fetchMutualCount(profile.id) }.getOrDefault(0)
                }
                val mutualDef = async {
                    runCatching { socialRepository.isMutualWith(currentUserId, profile.id) }.getOrDefault(false)
                }
                val pendingDef = async {
                    runCatching { socialRepository.hasPendingPing(currentUserId, profile.id) }.getOrDefault(false)
                }

                _uiState.update {
                    it.copy(
                        profile = profile,
                        mutualCount = countDef.await(),
                        isMutual = mutualDef.await(),
                        hasPendingPing = pendingDef.await(),
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal memuat profil."
                    )
                }
            }
        }
    }

    fun openPingDialog() {
        val name = _uiState.value.profile?.firstName ?: "kamu"
        _uiState.update {
            it.copy(
                showPingDialog = true,
                pingMessage = "Halo $name! Kenalan yuk."
            )
        }
    }

    fun dismissPingDialog() = _uiState.update { it.copy(showPingDialog = false) }
    fun onPingMessageChange(v: String) {
        if (v.length <= 220) _uiState.update { it.copy(pingMessage = v) }
    }

    fun submitPing() {
        val state = _uiState.value
        val message = state.pingMessage.trim()
        if (message.isEmpty() || state.isSendingPing) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingPing = true) }
            try {
                stampRepository.sendPing(
                    senderId = currentUserId,
                    receiverId = targetUserId,
                    message = message
                )
                _uiState.update {
                    it.copy(
                        isSendingPing = false,
                        showPingDialog = false,
                        hasPendingPing = true,
                        snackbarMessage = "PING terkirim! Tunggu balasannya di tab Mutualan."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSendingPing = false,
                        snackbarMessage = e.message ?: "Gagal mengirim PING."
                    )
                }
            }
        }
    }

    fun setReportDialogVisible(visible: Boolean) {
        _uiState.update {
            it.copy(
                showReportDialog = visible,
                reportReason = if (visible) "" else it.reportReason
            )
        }
    }

    fun onReportReasonChange(value: String) {
        if (value.length <= 1000) _uiState.update { it.copy(reportReason = value) }
    }

    fun submitReport() {
        val state = _uiState.value
        val reason = state.reportReason.trim()
        if (reason.isEmpty() || state.isReporting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isReporting = true) }
            try {
                socialRepository.reportUser(
                    reporterId = currentUserId,
                    reportedId = targetUserId,
                    reason = reason
                )
                _uiState.update {
                    it.copy(
                        isReporting = false,
                        showReportDialog = false,
                        snackbarMessage = "Laporan berhasil dikirim. Terima kasih."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isReporting = false,
                        snackbarMessage = e.message ?: "Gagal mengirim laporan."
                    )
                }
            }
        }
    }

    fun setRemoveMutualDialogVisible(visible: Boolean) =
        _uiState.update { it.copy(showRemoveMutualDialog = visible) }

    fun confirmRemoveMutual() {
        if (_uiState.value.isModerating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isModerating = true, showRemoveMutualDialog = false) }
            try {
                socialRepository.removeMutual(currentUserId, targetUserId)
                _uiState.update {
                    it.copy(
                        isModerating = false,
                        isMutual = false,
                        mutualCount = (it.mutualCount - 1).coerceAtLeast(0),
                        snackbarMessage = "Koneksi mutualan diputuskan."
                    )
                }
                load()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isModerating = false,
                        snackbarMessage = e.message ?: "Gagal memutuskan mutual."
                    )
                }
            }
        }
    }

    fun setBlockDialogVisible(visible: Boolean) =
        _uiState.update { it.copy(showBlockDialog = visible) }

    fun confirmBlock(onBlocked: () -> Unit) {
        if (_uiState.value.isModerating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isModerating = true, showBlockDialog = false) }
            try {
                socialRepository.blockUser(targetUserId)
                _uiState.update { it.copy(isModerating = false) }
                onBlocked()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isModerating = false,
                        snackbarMessage = e.message ?: "Gagal memblokir pengguna."
                    )
                }
            }
        }
    }

    fun clearSnackbar() = _uiState.update { it.copy(snackbarMessage = null) }

    companion object {
        fun factory(
            targetUserId: String,
            currentUserId: String,
            profileRepository: ProfileRepository,
            socialRepository: SocialRepository,
            stampRepository: StampRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return UserProfileViewModel(
                    targetUserId = targetUserId,
                    currentUserId = currentUserId,
                    profileRepository = profileRepository,
                    socialRepository = socialRepository,
                    stampRepository = stampRepository
                ) as T
            }
        }
    }
}
