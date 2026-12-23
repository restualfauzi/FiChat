package com.visentastudio.fichat.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class MeshTransferProgress(
    val progress: Float,
    val transport: String,
    val isSending: Boolean
)
