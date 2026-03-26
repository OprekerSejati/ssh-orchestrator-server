package com.arya.routes

import com.arya.models.CreateIdResponse
import com.arya.models.CreateServerRequest
import com.arya.models.ErrorResponse
import com.arya.models.ExecuteCommandRequest
import com.arya.models.ExecuteCommandResponse
import com.arya.models.HealthResponse
import com.arya.models.ServerStatus
import com.arya.models.UpdateServerRequest
import com.arya.services.ServerService
import com.arya.services.SshService
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import org.koin.ktor.ext.getKoin

fun Route.serverRoutes() {
    route("/servers") {
        get {
            val serverService = call.application.getKoin().get<ServerService>()
            call.respond(serverService.list())
        }
        post {
            val serverService = call.application.getKoin().get<ServerService>()
            val req = call.receive<CreateServerRequest>()
            val id = serverService.create(req)
            call.respond(HttpStatusCode.Created, CreateIdResponse(id))
        }
        get("{id}") {
            val serverService = call.application.getKoin().get<ServerService>()
            val id = call.parameters["id"]?.toIntOrNull()
                ?: return@get call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid id"))
            val s = serverService.getById(id) ?: return@get call.respond(HttpStatusCode.NotFound)
            call.respond(s)
        }
        put("{id}") {
            val serverService = call.application.getKoin().get<ServerService>()
            val id = call.parameters["id"]?.toIntOrNull()
                ?: return@put call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid id"))
            val req = call.receive<UpdateServerRequest>()
            serverService.update(id, req)
            call.respond(HttpStatusCode.OK)
        }
        delete("{id}") {
            val serverService = call.application.getKoin().get<ServerService>()
            val id = call.parameters["id"]?.toIntOrNull()
                ?: return@delete call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid id"))
            serverService.delete(id)
            call.respond(HttpStatusCode.OK)
        }
        get("{id}/health") {
            val koin = call.application.getKoin()
            val serverService = koin.get<ServerService>()
            val sshService = koin.get<SshService>()
            val id = call.parameters["id"]?.toIntOrNull()
                ?: return@get call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid id"))
            serverService.getById(id) ?: return@get call.respond(HttpStatusCode.NotFound)
            runCatching {
                val (uptime, memory, disk) = sshService.collectHealth(id)
                serverService.updateStatus(id, ServerStatus.ONLINE)
                call.respond(
                    HealthResponse(
                        serverId = id,
                        status = ServerStatus.ONLINE,
                        uptime = uptime,
                        memory = memory,
                        disk = disk,
                    ),
                )
            }.onFailure { e ->
                serverService.updateStatus(id, ServerStatus.OFFLINE)
                call.respond(
                    HttpStatusCode.BadGateway,
                    ErrorResponse(e.message ?: "SSH health check failed"),
                )
            }
        }
        post("{id}/execute") {
            val sshService = call.application.getKoin().get<SshService>()
            val id = call.parameters["id"]?.toIntOrNull()
                ?: return@post call.respond(HttpStatusCode.BadRequest, ErrorResponse("Invalid id"))
            val req = call.receive<ExecuteCommandRequest>()
            require(req.command.isNotBlank()) { "command must not be blank" }
            val result = sshService.executeOnServer(id, req.command)
            call.respond(ExecuteCommandResponse(output = result.output, exitCode = result.exitCode))
        }
    }
}
