package com.arya.plugins

import io.ktor.server.application.Application

/**
 * PostgreSQL connection and schema creation are provided by Koin ([com.arya.plugins.appModule]):
 * a single [org.jetbrains.exposed.sql.Database] and [com.arya.services.ServerService] (which runs [SchemaUtils.create]).
 */
@Suppress("EmptyFunctionBlock")
fun Application.configureDatabases() {
}
