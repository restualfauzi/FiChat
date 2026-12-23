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
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    val cloudUsers: StateFlow<List<MeshDevice>> = cloudRepository.getCloudUsersFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    val cloudMessages: StateFlow<List<MeshMessage>> = cloudRepository.getCloudMessagesFlow().stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    val showOnMapEnabled: StateFlow<Boolean> = repository.showOnMapEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = true
    )

    private val _userLocation = MutableStateFlow<GeoPoint?>(null)
    val userLocation: StateFlow<GeoPoint?> = _userLocation.asStateFlow()

    fun updateUserLocation(lat: Double, lng: Double) {
        _userLocation.value = GeoPoint(lat, lng)
        viewModelScope.launch {
            val user = repository.userProfileFlow.first()
            if (user.id.isNotBlank()) {
                cloudRepository.updateUserPresence(user.id, user.name, user.photoUrl, lat, lng)
            }
        }
    }

    fun setShowOnMapEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setShowOnMapEnabled(enabled)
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
