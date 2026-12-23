package pl.st1rex.blackbox.ui.pages.tripdetails

import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import pl.st1rex.blackbox.domain.analysis.RoutePoint
import pl.st1rex.blackbox.domain.analysis.TripAnalysis

internal class MapRoute(
    val lines: FeatureCollection,
    val markers: FeatureCollection,
    val bounds: LatLngBounds?,
)

/** Groups adjacent equal-speed bands into lines and leaves GPS outages disconnected. */
internal fun mapRoute(analysis: TripAnalysis): MapRoute {
    val lines = mutableListOf<Feature>()
    val markers = mutableListOf<Feature>()
    val points = analysis.points
    val bounds = LatLngBounds.Builder()
    var path = mutableListOf<Point>()
    var color = ""

    /** Seals a line before a band change or GPS break. */
    fun flush() {
        if (path.size >= 2) {
            val feature = Feature.fromGeometry(LineString.fromLngLats(path))
            feature.addStringProperty("color", color)
            lines.add(feature)
        }
        path = mutableListOf()
    }

    /** Adds a colored marker without relying on network sprites. */
    fun mark(point: RoutePoint, tint: String, radius: Int) {
        val feature = Feature.fromGeometry(point.coordinate())
        feature.addStringProperty("color", tint)
        feature.addNumberProperty("radius", radius)
        markers.add(feature)
    }

    for ((index, point) in points.withIndex()) {
        bounds.include(LatLng(point.latitude, point.longitude))
        if (index == 0) continue
        val previous = points[index - 1]
        val speed = point.segmentSpeedMps
        if (speed == null) {
            flush()
            mark(previous, "#96A3B7", 4)
            mark(point, "#96A3B7", 4)
            continue
        }
        val next = speedColor(speed * 3.6)
        if (next != color) flush()
        color = next
        if (path.isEmpty()) path.add(previous.coordinate())
        path.add(point.coordinate())
    }
    flush()
    analysis.stops.forEach { mark(it.point, "#FFCA55", 6) }
    points.firstOrNull()?.let { mark(it, "#47E19F", 8) }
    if (points.size > 1) mark(points.last(), "#FF565E", 5)
    val area = when (points.size) {
        0 -> null
        1 -> points.first().let { LatLngBounds.from(it.latitude, it.longitude, it.latitude, it.longitude) }
        else -> bounds.build()
    }
    return MapRoute(FeatureCollection.fromFeatures(lines), FeatureCollection.fromFeatures(markers), area)
}

/** GeoJSON uses longitude before latitude. */
private fun RoutePoint.coordinate(): Point = Point.fromLngLat(longitude, latitude)

/** Inclusive lower bounds shared by the GeoJSON line and the map legend. */
internal val speedBands = listOf(
    0 to "#56A6FF", 30 to "#47E19F", 50 to "#FFE35A",
    70 to "#FF862E", 100 to "#FF525C", 140 to "#C385FF",
)

/** Uses absolute speed bands independent of posted speed limits. */
private fun speedColor(kmh: Double): String = speedBands.last { kmh >= it.first }.second
