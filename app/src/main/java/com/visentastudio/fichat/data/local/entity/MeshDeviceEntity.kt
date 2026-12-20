package com.visentastudio.fichat.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.visentastudio.fichat.domain.model.MeshDevice

@Entity(tableName = "mesh_devices")
data class MeshDeviceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val rssi: Int,
    val distanceKm: Double,
    val latitude: Double?,
    val longitude: Double?,
    val isConnected: Boolean,
    val lastSeen: Long
) {
    fun toDomain(): MeshDevice {
        return MeshDevice(
            id = id,
            name = name,
            rssi = rssi,
            distanceKm = distanceKm,
            latitude = latitude,
            longitude = longitude,
            isConnected = isConnected,
            lastSeen = lastSeen
        )
    }

    companion object {
        fun fromDomain(device: MeshDevice): MeshDeviceEntity {
            return MeshDeviceEntity(
                id = device.id,
                name = device.name,
                rssi = device.rssi,
                distanceKm = device.distanceKm,
                latitude = device.latitude,
                longitude = device.longitude,
                isConnected = device.isConnected,
                lastSeen = device.lastSeen
            )
        }
    }
}
