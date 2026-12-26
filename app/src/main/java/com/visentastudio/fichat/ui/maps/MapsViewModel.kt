package com.visentastudio.fichat.ui.maps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.visentastudio.fichat.data.repository.CloudRepository
import com.visentastudio.fichat.domain.model.MeshDevice
import com.visentastudio.fichat.domain.model.MeshMessage
import com.visentastudio.fichat.domain.model.MeshStatus
import com.visentastudio.fichat.domain.model.MessageType
import com.visentastudio.fichat.domain.repository.MeshRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint

class MapsViewModel(
    private val repository: MeshRepository,
    private val cloudRepository: CloudRepository
) : ViewModel() {

    val connectedDevices: StateFlow<List<MeshDevice>> = repository.connectedDevicesState
    val meshStatus: StateFlow<MeshStatus> = repository.meshStatusState

    val localMessages: StateFlow<List<MeshMessage>> = repository.messagesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val cloudUsers: StateFlow<List<MeshDevice>> = cloudRepository.getCloudUsersFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val cloudMessages: StateFlow<List<MeshMessage>> = cloudRepository.getCloudMessagesFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val showOnMapEnabled: StateFlow<Boolean> = repository.showOnMapEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val currentUserId: StateFlow<String> = repository.userProfileFlow
        .map { it.id }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ""
        )

    val currentAuthUid: StateFlow<String?> = cloudRepository.currentAuthUidFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    private val _userLocation = MutableStateFlow<GeoPoint?>(null)
    val userLocation: StateFlow<GeoPoint?> = _userLocation.asStateFlow()

    private val _pendingFocusPoint = MutableStateFlow<GeoPoint?>(null)
    val pendingFocusPoint: StateFlow<GeoPoint?> = _pendingFocusPoint.asStateFlow()

    fun focusOnCoordinate(lat: Double, lon: Double) {
        if (lat != 0.0 || lon != 0.0) {
            _pendingFocusPoint.value = GeoPoint(lat, lon)
        }
    }

    fun consumePendingFocusPoint() {
        _pendingFocusPoint.value = null
    }

    fun updateUserLocation(lat: Double, lng: Double) {
        _userLocation.value = GeoPoint(lat, lng)
        viewModelScope.launch {
            val isVisibleOnMap = repository.showOnMapEnabledFlow.first()
            val user = repository.userProfileFlow.first()
            if (user.id.isNotBlank()) {
                if (isVisibleOnMap) {
                    cloudRepository.updateUserPresence(
                        userId = user.id,
                        userName = user.name,
                        photoUrl = user.photoUrl,
                        latitude = lat,
                        longitude = lng,
                        showOnMap = true
                    )
                } else {
                    cloudRepository.updateUserPresence(
                        userId = user.id,
                        userName = user.name,
                        photoUrl = user.photoUrl,
                        latitude = null,
                        longitude = null,
                        showOnMap = false
                    )
                }
            }
        }
    }

    fun setShowOnMapEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setShowOnMapEnabled(enabled)
            val user = repository.userProfileFlow.first()
            val loc = _userLocation.value
            if (user.id.isNotBlank()) {
                if (enabled && loc != null) {
                    cloudRepository.updateUserPresence(
                        userId = user.id,
                        userName = user.name,
                        photoUrl = user.photoUrl,
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        showOnMap = true
                    )
                } else if (!enabled) {
                    cloudRepository.updateUserPresence(
                        userId = user.id,
                        userName = user.name,
                        photoUrl = user.photoUrl,
                        latitude = null,
                        longitude = null,
                        showOnMap = false
                    )
                }
            }
        }
    }

    fun shareCurrentLocation() {
        viewModelScope.launch {
            val loc = _userLocation.value
            if (loc != null) {
                repository.sendMessage(
                    content = "LAT:${loc.latitude}|LON:${loc.longitude}",
                    type = MessageType.LOCATION
                )
            } else {
                repository.sendLocationMessage(null)
            }
        }
    }

    fun sendSosBeacon(lat: Double, lon: Double, batteryPercent: Int?) {
        viewModelScope.launch {
            val battPart = if (batteryPercent != null && batteryPercent in 0..100) "|BATTERY:$batteryPercent" else ""
            repository.sendMessage(
                content = "SOS|LAT:$lat|LON:$lon$battPart",
                type = MessageType.SOS_BEACON,
                isCriticalSos = true
            )
        }
    }

    fun refreshDevices() {
        repository.startMeshService()
    }
}
