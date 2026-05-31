package de.altan.backend.routes

import de.altan.backend.model.Beer
import de.altan.backend.model.BeerService
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase

private fun beerService() = BeerService(
    R2dbcDatabase.connect(
        url = "r2dbc:h2:file:///./h2",
        user = "root",
        password = "",
    )
)

/**
 * Gets all beers.
 */
fun Route.getBeersRoute() = get("api/beers") {
    println("GET beers")

    val service = beerService().also {
        it.createSchema()
    }

    call.respond(HttpStatusCode.OK, service.getBeers())
}

/**
 * Gets one beer.
 */
fun Route.getBeerRoute() = get("api/beers/{id}") {
    val beerId = call.parameters["id"]?.toUIntOrNull()
        ?: return@get call.respondText("Invalid beer ID", status = HttpStatusCode.BadRequest)

    println("GET beers")

    val service = beerService().also {
        it.createSchema()
    }

    val beer = service.getBeer(beerId)

    if (beer == null) {
        return@get call.respondText("Beer not found", status = HttpStatusCode.NotFound)
    }

    call.respond(HttpStatusCode.OK, beer)
}

/**
 * Creates one beer.
 */
fun Route.postBeerRoute() = post("api/beers") {
    val beer = call.receive<Beer>()

    println("POST beers")

    val service = beerService().also {
        it.createSchema()
    }

    val id = service.createBeer(beer)

    call.respondText("Beer created (id = ${id})", status = HttpStatusCode.Created)
}

