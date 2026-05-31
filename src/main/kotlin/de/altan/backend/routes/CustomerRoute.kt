package de.altan.backend.routes

import de.altan.backend.model.Customer
import de.altan.backend.model.CustomerService
import de.altan.backend.model.Customers
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase

/**
 * Gets one customer
 */
fun Route.getCustomerRoute() = get("api/customers/{id}") {
    //xyz?.abc ?: throw ...
    //? = null safe accessor.
    //?: will be called when a null value "appears"
    val customerId = call.parameters["id"]?.toUIntOrNull() ?: throw IllegalArgumentException("Invalid customer ID")

    println("GET customers")

    val database = R2dbcDatabase.connect(
        url = "r2dbc:h2:file:///./h2",
        user = "root",
        password = "",
    )

    val service = CustomerService(database).also {
        it.createSchema()
    }

    val customer = service.getCustomer(customerId)

    if(customer == null) {
        call.respondText("Customer not found", status = HttpStatusCode.NotFound)
    }

    call.respond(HttpStatusCode.OK, customer!!)
}

/**
 * Create new customer
 */
fun Route.postCustomerRoute() = post("api/customers") {
    //Implement adding a customer
    val customer = call.receive<Customer>()

    println("POST customers")
    val database = R2dbcDatabase.connect(
        url = "r2dbc:h2:file:///./h2",
        user = "root",
        password = "",
    )
    val service = CustomerService(database).also {
        it.createSchema()
    }

    val id = service.createCustomer(customer)

    call.respondText("Customer created (id = ${id})", status = HttpStatusCode.Created)
}