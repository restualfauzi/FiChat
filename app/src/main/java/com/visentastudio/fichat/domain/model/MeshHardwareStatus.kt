package com.visentastudio.fichat.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class MeshHardwareStatus(
    val isBluetoothEnabled: Boolean = true,
    val isLocationEnabled: Boolean = true,
    val hasPermissions: Boolean = true
) {
    val needsAttention: Boolean get() = !isBluetoothEnabled || !isLocationEnabled || !hasPermissions
}
