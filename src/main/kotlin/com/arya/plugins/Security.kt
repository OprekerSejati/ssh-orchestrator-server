package com.arya.plugins

import com.arya.services.JwtService
import io.ktor.server.application.Application
import io.ktor.server.auth.authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import org.koin.ktor.ext.getKoin

fun Application.configureSecurity() {
    val jwtService = getKoin().get<JwtService>()
    authentication {
        jwt("jwt") {
            realm = "ssh-orchestrator"
            verifier(jwtService.verifier())
            validate { credential ->
                val sub: String? = credential.payload.subject
                if (sub != null) JWTPrincipal(credential.payload) else null
            }
        }
    }
}
