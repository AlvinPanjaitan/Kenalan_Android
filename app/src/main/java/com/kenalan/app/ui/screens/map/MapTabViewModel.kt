package com.kenalan.app.ui.screens.map

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.local.SettingsDataStore
import com.kenalan.app.data.repository.LocationContextRepository
import com.kenalan.app.data.repository.StampRepository
import com.kenalan.app.domain.model.LocationStamp
import com.kenalan.app.domain.model.PlaceNameInfo
import com.kenalan.app.domain.model.StampAudience
import com.kenalan.app.domain.model.WeatherInfo
import com.kenalan.app.util.DeviceLocationHelper
import com.kenalan.app.util.GeoPointData
import com.kenalan.app.util.GeoUtils
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MapTabUiState(
    val stamps: List<LocationStamp> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val userCoords: GeoPointData? = null,
    val isLocating: Boolean = false,
    val locationError: String? = null,
    val weather: WeatherInfo? = null,
    val areaInfo: PlaceNameInfo? = null,
    val isLoadingContext: Boolean = false,
    val isMapExpanded: Boolean = false,
    val inspectedStamp: LocationStamp? = null,
    val isCreateSheetOpen: Boolean = false,
    val draftMessage: String = "",
    val draftLocationLabel: String = "",
    val draftImageUrl: String? = null,
    val draftAudience: StampAudience = StampAudience.PUBLIC,
    val isResolvingPlace: Boolean = false,
    val isUploadingPhoto: Boolean = false,
    val isSubmittingStamp: Boolean = false,
    val pingTarget: LocationStamp? = null,
    val pingMessage: String = "",
    val isSendingPing: Boolean = false,
    val pendingDeleteStamp: LocationStamp? = null,
    val snackbarMessage: String? = null
) {
    fun peopleNearbyCount(currentUserId: String): Int {
        return stamps.map { it.userId }.filter { it != currentUserId }.toSet().size
    }
}

class MapTabViewModel(
    private val userId: String,
    private val stampRepository: StampRepository,
    private val locationContextRepository: LocationContextRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapTabUiState())
    val uiState: StateFlow<MapTabUiState> = _uiState.asStateFlow()

    init {
        loadFeed()
        loadLocationContext(GeoUtils.CAMPUS_CENTER)
    }

    fun loadFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.stamps.isEmpty(), errorMessage = null) }
            try {
                val recent = stampRepository.fetchRecentStamps()
                _uiState.update {
                    it.copy(
                        stamps = recent,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal memuat Location Stamps."
                    )
                }
            }
        }
    }

    fun loadLocationContext(point: GeoPointData) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingContext = true) }
            val weatherDeferred = async {
                runCatching { locationContextRepository.fetchWeather(point.lat, point.lng) }.getOrNull()
            }
            val placeDeferred = async {
                runCatching { locationContextRepository.reverseGeocode(point.lat, point.lng) }.getOrNull()
            }
            val weather = weatherDeferred.await()
            val place = placeDeferred.await()
            _uiState.update {
                it.copy(
                    weather = weather ?: it.weather,
                    areaInfo = place ?: it.areaInfo,
                    isLoadingContext = false
                )
            }
        }
    }

    fun fetchDeviceLocation(context: Context, alsoFillDraftLocation: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLocating = true,
                    locationError = null,
                    isResolvingPlace = alsoFillDraftLocation
                )
            }
            val coords = DeviceLocationHelper.getCurrentLocation(context)
            if (coords == null) {
                _uiState.update {
                    it.copy(
                        isLocating = false,
                        isResolvingPlace = false,
                        locationError = "Gagal mendapatkan lokasi GPS. Pastikan layanan lokasi aktif."
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    userCoords = coords,
                    isLocating = false,
                    locationError = null
                )
            }

            loadLocationContext(coords)

            if (alsoFillDraftLocation) {
                val place = runCatching {
                    locationContextRepository.reverseGeocode(coords.lat, coords.lng)
                }.getOrNull()
                _uiState.update {
                    it.copy(
                        isResolvingPlace = false,
                        draftLocationLabel = place?.shortLabel ?: it.draftLocationLabel,
                        snackbarMessage = if (place != null) {
                            "Lokasi terisi otomatis: ${place.shortLabel}"
                        } else {
                            "GPS aktif, tapi nama jalan tidak ditemukan."
                        }
                    )
                }
            }
        }
    }

    fun onLocationPermissionDenied() {
        _uiState.update {
            it.copy(
                isLocating = false,
                isResolvingPlace = false,
                locationError = "Izin lokasi ditolak. Aktifkan izin lokasi di pengaturan perangkat."
            )
        }
    }

    fun setMapExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isMapExpanded = expanded) }
    }

    fun inspectStampLocation(stamp: LocationStamp?) {
        _uiState.update { it.copy(inspectedStamp = stamp) }
    }

    fun openCreateSheet() {
        viewModelScope.launch {
            val savedAudience = settingsDataStore.defaultStampAudience.first()
            _uiState.update {
                it.copy(
                    isCreateSheetOpen = true,
                    draftMessage = "",
                    draftLocationLabel = "",
                    draftImageUrl = null,
                    draftAudience = savedAudience
                )
            }
        }
    }

    fun dismissCreateSheet() {
        _uiState.update { it.copy(isCreateSheetOpen = false) }
    }

    fun onDraftMessageChange(value: String) {
        _uiState.update { it.copy(draftMessage = value) }
    }

    fun onDraftLocationLabelChange(value: String) {
        _uiState.update { it.copy(draftLocationLabel = value) }
    }

    fun onDraftAudienceChange(audience: StampAudience) {
        _uiState.update { it.copy(draftAudience = audience) }
    }

    fun uploadDraftPhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingPhoto = true) }
            try {
                val (url, sizeKb) = stampRepository.uploadImageToBucket(
                    context = context,
                    bucket = "stamp",
                    imageUri = uri,
                    userId = userId
                )
                _uiState.update {
                    it.copy(
                        draftImageUrl = url,
                        isUploadingPhoto = false,
                        snackbarMessage = "Foto stamp siap ($sizeKb KB, WebP)"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUploadingPhoto = false,
                        snackbarMessage = e.message ?: "Gagal mengunggah foto."
                    )
                }
            }
        }
    }

    fun removeDraftPhoto() {
        _uiState.update { it.copy(draftImageUrl = null) }
    }

    fun submitStamp() {
        val state = _uiState.value
        if (state.draftMessage.trim().length < 4 || state.isSubmittingStamp || state.isUploadingPhoto) {
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingStamp = true) }
            try {
                val created = stampRepository.createStamp(
                    userId = userId,
                    message = state.draftMessage.trim(),
                    locationLabel = state.draftLocationLabel.trim(),
                    imageUrl = state.draftImageUrl,
                    audience = state.draftAudience,
                    lat = state.userCoords?.lat,
                    lng = state.userCoords?.lng
                )
                settingsDataStore.setDefaultStampAudience(state.draftAudience)
                _uiState.update {
                    it.copy(
                        stamps = listOf(created) + it.stamps,
                        isSubmittingStamp = false,
                        isCreateSheetOpen = false,
                        snackbarMessage = if (state.draftAudience == StampAudience.MUTUAL) {
                            "Stamp tayang buat mutual kamu! Aktif 24 jam."
                        } else {
                            "Stamp kamu tayang! Aktif selama 24 jam."
                        }
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmittingStamp = false,
                        snackbarMessage = e.message ?: "Gagal membuat stamp."
                    )
                }
            }
        }
    }

    fun requestDeleteStamp(stamp: LocationStamp?) {
        _uiState.update { it.copy(pendingDeleteStamp = stamp) }
    }

    fun confirmDeleteStamp() {
        val target = _uiState.value.pendingDeleteStamp ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(pendingDeleteStamp = null) }
            try {
                stampRepository.deleteStamp(target.id, userId)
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

    fun openPingDialog(stamp: LocationStamp) {
        _uiState.update {
            it.copy(
                pingTarget = stamp,
                pingMessage = "Halo! Aku lihat stamp kamu, kayaknya kita lagi deketan."
            )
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
                    senderId = userId,
                    receiverId = target.userId,
                    message = message
                )
                _uiState.update {
                    it.copy(
                        isSendingPing = false,
                        pingTarget = null,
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
            userId: String,
            stampRepository: StampRepository,
            locationContextRepository: LocationContextRepository,
            settingsDataStore: SettingsDataStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MapTabViewModel(
                    userId = userId,
                    stampRepository = stampRepository,
                    locationContextRepository = locationContextRepository,
                    settingsDataStore = settingsDataStore
                ) as T
            }
        }
    }
}
