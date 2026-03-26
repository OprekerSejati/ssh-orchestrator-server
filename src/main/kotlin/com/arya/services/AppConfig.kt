package com.arya.services

import com.arya.config.RuntimeEnv
import org.slf4j.LoggerFactory
import java.util.Base64

private val HEX_KEY_REGEX = Regex("^[0-9a-fA-F]{64}$")

data class AppConfig(
    val dbUrl: String,
    val dbUser: String,
    val dbPassword: String,
    val jwtSecret: String,
    val jwtAudience: String,
    val jwtIssuer: String,
    val jwtValidityMs: Long,
    val adminUsername: String,
    val adminPassword: String,
    val encryptionKeyBase64: String?,
    val disableHealthWorker: Boolean,
    val healthWorkerIntervalMs: Long,
) {
    fun encryptionKeyBytes(): ByteArray = parseEncryptionKeyMaterial(encryptionKeyBase64)

    companion object {
        private val log = LoggerFactory.getLogger(AppConfig::class.java)

        /**
         * Accepts, in order: 64 hex chars, standard Base64, URL-safe Base64, MIME Base64 (with whitespace).
         * Placeholder values from the example env file are rejected with a clear error.
         */
        fun parseEncryptionKeyMaterial(raw: String?): ByteArray {
            val normalized = raw
                ?.trim()
                ?.removeSurrounding("\"")
                ?.removeSurrounding("'")
                ?.trim()
            if (normalized.isNullOrBlank()) {
                log.warn(
                    "ORCHESTRATOR_ENCRYPTION_KEY not set; using insecure dev-only key. Set a 32-byte key for production.",
                )
                return ByteArray(32) { (it + 7).toByte() }
            }
            if (isObviousPlaceholder(normalized)) {
                throw IllegalArgumentException(
                    "ORCHESTRATOR_ENCRYPTION_KEY looks like a placeholder. Generate a real key: openssl rand -base64 32",
                )
            }
            if (HEX_KEY_REGEX.matches(normalized)) {
                return hexDecodeUtf8(normalized)
            }
            val compact = normalized.replace("\\s".toRegex(), "")
            decodeBase64To32BytesOrNull(Base64.getDecoder(), compact)?.let { return it }
            decodeBase64To32BytesOrNull(Base64.getUrlDecoder(), compact)?.let { return it }
            decodeBase64To32BytesOrNull(Base64.getMimeDecoder(), normalized)?.let { return it }

            throw IllegalArgumentException(
                "ORCHESTRATOR_ENCRYPTION_KEY must decode to exactly 32 bytes (AES-256). " +
                    "Use: openssl rand -base64 32 (standard or URL-safe Base64), or 64 hex characters.",
            )
        }

        private fun isObviousPlaceholder(s: String): Boolean {
            val lower = s.lowercase()
            return "replace-me" in lower ||
                "changeme" in lower ||
                "your-key" in lower ||
                s == "secret"
        }

        private fun decodeBase64To32BytesOrNull(decoder: Base64.Decoder, input: String): ByteArray? =
            try {
                val bytes = decoder.decode(input)
                if (bytes.size == 32) bytes else null
            } catch (_: IllegalArgumentException) {
                null
            }

        private fun hexDecodeUtf8(hex: String): ByteArray {
            val out = ByteArray(32)
            for (i in 0 until 32) {
                val hi = hex[i * 2].digitToInt(16)
                val lo = hex[i * 2 + 1].digitToInt(16)
                out[i] = ((hi shl 4) or lo).toByte()
            }
            return out
        }

        fun fromEnvironment(): AppConfig {
            val disableWorker =
                System.getProperty("orchestrator.disableHealthWorker") == "true" ||
                    RuntimeEnv["ORCHESTRATOR_DISABLE_HEALTH_WORKER"] == "true"
            return AppConfig(
                dbUrl = RuntimeEnv["ORCHESTRATOR_DB_URL"]
                    ?: "jdbc:postgresql://localhost:5432/orchestrator",
                dbUser = RuntimeEnv["ORCHESTRATOR_DB_USER"] ?: "postgres",
                dbPassword = RuntimeEnv["ORCHESTRATOR_DB_PASSWORD"] ?: "postgres",
                jwtSecret = RuntimeEnv["ORCHESTRATOR_JWT_SECRET"] ?: "change-me-in-production-use-long-secret",
                jwtAudience = RuntimeEnv["ORCHESTRATOR_JWT_AUDIENCE"] ?: "ssh-orchestrator",
                jwtIssuer = RuntimeEnv["ORCHESTRATOR_JWT_ISSUER"] ?: "https://ssh-orchestrator.local/",
                jwtValidityMs = RuntimeEnv["ORCHESTRATOR_JWT_VALIDITY_MS"]?.toLongOrNull() ?: 86_400_000L,
                adminUsername = RuntimeEnv["ORCHESTRATOR_ADMIN_USER"] ?: "admin",
                adminPassword = RuntimeEnv["ORCHESTRATOR_ADMIN_PASSWORD"] ?: "admin",
                encryptionKeyBase64 = RuntimeEnv["ORCHESTRATOR_ENCRYPTION_KEY"]?.trim(),
                disableHealthWorker = disableWorker,
                healthWorkerIntervalMs = RuntimeEnv["ORCHESTRATOR_HEALTH_INTERVAL_MS"]?.toLongOrNull()
                    ?: 60_000L,
            )
        }
    }
}
