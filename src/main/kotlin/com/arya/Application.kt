package com.arya

import com.arya.config.RuntimeEnv
import com.arya.plugins.configureDatabases
import com.arya.plugins.configureHealthWorker
import com.arya.plugins.configureKoin
import com.arya.plugins.configureRouting
import com.arya.plugins.configureSecurity
import com.arya.plugins.configureSerialization
import io.ktor.server.application.Application
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty

fun main() {
    RuntimeEnv.bootstrap()
    embeddedServer(Netty, port = 8080, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    configureSerialization()
    configureKoin()
    configureDatabases()
    configureSecurity()
    configureRouting()
    configureHealthWorker()
}
