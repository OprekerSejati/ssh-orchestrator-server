package com.arya.services

import com.arya.models.ServerStatus
import org.slf4j.LoggerFactory

class HealthCheckWorker(
    private val serverService: ServerService,
    private val sshService: SshService,
) {
    private val log = LoggerFactory.getLogger(HealthCheckWorker::class.java)

    suspend fun runOnce() {
        val ids = serverService.listIds()
        for (id in ids) {
            runCatching {
                sshService.executeOnServer(id, "echo ok")
                serverService.updateStatus(id, ServerStatus.ONLINE)
            }.onFailure { e ->
                log.debug("Health check failed for server {}: {}", id, e.message)
                serverService.updateStatus(id, ServerStatus.OFFLINE)
            }
        }
    }
}
