package com.kenalan.app.ui.screens.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.repository.ProfileRepository
import com.kenalan.app.data.repository.SocialRepository
import com.kenalan.app.data.repository.StampRepository
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ExploreFilter {
    data object All : ExploreFilter
    data class ByStatus(val code: ColorCode) : ExploreFilter
    data class ByFaculty(val faculty: String) : ExploreFilter
}

data class ExploreUiState(
    val people: List<UserProfile> = emptyList(),
    val filter: ExploreFilter = ExploreFilter.All,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isEnablingDiscovery: Boolean = false,
    val pingTarget: UserProfile? = null,
    val pingMessage: String = "",
    val isSendingPing: Boolean = false,
    val snackbarMessage: String? = null
) {
    val availableStatuses: List<ColorCode>
        get() {
            val present = people.map { it.colorCode }.toSet()
            return ColorCode.entries.filter { it in present }
        }

    val availableFaculties: List<String>
        get() = people.map { it.faculty.trim() }.filter { it.isNotEmpty() }.distinct().sorted()

    val filteredPeople: List<UserProfile>
        get() = when (val f = filter) {
            ExploreFilter.All -> people
            is ExploreFilter.ByStatus -> people.filter { it.colorCode == f.code }
            is ExploreFilter.ByFaculty -> people.filter { it.faculty.equals(f.faculty, ignoreCase = true) }
        }
}

class ExploreViewModel(
    private val currentUserId: String,
    private val socialRepository: SocialRepository,
    private val profileRepository: ProfileRepository,
    private val stampRepository: StampRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.people.isEmpty(), errorMessage = null) }
            try {
                val recommended = socialRepository.fetchRecommendedProfiles(currentUserId)
                _uiState.update {
                    it.copy(
                        people = recommended,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal memuat rekomendasi."
                    )
                }
            }
        }
    }

    fun setFilter(filter: ExploreFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun enableDiscovery(onProfileUpdated: (UserProfile) -> Unit) {
        if (_uiState.value.isEnablingDiscovery) return
        viewModelScope.launch {
            _uiState.update { it.copy(isEnablingDiscovery = true) }
            try {
                val updated = profileRepository.setDiscoverable(currentUserId, true)
                onProfileUpdated(updated)
                _uiState.update {
                    it.copy(
                        isEnablingDiscovery = false,
                        snackbarMessage = "Sekarang kamu muncul di rekomendasi orang lain."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isEnablingDiscovery = false,
                        snackbarMessage = e.message ?: "Gagal mengaktifkan rekomendasi."
                    )
                }
            }
        }
    }

    fun openPingDialog(person: UserProfile) {
        viewModelScope.launch {
            val alreadyPending = runCatching {
                socialRepository.hasPendingPing(currentUserId, person.id)
            }.getOrDefault(false)

            if (alreadyPending) {
                _uiState.update {
                    it.copy(snackbarMessage = "Kamu sudah pernah mengirim PING ke ${person.firstName}, tunggu balasannya ya.")
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    pingTarget = person,
                    pingMessage = "Halo ${person.firstName}! Kayaknya kita bisa nyambung, kenalan yuk."
                )
            }
        }
    }

    fun dismissPingDialog() {
        _uiState.update { it.copy(pingTarget = null) }
    }

    fun onPingMessageChange(value: String) {
        if (value.length <= 220) {
            _uiState.update { it.copy(pingMessage = value) }
        }
    }

    fun submitPing() {
        val state = _uiState.value
        val target = state.pingTarget ?: return
        val message = state.pingMessage.trim()
        if (message.isEmpty() || state.isSendingPing) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingPing = true) }
            try {
                stampRepository.sendPing(
                    senderId = currentUserId,
                    receiverId = target.id,
                    message = message
                )
                _uiState.update {
                    it.copy(
                        people = it.people.filterNot { p -> p.id == target.id },
                        pingTarget = null,
                        isSendingPing = false,
                        snackbarMessage = "PING terkirim! Cek tab Mutualan buat balasannya."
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

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    companion object {
        fun factory(
            currentUserId: String,
            socialRepository: SocialRepository,
            profileRepository: ProfileRepository,
            stampRepository: StampRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ExploreViewModel(
                    currentUserId = currentUserId,
                    socialRepository = socialRepository,
                    profileRepository = profileRepository,
                    stampRepository = stampRepository
                ) as T
            }
        }
    }
}
