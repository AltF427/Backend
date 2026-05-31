package de.altan.backend.routes

import de.altan.backend.model.BeerService
import de.altan.backend.model.CreateBeerRequest
import io.ktor.http.ContentType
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
 * Gets up to 8 random beers.
 */
fun Route.getBeersRoute() = get("api/beers") {
    println("GET beers")

    val service = beerService().also {
        it.createSchema()
    }

    call.respond(HttpStatusCode.OK, service.getBeers())
}

/**
 * Searches beers by name or part of the name.
 *
 * Example: GET /api/beers/search/name?name=weizen
 */
fun Route.searchBeersByNameRoute() = get("api/beers/search/name") {
    val name = call.request.queryParameters["name"]
        ?: return@get call.respondText("Missing name", status = HttpStatusCode.BadRequest)

    val service = beerService().also {
        it.createSchema()
    }

    call.respond(HttpStatusCode.OK, service.searchByName(name))
}

/**
 * Searches beers by beer style.
 *
 * Example: GET /api/beers/search/style?beerStyle=IPA
 */
fun Route.searchBeersByStyleRoute() = get("api/beers/search/style") {
    val beerStyle = call.request.queryParameters["beerStyle"]
        ?: return@get call.respondText("Missing beerStyle", status = HttpStatusCode.BadRequest)

    val service = beerService().also {
        it.createSchema()
    }

    call.respond(HttpStatusCode.OK, service.searchByBeerStyle(beerStyle))
}

/**
 * Filters beers by optional parameters in this fixed order:
 * bierStyle, brauzeit, schwierigkeit.
 *
 * Each parameter can be missing/null.
 * If all three are missing, the service returns null and the route responds with JSON null.
 *
 * Example: GET /api/beers/filter?bierStyle=Lager&brauzeit=2%20weeks&schwierigkeit=Easy
 */
fun Route.filterBeersRoute() = get("api/beers/filter") {
    val bierStyle = call.request.queryParameters["bierStyle"]
    val brauzeit = call.request.queryParameters["brauzeit"]
    val schwierigkeit = call.request.queryParameters["schwierigkeit"]

    val service = beerService().also {
        it.createSchema()
    }

    val result = service.filterBeers(
        bierStyle = bierStyle,
        brauzeit = brauzeit,
        schwierigkeit = schwierigkeit,
    )

    if (result == null) {
        return@get call.respondText("null", ContentType.Application.Json, HttpStatusCode.OK)
    }

    call.respond(HttpStatusCode.OK, result)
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
    val beer = call.receive<CreateBeerRequest>().toBeer()

    println("POST beers")

    val service = beerService().also {
        it.createSchema()
    }

    val id = service.createBeer(beer)

    call.respondText("Beer created (id = ${id})", status = HttpStatusCode.Created)
}

