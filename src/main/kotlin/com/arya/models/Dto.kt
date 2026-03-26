package com.arya.models

import kotlinx.serialization.Serializable

@Serializable
data class ErrorResponse(
    val error: String,
)

@Serializable
data class RootInfo(
    val service: String,
    val version: String,
)

@Serializable
data class CreateIdResponse(
    val id: Int,
)

@Serializable
data class CreateServerRequest(
    val label: String,
    val ipAddress: String,
    val port: Int = 22,
    val username: String,
    val password: String? = null,
    val sshKeyPath: String? = null,
)

@Serializable
data class UpdateServerRequest(
    val label: String? = null,
    val ipAddress: String? = null,
    val port: Int? = null,
    val username: String? = null,
    val password: String? = null,
    val sshKeyPath: String? = null,
)

@Serializable
data class ServerResponse(
    val id: Int,
    val label: String,
    val ipAddress: String,
    val port: Int,
    val username: String,
    val sshKeyPath: String?,
    val status: ServerStatus,
)

@Serializable
data class LoginRequest(
    val username: String,
    val password: String,
)

@Serializable
data class TokenResponse(
    val accessToken: String,
    val tokenType: String = "Bearer",
    val expiresInSeconds: Long,
)

@Serializable
data class ExecuteCommandRequest(
    val command: String,
)

@Serializable
data class ExecuteCommandResponse(
    val output: String,
    val exitCode: Int,
)

@Serializable
data class HealthResponse(
    val serverId: Int,
    val status: ServerStatus,
    val uptime: String,
    val memory: String,
    val disk: String,
)
