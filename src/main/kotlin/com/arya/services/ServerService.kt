package com.arya.services

import com.arya.models.CreateServerRequest
import com.arya.models.ServerResponse
import com.arya.models.ServerStatus
import com.arya.models.ServersTable
import com.arya.models.UpdateServerRequest
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.update
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction

class ServerService(
    private val database: Database,
    private val encryption: EncryptionService,
) {
    init {
        transaction(database) {
            SchemaUtils.create(ServersTable)
        }
    }

    suspend fun create(req: CreateServerRequest): Int {
        require(req.password != null || req.sshKeyPath != null) {
            "Either password or sshKeyPath must be provided"
        }
        val encPwd = req.password?.let { encryption.encrypt(it) }
        return dbQuery {
            ServersTable.insert {
                it[label] = req.label
                it[ipAddress] = req.ipAddress
                it[port] = req.port
                it[username] = req.username
                it[encryptedPassword] = encPwd
                it[sshKeyPath] = req.sshKeyPath
                it[status] = ServerStatus.UNKNOWN.name
            }[ServersTable.id]
        }
    }

    suspend fun list(): List<ServerResponse> = dbQuery {
        ServersTable.selectAll().map { row -> row.toServerResponse() }
    }

    suspend fun listIds(): List<Int> = dbQuery {
        ServersTable.selectAll().map { it[ServersTable.id] }
    }

    suspend fun getById(id: Int): ServerResponse? = dbQuery {
        ServersTable.selectAll()
            .where { ServersTable.id eq id }
            .map { row -> row.toServerResponse() }
            .singleOrNull()
    }

    suspend fun update(id: Int, req: UpdateServerRequest) {
        dbQuery {
            val updated = ServersTable.update({ ServersTable.id eq id }) {
                req.label?.let { l -> it[ServersTable.label] = l }
                req.ipAddress?.let { ip -> it[ServersTable.ipAddress] = ip }
                req.port?.let { p -> it[ServersTable.port] = p }
                req.username?.let { u -> it[ServersTable.username] = u }
                req.password?.let { pwd -> it[ServersTable.encryptedPassword] = encryption.encrypt(pwd) }
                req.sshKeyPath?.let { k -> it[ServersTable.sshKeyPath] = k }
            }
            require(updated > 0) { "Server not found: $id" }
        }
    }

    suspend fun delete(id: Int) {
        dbQuery {
            val removed = ServersTable.deleteWhere { ServersTable.id eq id }
            require(removed > 0) { "Server not found: $id" }
        }
    }

    suspend fun updateStatus(id: Int, status: ServerStatus) {
        dbQuery {
            ServersTable.update({ ServersTable.id eq id }) {
                it[ServersTable.status] = status.name
            }
        }
    }

    suspend fun getSshCredentials(serverId: Int): SshCredentials? = dbQuery {
        ServersTable.selectAll()
            .where { ServersTable.id eq serverId }
            .map { r ->
                val pwdCipher = r[ServersTable.encryptedPassword]
                val password = pwdCipher?.let { encryption.decrypt(it) }
                SshCredentials(
                    host = r[ServersTable.ipAddress],
                    port = r[ServersTable.port],
                    username = r[ServersTable.username],
                    password = password,
                    privateKeyPath = r[ServersTable.sshKeyPath],
                )
            }
            .singleOrNull()
    }

    private fun org.jetbrains.exposed.sql.ResultRow.toServerResponse(): ServerResponse {
        val st = ServerStatus.entries.find { it.name == this[ServersTable.status] } ?: ServerStatus.UNKNOWN
        return ServerResponse(
            id = this[ServersTable.id],
            label = this[ServersTable.label],
            ipAddress = this[ServersTable.ipAddress],
            port = this[ServersTable.port],
            username = this[ServersTable.username],
            sshKeyPath = this[ServersTable.sshKeyPath],
            status = st,
        )
    }

    private suspend fun <T> dbQuery(block: suspend () -> T): T =
        newSuspendedTransaction(Dispatchers.IO, database) { block() }
}
