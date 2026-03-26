package com.arya.services

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.interfaces.JWTVerifier
import java.util.Date

class JwtService(private val config: AppConfig) {
    private val algorithm: Algorithm = Algorithm.HMAC256(config.jwtSecret)

    fun verifier(): JWTVerifier =
        JWT.require(algorithm)
            .withAudience(config.jwtAudience)
            .withIssuer(config.jwtIssuer)
            .build()

    fun createAccessToken(subject: String): Pair<String, Long> {
        val validitySeconds = config.jwtValidityMs / 1000
        val token = JWT.create()
            .withAudience(config.jwtAudience)
            .withIssuer(config.jwtIssuer)
            .withSubject(subject)
            .withExpiresAt(Date(System.currentTimeMillis() + config.jwtValidityMs))
            .sign(algorithm)
        return token to validitySeconds
    }
}
