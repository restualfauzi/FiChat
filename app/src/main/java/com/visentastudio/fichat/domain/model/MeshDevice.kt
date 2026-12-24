package com.visentastudio.fichat.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class MeshDevice(
    val id: String,
    val name: String,
    val rssi: Int = -60,
    val distanceKm: Double = 0.5,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val isConnected: Boolean = true,
    val lastSeen: Long = System.currentTimeMillis(),
    val isMesh: Boolean = true,
    val isCloud: Boolean = false,
    val photoUrl: String? = null,
    val isLocationHidden: Boolean = false
)
