package pl.st1rex.blackbox.ui.pages.tripdetails

import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.VectorSource
import org.maplibre.geojson.Point
import pl.st1rex.blackbox.domain.analysis.RoutePoint

/** Reads nearby settlement labels once from the fitted map, without geocoder requests. */
internal fun MapView.resolveStartPlace(
    style: Style,
    first: RoutePoint,
    online: Boolean,
    onPlace: (String) -> Unit,
) {
    val source = style.getSourceAs<VectorSource>("base") ?: return
    val layer = if (online) "place" else "places"
    val start = LatLng(first.latitude, first.longitude)
    addOnDidBecomeIdleListener(object : MapView.OnDidBecomeIdleListener {
        /** Ignores districts, country labels and distant places on low-zoom tiles. */
        override fun onDidBecomeIdle() {
            removeOnDidBecomeIdleListener(this)
            if (!isAttachedToWindow || !style.isFullyLoaded) return
            var best = Double.POSITIVE_INFINITY
            var place: String? = null
            for (feature in source.querySourceFeatures(arrayOf(layer), null)) {
                if (!online && feature.getStringProperty("kind") != "locality") continue
                val type = feature.getStringProperty(if (online) "class" else "kind_detail")
                val limit = when (type) {
                    "city" -> 8000.0
                    "town" -> 4000.0
                    "village", "hamlet" -> 1500.0
                    else -> continue
                }
                val point = feature.geometry() as? Point ?: continue
                val distance = start.distanceTo(LatLng(point.latitude(), point.longitude()))
                if (distance > limit || distance >= best) continue
                val name = feature.getStringProperty("name:pl") ?: feature.getStringProperty("name")
                if (name.isNullOrBlank()) continue
                best = distance
                place = name
            }
            place?.let(onPlace)
        }
    })
}
