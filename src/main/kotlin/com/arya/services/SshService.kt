package com.arya.services

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.sshd.client.SshClient
import org.apache.sshd.client.channel.ClientChannelEvent
import org.apache.sshd.client.session.ClientSession
import org.apache.sshd.client.channel.ChannelExec
import org.apache.sshd.common.keyprovider.FileKeyPairProvider
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Paths
import java.util.EnumSet
import java.util.concurrent.TimeUnit
import org.apache.sshd.client.keyverifier.AcceptAllServerKeyVerifier

class SshService(
    private val serverService: ServerService,
) {
    suspend fun executeOnServer(serverId: Int, command: String): ExecuteResult {
        val creds = serverService.getSshCredentials(serverId)
            ?: throw IllegalArgumentException("Server not found: $serverId")
        validateCredentials(creds)
        return withContext(Dispatchers.IO) {
            execute(creds, command)
        }
    }

    suspend fun collectHealth(serverId: Int): Triple<String, String, String> {
        val uptime = executeOnServer(serverId, "uptime").output.trim()
        val memory = executeOnServer(serverId, "free -m").output.trim()
        val disk = executeOnServer(serverId, "df -h").output.trim()
        return Triple(uptime, memory, disk)
    }

    private fun validateCredentials(creds: SshCredentials) {
        require(creds.password != null || creds.privateKeyPath != null) {
            "Server has no password or SSH key path configured"
        }
    }

    private fun execute(creds: SshCredentials, command: String): ExecuteResult {
        val client = SshClient.setUpDefaultClient()
        client.serverKeyVerifier = AcceptAllServerKeyVerifier.INSTANCE
        client.start()
        try {
            val session = client.connect(creds.username, creds.host, creds.port)
                .verify(CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
                .session
            try {
                authenticate(session, creds)
                session.auth().verify(AUTH_TIMEOUT_SEC, TimeUnit.SECONDS)
                return runExec(session, command)
            } finally {
                session.close()
            }
        } finally {
            client.stop()
        }
    }

    private fun authenticate(session: ClientSession, creds: SshCredentials) {
        when {
            creds.privateKeyPath != null -> {
                val path = Paths.get(creds.privateKeyPath)
                val provider = FileKeyPairProvider(path)
                val keys = provider.loadKeys(session)
                val first = keys.firstOrNull()
                    ?: throw IllegalStateException("No key pair loaded from ${creds.privateKeyPath}")
                session.addPublicKeyIdentity(first)
            }
            creds.password != null -> session.addPasswordIdentity(creds.password)
            else -> throw IllegalStateException("No SSH credential")
        }
    }

    private fun runExec(session: ClientSession, command: String): ExecuteResult {
        val channel = session.createExecChannel(command) as ChannelExec
        val out = ByteArrayOutputStream()
        val err = ByteArrayOutputStream()
        channel.setOut(out)
        channel.setErr(err)
        channel.open().verify(CHANNEL_TIMEOUT_SEC, TimeUnit.SECONDS)
        channel.waitFor(EnumSet.of(ClientChannelEvent.CLOSED), CHANNEL_WAIT_MS)
        val exit = channel.exitStatus ?: -1
        channel.close()
        val combined = buildString {
            append(out.toString(StandardCharsets.UTF_8))
            val e = err.toString(StandardCharsets.UTF_8)
            if (e.isNotBlank()) {
                if (isNotEmpty()) append('\n')
                append(e)
            }
        }
        return ExecuteResult(output = combined, exitCode = exit)
    }

    data class ExecuteResult(
        val output: String,
        val exitCode: Int,
    )

    companion object {
        private const val CONNECT_TIMEOUT_SEC = 30L
        private const val AUTH_TIMEOUT_SEC = 30L
        private const val CHANNEL_TIMEOUT_SEC = 30L
        private const val CHANNEL_WAIT_MS = 120_000L
    }
}
