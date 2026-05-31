package de.altan.backend

import io.ktor.server.application.*
import io.ktor.server.auth.*

fun Application.configureSecurity() {
    authentication {
        // Add authentication providers here when routes are protected with authenticate(...).
    }
}