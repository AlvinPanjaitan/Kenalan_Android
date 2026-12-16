package com.kenalan.app.ui.screens.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.repository.ProfileRepository
import com.kenalan.app.data.repository.StampRepository
import com.kenalan.app.domain.model.LocationStamp
import com.kenalan.app.domain.model.UserProfile
import com.kenalan.app.util.TimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StampHistoryUiState(
    val owner: UserProfile? = null,
    val stamps: List<LocationStamp> = emptyList(),
    val isLoading: Boolean = true,
    val isPrivateBlocked: Boolean = false,
    val errorMessage: String? = null,
    val pendingDeleteStamp: LocationStamp? = null,
    val snackbarMessage: String? = null
) {
    val activeCount: Int
        get() = stamps.count { TimeUtils.isFresh(it.createdAt) }
}

class StampHistoryViewModel(
    private val targetUserId: String,
    private val currentUserId: String,
    private val profileRepository: ProfileRepository,
    private val stampRepository: StampRepository
) : ViewModel() {

    val isOwn: Boolean = targetUserId == currentUserId

    private val _uiState = MutableStateFlow(StampHistoryUiState())
    val uiState: StateFlow<StampHistoryUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null, isPrivateBlocked = false)
            }
            try {
                if (!isOwn) {
                    val owner = profileRepository.fetchProfile(targetUserId)
                    if (owner == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "Profil ini tidak ada atau sudah dihapus."
                            )
                        }
                        return@launch
                    }
                    if (!owner.stampHistoryPublic) {
                        _uiState.update {
                            it.copy(
                                owner = owner,
                                isLoading = false,
                                isPrivateBlocked = true
                            )
                        }
                        return@launch
                    }
                    _uiState.update { it.copy(owner = owner) }
                }

                val history = stampRepository.fetchStampHistory(targetUserId)
                _uiState.update {
                    it.copy(
                        stamps = history,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal memuat history stamp."
                    )
                }
            }
        }
    }

    fun requestDelete(stamp: LocationStamp?) {
        _uiState.update { it.copy(pendingDeleteStamp = stamp) }
    }

    fun confirmDelete() {
        val target = _uiState.value.pendingDeleteStamp ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(pendingDeleteStamp = null) }
            try {
                stampRepository.deleteStamp(target.id, currentUserId)
                _uiState.update {
                    it.copy(
                        stamps = it.stamps.filterNot { s -> s.id == target.id },
                        snackbarMessage = "Stamp berhasil dihapus."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(snackbarMessage = e.message ?: "Gagal menghapus stamp.")
                }
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    companion object {
        fun factory(
            targetUserId: String,
            currentUserId: String,
            profileRepository: ProfileRepository,
            stampRepository: StampRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StampHistoryViewModel(
                    targetUserId = targetUserId,
                    currentUserId = currentUserId,
                    profileRepository = profileRepository,
                    stampRepository = stampRepository
                ) as T
            }
        }
    }
}
