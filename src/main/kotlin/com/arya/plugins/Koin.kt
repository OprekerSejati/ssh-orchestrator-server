package com.arya.plugins

import com.arya.services.AppConfig
import com.arya.services.EncryptionService
import com.arya.services.HealthCheckWorker
import com.arya.services.JwtService
import com.arya.services.ServerService
import com.arya.services.SshService
import io.ktor.server.application.Application
import io.ktor.server.application.install
import org.jetbrains.exposed.sql.Database
import org.koin.core.logger.Level
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin

fun appModule() = module {
    single { AppConfig.fromEnvironment() }
    single { EncryptionService(get<AppConfig>().encryptionKeyBytes()) }
    single { JwtService(get()) }
    single {
        val cfg = get<AppConfig>()
        Database.connect(
            url = cfg.dbUrl,
            driver = "org.postgresql.Driver",
            user = cfg.dbUser,
            password = cfg.dbPassword,
        )
    }
    single { ServerService(get(), get()) }
    single { SshService(get()) }
    single { HealthCheckWorker(get(), get()) }
}

fun Application.configureKoin() {
    install(Koin) {
        logger(org.koin.core.logger.PrintLogger(Level.INFO))
        modules(appModule())
    }
}
