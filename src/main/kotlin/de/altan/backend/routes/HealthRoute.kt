package de.altan.backend.routes

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

fun Route.getHello() = get("api/hello") {
    call.respond(HttpStatusCode.OK, "message" to "yeet")
}