package com.arya.models

import kotlinx.serialization.Serializable

@Serializable
enum class ServerStatus {
    ONLINE,
    OFFLINE,
    UNKNOWN,
}
