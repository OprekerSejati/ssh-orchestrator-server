package com.arya.services

data class SshCredentials(
    val host: String,
    val port: Int,
    val username: String,
    val password: String?,
    val privateKeyPath: String?,
)
