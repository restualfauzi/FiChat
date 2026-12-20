package com.visentastudio.fichat.domain.model

enum class MessageType {
    TEXT,
    SYSTEM,
    PRIVATE_ENCRYPTED,
    SOS_BEACON,
    AUDIO_VOICE_NOTE,
    IMAGE_FILE,
    FILE_ATTACHMENT,
    LOCATION,
    ROUTING_PING,
    CLOUD_PUBLIC,
    FRIEND_REQUEST,
    FRIEND_ACCEPT,
    WALKIE_TALKIE
}
