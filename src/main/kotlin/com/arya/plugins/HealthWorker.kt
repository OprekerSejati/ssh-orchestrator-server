package com.arya.plugins

import com.arya.services.AppConfig
import com.arya.services.HealthCheckWorker
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.ktor.ext.getKoin

fun Application.configureHealthWorker() {
    val cfg = getKoin().get<AppConfig>()
    if (cfg.disableHealthWorker) return

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    monitor.subscribe(ApplicationStopped) {
        scope.cancel()
    }

    scope.launch {
        delay(5_000)
        while (isActive) {
            runCatching { getKoin().get<HealthCheckWorker>().runOnce() }
            delay(cfg.healthWorkerIntervalMs)
        }
    }
}
