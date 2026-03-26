package com.arya.routes

import com.arya.models.ErrorResponse
import com.arya.models.LoginRequest
import com.arya.models.TokenResponse
import com.arya.services.AppConfig
import com.arya.services.JwtService
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import org.koin.ktor.ext.getKoin

fun Route.authRoutes() {
    post("/auth/login") {
        val koin = call.application.getKoin()
        val jwtService = koin.get<JwtService>()
        val config = koin.get<AppConfig>()
        val body = call.receive<LoginRequest>()
        if (body.username == config.adminUsername && body.password == config.adminPassword) {
            val (token, secs) = jwtService.createAccessToken(body.username)
            call.respond(TokenResponse(accessToken = token, expiresInSeconds = secs))
        } else {
            call.respond(HttpStatusCode.Unauthorized, ErrorResponse("Invalid credentials"))
        }
    }
}
