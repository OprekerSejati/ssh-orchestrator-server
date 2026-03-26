package com.arya.plugins

import com.arya.models.ErrorResponse
import com.arya.models.RootInfo
import com.arya.routes.authRoutes
import com.arya.routes.serverRoutes
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.authenticate
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing

fun Application.configureRouting() {
    install(StatusPages) {
        exception<IllegalArgumentException> { call, cause ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(cause.message ?: "Bad request"),
            )
        }
        exception<Throwable> { call, cause ->
            call.application.environment.log.error("Unhandled error", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(cause.message ?: "Internal error"),
            )
        }
    }

    routing {
        get("/") {
            call.respond(
                RootInfo(
                    service = "Centralized SSH Session Orchestrator",
                    version = "0.0.1",
                ),
            )
        }
        authRoutes()
        authenticate("jwt") {
            serverRoutes()
        }
    }
}
