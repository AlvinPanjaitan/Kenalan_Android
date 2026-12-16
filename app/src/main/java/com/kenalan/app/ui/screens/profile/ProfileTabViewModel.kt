package com.kenalan.app.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.repository.ProfileRepository
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.UserProfile
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileTabUiState(
    val profile: UserProfile? = null,
    val mutualCount: Int = 0,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isStatusSheetOpen: Boolean = false,
    val isSavingColor: Boolean = false,
    val isTogglingDiscovery: Boolean = false,
    val isTogglingHistory: Boolean = false,
    val snackbarMessage: String? = null
)

class ProfileTabViewModel(
    private val userId: String,
    private val profileRepository: ProfileRepository,
    initialProfile: UserProfile? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileTabUiState(
            profile = initialProfile,
            isLoading = initialProfile == null
        )
    )
    val uiState: StateFlow<ProfileTabUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        if (userId.isBlank()) {
            _uiState.update {
                it.copy(isLoading = false, errorMessage = "Profil tidak ditemukan.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.profile == null, errorMessage = null) }
            try {
                val profileDeferred = async { profileRepository.fetchProfile(userId) }
                val mutualsDeferred = async {
                    runCatching { profileRepository.fetchMutualCount(userId) }.getOrDefault(0)
                }

                val loaded = profileDeferred.await()
                val mutuals = mutualsDeferred.await()

                if (loaded == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Profil tidak ditemukan di database."
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            profile = loaded,
                            mutualCount = mutuals,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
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

    fun openStatusSheet() {
        _uiState.update { it.copy(isStatusSheetOpen = true) }
    }

    fun dismissStatusSheet() {
        _uiState.update { it.copy(isStatusSheetOpen = false) }
    }

    fun saveColorCode(newCode: ColorCode, onUpdated: (UserProfile) -> Unit) {
        val current = _uiState.value.profile ?: return
        if (current.colorCode == newCode) {
            _uiState.update { it.copy(isStatusSheetOpen = false) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingColor = true) }
            try {
                val updated = profileRepository.updateColorCode(current.id, newCode)
                onUpdated(updated)
                _uiState.update {
                    it.copy(
                        profile = updated,
                        isSavingColor = false,
                        isStatusSheetOpen = false,
                        snackbarMessage = "Status kamu sekarang ${newCode.title} ${newCode.emoji}"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSavingColor = false,
                        snackbarMessage = e.message ?: "Gagal menyimpan status."
                    )
                }
            }
        }
    }

    fun toggleDiscoverable(onUpdated: (UserProfile) -> Unit) {
        val current = _uiState.value.profile ?: return
        if (_uiState.value.isTogglingDiscovery) return
        val next = !current.isDiscoverable

        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingDiscovery = true) }
            try {
                val updated = profileRepository.setDiscoverable(current.id, next)
                onUpdated(updated)
                _uiState.update {
                    it.copy(
                        profile = updated,
                        isTogglingDiscovery = false,
                        snackbarMessage = if (next) {
                            "Kamu sekarang muncul di rekomendasi Explore."
                        } else {
                            "Kamu disembunyikan dari rekomendasi Explore."
                        }
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isTogglingDiscovery = false,
                        snackbarMessage = e.message ?: "Gagal mengubah pengaturan rekomendasi."
                    )
                }
            }
        }
    }

    fun toggleStampHistoryPublic(onUpdated: (UserProfile) -> Unit) {
        val current = _uiState.value.profile ?: return
        if (_uiState.value.isTogglingHistory) return
        val next = !current.stampHistoryPublic

        viewModelScope.launch {
            _uiState.update { it.copy(isTogglingHistory = true) }
            try {
                val updated = profileRepository.setStampHistoryPublic(current.id, next)
                onUpdated(updated)
                _uiState.update {
                    it.copy(
                        profile = updated,
                        isTogglingHistory = false,
                        snackbarMessage = if (next) {
                            "History stamp kamu sekarang publik."
                        } else {
                            "History stamp kamu kembali privat."
                        }
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isTogglingHistory = false,
                        snackbarMessage = e.message ?: "Gagal mengubah privasi history."
                    )
                }
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun syncProfile(profile: UserProfile?) {
        if (profile != null && profile != _uiState.value.profile) {
            _uiState.update { it.copy(profile = profile, isLoading = false) }
        }
    }

    companion object {
        fun factory(
            userId: String,
            profileRepository: ProfileRepository,
            initialProfile: UserProfile? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProfileTabViewModel(userId, profileRepository, initialProfile) as T
            }
        }
    }
}
