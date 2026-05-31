package de.altan.backend.model

import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.dao.id.UIntIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import org.jetbrains.exposed.v1.r2dbc.SchemaUtils
import org.jetbrains.exposed.v1.r2dbc.insertAndGetId
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.transactions.suspendTransaction

/**
 * ONE customer
 */
@Serializable
data class Customer(val id: UInt?, val name: String, val email: String, val city: String, val state: String, val street: String, val zipcode: String) {

    constructor(name: String, email: String, city: String, state: String, street: String, zipcode: String) : this(null, name, email, city, state, street, zipcode)
}

/**
 * Customers table (stored in db)
 */
object Customers : UIntIdTable() {
    val name = varchar("name", length = 50)
    val email = varchar("email", length = 50)
    val city = varchar("city", length = 50)
    val state = varchar("state", length = 50)
    val street = varchar("street", length = 50)
    val zipCode = varchar("zipCode", length = 5)
}

class CustomerService(val database: R2dbcDatabase) {

    /**
     * Creates the table "Customers"
     */
    suspend fun createSchema() = suspendTransaction(database) {
        SchemaUtils.create(Customers)
    }

    suspend fun createCustomer(customer: Customer) = suspendTransaction(database) {
        Customers.insertAndGetId {
            it[name] = customer.name
            it[email] = customer.email
            it[city] = customer.city
            it[state] = customer.state
            it[street] = customer.street
            it[zipCode] = customer.zipcode
        }
    }

    suspend fun getCustomer(id: UInt) = suspendTransaction(database) {
        Customers.selectAll().where { Customers.id eq id }
            .map {
                Customer(
                    id = it[Customers.id].value,
                    name = it[Customers.name],
                    email = it[Customers.email],
                    city = it[Customers.city],
                    state = it[Customers.state],
                    street = it[Customers.street],
                    zipcode = it[Customers.zipCode]
                )
            }.firstOrNull()
    }
}