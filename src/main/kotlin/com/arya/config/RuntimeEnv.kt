package com.arya.config

import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * Loads optional key/value pairs from a dotenv-style file. Process environment always wins:
 * [System.getenv] overrides anything read from disk (standard twelve-factor expectation).
 *
 * Resolution order:
 * 1. If [ORCHESTRATOR_ENV_FILE] is set, load only that path when it exists.
 * 2. Else if a regular file `.env.production` exists in the current working directory, load it.
 */
object RuntimeEnv {
    private val log = LoggerFactory.getLogger(RuntimeEnv::class.java)
    private val fromFile = linkedMapOf<String, String>()

    const val ENV_FILE_PROPERTY = "ORCHESTRATOR_ENV_FILE"

    fun bootstrap() {
        fromFile.clear()
        val explicit = System.getenv(ENV_FILE_PROPERTY)?.trim()?.takeIf { it.isNotEmpty() }
        if (explicit != null) {
            val path = Paths.get(explicit)
            if (Files.isRegularFile(path)) {
                loadFile(path)
                log.info("Loaded environment defaults from {}", path.toAbsolutePath())
            } else {
                log.warn("ORCHESTRATOR_ENV_FILE set but file not found: {}", path.toAbsolutePath())
            }
            return
        }
        val fallback = Paths.get(".env.production")
        if (Files.isRegularFile(fallback)) {
            loadFile(fallback)
            log.info("Loaded environment defaults from {}", fallback.toAbsolutePath())
        }
    }

    private fun loadFile(path: Path) {
        Files.readAllLines(path).forEach { line ->
            parseLine(line)?.let { (k, v) -> fromFile.putIfAbsent(k, v) }
        }
    }

    private fun parseLine(raw: String): Pair<String, String>? {
        val line = raw.trim()
        if (line.isEmpty() || line.startsWith("#")) return null
        val stmt = if (line.startsWith("export ")) line.removePrefix("export ").trim() else line
        val idx = stmt.indexOf('=')
        if (idx <= 0) return null
        val key = stmt.substring(0, idx).trim()
        if (key.isEmpty()) return null
        var value = stmt.substring(idx + 1).trim()
        if (value.length >= 2) {
            val q = value.first()
            if ((q == '"' || q == '\'') && value.last() == q) {
                value = value.substring(1, value.length - 1)
            }
        }
        return key to value
    }

    operator fun get(name: String): String? = System.getenv(name) ?: fromFile[name]
}
