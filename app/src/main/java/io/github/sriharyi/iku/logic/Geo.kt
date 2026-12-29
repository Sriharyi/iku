package io.github.sriharyi.iku.logic

import java.util.Locale
import kotlin.math.cos

/** One GPS reading. [t] is milliseconds since the walk started. */
data class Fix(
    val t: Long,
    val lat: Double,
    val lon: Double,
    /** Radius in metres that holds the true place two times out of three. */
    val accuracy: Double,
    /** Metres per second measured by the GPS chip itself, or null if it gave none. */
    val speed: Double? = null,
)

data class Place(val lat: Double, val lon: Double)

/** Lines of places. A new line starts where GPS lost the walker and it is not known how they went on. */
typealias Route = List<List<Place>>

/** Degrees to flat metres around a point. Good to far better than GPS itself over the size of a walk. */
class Flat(private val origin: Place) {
    private val perLat = 111_132.0
    private val perLon = 111_320.0 * cos(Math.toRadians(origin.lat)).coerceAtLeast(0.01)

    fun x(lon: Double): Double {
        var d = lon - origin.lon
        if (d > 180) d -= 360 else if (d < -180) d += 360
        return d * perLon
    }

    fun y(lat: Double) = (lat - origin.lat) * perLat

    fun place(x: Double, y: Double): Place {
        var lon = origin.lon + x / perLon
        if (lon > 180) lon -= 360 else if (lon < -180) lon += 360
        return Place(origin.lat + y / perLat, lon)
    }
}

/** As text: `lat,lon` pairs split by spaces, lines split by `|`. Five decimals is about one metre. */
fun Route.encode(): String = joinToString("|") { line ->
    line.joinToString(" ") { String.format(Locale.ROOT, "%.5f,%.5f", it.lat, it.lon) }
}

/** Throws [IllegalArgumentException] if [text] is not a route. */
fun decodeRoute(text: String): Route {
    if (text.isEmpty()) return emptyList()
    return text.split("|").map { line ->
        line.split(" ").map { pair ->
            val numbers = pair.split(",").map { it.toDoubleOrNull() }
            val lat = numbers.getOrNull(0)
            val lon = numbers.getOrNull(1)
            require(numbers.size == 2 && lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                "Not a place"
            }
            Place(lat, lon)
        }
    }
}
