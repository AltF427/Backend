package de.altan.backend.routes

import io.ktor.server.application.Application
import io.ktor.server.http.content.staticResources
import io.ktor.server.response.respondResource
import io.ktor.server.routing.get
import io.ktor.server.routing.routing

/**
 * Register new routes
 */
fun Application.routing() = routing {
    getCustomerRoute()
    postCustomerRoute()
    getBeersRoute()
    searchBeersByNameRoute()
    searchBeersByStyleRoute()
    filterBeersRoute()
    getBeerRoute()
    postBeerRoute()
    getHello()
    get("/") {
        call.respondResource("react-app/index.html")
    }
    staticResources("/assets", "react-app/assets")
    //staticResources("/", "react-app")
    get("{...}") {
        call.respondResource("react-app/index.html")
    }
}