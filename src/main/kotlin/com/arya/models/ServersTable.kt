package com.arya.models

import org.jetbrains.exposed.sql.Table

object ServersTable : Table("servers") {
    val id = integer("id").autoIncrement()
    val label = varchar("label", 255)
    val ipAddress = varchar("ip_address", 255)
    val port = integer("port").default(22)
    val username = varchar("username", 255)
    val encryptedPassword = text("encrypted_password").nullable()
    val sshKeyPath = varchar("ssh_key_path", 1024).nullable()
    val status = varchar("status", 32).default(ServerStatus.UNKNOWN.name)

    override val primaryKey = PrimaryKey(id)
}
