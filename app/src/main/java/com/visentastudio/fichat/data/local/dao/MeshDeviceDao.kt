package com.visentastudio.fichat.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.visentastudio.fichat.data.local.entity.MeshDeviceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MeshDeviceDao {
    @Query("SELECT * FROM mesh_devices WHERE isConnected = 1")
    fun getConnectedDevices(): Flow<List<MeshDeviceEntity>>

    @Query("SELECT * FROM mesh_devices")
    fun getAllDevices(): Flow<List<MeshDeviceEntity>>

    @Query("SELECT * FROM mesh_devices WHERE id = :deviceId LIMIT 1")
    suspend fun getMeshDeviceById(deviceId: String): MeshDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateDevice(device: MeshDeviceEntity)

    @Query("DELETE FROM mesh_devices WHERE id = :deviceId")
    suspend fun deleteDevice(deviceId: String)

    @Query("DELETE FROM mesh_devices")
    suspend fun clearAll()
}
