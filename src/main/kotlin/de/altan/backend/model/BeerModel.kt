package de.altan.backend.model

import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.singleOrNull
import kotlinx.coroutines.flow.toList
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.dao.id.UIntIdTable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.r2dbc.R2dbcDatabase
import org.jetbrains.exposed.v1.r2dbc.SchemaUtils
import org.jetbrains.exposed.v1.r2dbc.insertAndGetId
import org.jetbrains.exposed.v1.r2dbc.selectAll
import org.jetbrains.exposed.v1.r2dbc.transactions.suspendTransaction
import java.util.Locale

/**
 * Represents one beer object that is sent back to the frontend as JSON.
 *
 * id is nullable because a beer does not have an id before it is saved in the database.
 * The database creates the id automatically.
 */
@Serializable
data class Beer(
	val id: UInt? = null,
	val image: String,
	val name: String,
	val description: String,
	val alcoholContent: Int,
	val beerStyle: String,
	val brewingTime: String,
	val difficulty: String,
	val rating: Double,
)

/**
 * Beer response used for search/filter endpoints.
 *
 * rating is a String here so the API can always return exactly one decimal place, for example "2.0".
 */
@Serializable
data class BeerQueryResponse(
	val id: UInt?,
	val image: String,
	val name: String,
	val description: String,
	val alcoholContent: Int,
	val beerStyle: String,
	val brewingTime: String,
	val difficulty: String,
	val rating: String,
)

/**
 * Request body for creating a new beer with POST /api/beers.
 *
 * This class has no id because the client should not decide the database id.
 * After the request is received, it is converted into a Beer object with toBeer().
 */
@Serializable
data class CreateBeerRequest(
	val image: String,
	val name: String,
	val description: String,
	val alcoholContent: Int,
	val beerStyle: String,
	val brewingTime: String,
	val difficulty: String,
	val rating: Double,
) {
	// Converts the incoming POST request into the normal Beer model used by the service/database code.
	fun toBeer() = Beer(
		id = null,
		image = image,
		name = name,
		description = description,
		alcoholContent = alcoholContent,
		beerStyle = beerStyle,
		brewingTime = brewingTime,
		difficulty = difficulty,
		rating = rating,
	)
}

/**
 * Beers table definition for Exposed.
 *
 * Each property here is one column in the database table.
 * Example: val name = varchar("name", length = 50) creates a text column named "name".
 */
object Beers : UIntIdTable() {
	val image = varchar("image", length = 255)
	val name = varchar("name", length = 50)
	val description = varchar("description", length = 255)
	val alcoholContent = integer("alcoholContent")
	val beerStyle = varchar("beerStyle", length = 50)
	val brewingTime = varchar("brewingTime", length = 50)
	val difficulty = varchar("difficulty", length = 50)
	val rating = double("rating")
}

/**
 * Contains all database functions for beers.
 *
 * The routes should call this service instead of writing database code directly.
 */
class BeerService(val database: R2dbcDatabase) {

	/**
	 * Creates the table "Beers" if it does not exist yet.
	 * This is called before using the beer routes, similar to CustomerService.
	 */
	suspend fun createSchema() = suspendTransaction(database) {
		SchemaUtils.create(Beers)
	}

	/**
	 * Inserts one beer into the database and returns the generated id.
	 */
	suspend fun createBeer(beer: Beer) = suspendTransaction(database) {
		Beers.insertAndGetId {
			it[image] = beer.image
			it[name] = beer.name
			it[description] = beer.description
			it[alcoholContent] = beer.alcoholContent
			it[beerStyle] = beer.beerStyle
			it[brewingTime] = beer.brewingTime
			it[difficulty] = beer.difficulty
			it[rating] = beer.rating
		}
	}

	/**
	 * Reads one beer by id.
	 * Returns null if no beer with that id exists.
	 */
	suspend fun getBeer(id: UInt) = suspendTransaction(database) {
		Beers.selectAll().where { Beers.id eq id }
			.map { it.toBeer() }
			.singleOrNull()
	}

	/**
	 * Reads all beers from the database.
	 */
	suspend fun getBeers() = suspendTransaction(database) {
		Beers.selectAll()
			.map { it.toBeer() }
			.toList()
	}

	/**
	 * Searches beers by full name or part of the name.
	 * Returns at most 8 beers. If nothing matches, an empty list is returned.
	 */
	suspend fun searchByName(name: String) = suspendTransaction(database) {
		Beers.selectAll()
			.map { it.toBeer() }
			.toList()
			.filter { it.name.contains(name, ignoreCase = true) }
			.take(8)
			.map { it.toQueryResponse() }
	}

	/**
	 * Searches beers by beer style, for example "IPA" or "Pils".
	 * Returns at most 8 beers. If nothing matches, an empty list is returned.
	 */
	suspend fun searchByBeerStyle(beerStyle: String) = suspendTransaction(database) {
		Beers.selectAll()
			.map { it.toBeer() }
			.toList()
			.filter { it.beerStyle.equals(beerStyle, ignoreCase = true) }
			.take(8)
			.map { it.toQueryResponse() }
	}

	/**
	 * Filters beers by the non-null parameters.
	 *
	 * Parameter order is fixed:
	 * 1. bierStyle
	 * 2. brauzeit: "kurz" means up to 2 weeks, "mittel" means 3 to 6 weeks, "lang" means 7+ weeks.
	 * 3. schwierigkeit
	 *
	 * If all three parameters are null, null is returned.
	 * Otherwise at most 8 matching beers are returned.
	 */
	suspend fun filterBeers(
		bierStyle: String?,
		brauzeit: String?,
		schwierigkeit: String?,
	): List<BeerQueryResponse>? {
		if (bierStyle == null && brauzeit == null && schwierigkeit == null) {
			return null
		}

		return suspendTransaction(database) {
			Beers.selectAll()
				.map { it.toBeer() }
				.toList()
				.filter { beer ->
					(bierStyle == null || beer.beerStyle.equals(bierStyle, ignoreCase = true)) &&
						(brauzeit == null || beer.matchesBrewingTimeFilter(brauzeit)) &&
						(schwierigkeit == null || beer.difficulty.equals(schwierigkeit, ignoreCase = true))
				}
				.take(8)
				.map { it.toQueryResponse() }
		}
	}

	private fun Beer.matchesBrewingTimeFilter(filter: String): Boolean {
		return when (filter.trim().lowercase(Locale.GERMAN)) {
			"kurz" -> brewingWeeks()?.let { it <= 2 } ?: false
			"mittel" -> brewingWeeks()?.let { it in 3..6 } ?: false
			"lang" -> brewingWeeks()?.let { it >= 7 } ?: false
			else -> brewingTime.equals(filter, ignoreCase = true)
		}
	}

	private fun Beer.brewingWeeks(): Int? {
		return Regex("\\d+").find(brewingTime)?.value?.toIntOrNull()
	}

	// Maps one database row from the Beers table into a Beer object for the API response.
	private fun org.jetbrains.exposed.v1.core.ResultRow.toBeer() = Beer(
		id = this[Beers.id].value,
		image = this[Beers.image],
		name = this[Beers.name],
		description = this[Beers.description],
		alcoholContent = this[Beers.alcoholContent],
		beerStyle = this[Beers.beerStyle],
		brewingTime = this[Beers.brewingTime],
		difficulty = this[Beers.difficulty],
		rating = this[Beers.rating],
	)

	// Formats the rating with exactly one decimal place for search/filter API responses.
	private fun Beer.toQueryResponse() = BeerQueryResponse(
		id = id,
		image = image,
		name = name,
		description = description,
		alcoholContent = alcoholContent,
		beerStyle = beerStyle,
		brewingTime = brewingTime,
		difficulty = difficulty,
		rating = String.format(Locale.US, "%.1f", rating),
	)
}
