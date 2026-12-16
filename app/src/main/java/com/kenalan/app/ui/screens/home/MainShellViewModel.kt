package com.kenalan.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainShellViewModel(
    private val userId: String,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _pendingPingCount = MutableStateFlow(0)
    val pendingPingCount: StateFlow<Int> = _pendingPingCount.asStateFlow()

    init {
        refreshPendingPingCount()
    }

    fun refreshPendingPingCount() {
        if (userId.isBlank()) return
        viewModelScope.launch {
            val count = runCatching {
                profileRepository.fetchPendingIncomingPingCount(userId)
            }.getOrDefault(0)
            _pendingPingCount.value = count
        }
    }

    fun updatePendingPingCount(count: Int) {
        _pendingPingCount.value = count.coerceAtLeast(0)
    }

    companion object {
        fun factory(
            userId: String,
            profileRepository: ProfileRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainShellViewModel(userId, profileRepository) as T
            }
        }
    }
}
