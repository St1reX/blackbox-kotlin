package pl.st1rex.blackbox.ui.pages.tripdetails

import android.graphics.PointF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import pl.st1rex.blackbox.domain.analysis.RoutePoint
import pl.st1rex.blackbox.ui.theme.blackboxColors

/** Hit-tests connected segments in a local tangent plane and returns a recorded endpoint. */
internal fun nearestTime(points: List<RoutePoint>, location: LatLng, radius: Double, cursor: Double): Double? {
    val origin = points.first().elapsedNs
    val span = (points.last().elapsedNs - origin).coerceAtLeast(1).toDouble()
    val scale = 111_320.0
    val horizontal = scale * cos(Math.toRadians(location.latitude))
    var best = radius * radius
    var result: Double? = null
    var x = 0.0
    var y = 0.0
    for ((i, point) in points.withIndex()) {
        val nextX = (point.longitude - location.longitude) * horizontal
        val nextY = (point.latitude - location.latitude) * scale
        val dx = nextX - x
        val dy = nextY - y
        val length = dx * dx + dy * dy
        val fraction = if (i == 0 || point.segmentSpeedMps == null || length == 0.0) 1.0
        else (-(x * dx + y * dy) / length).coerceIn(0.0, 1.0)
        val px = x + fraction * dx
        val py = y + fraction * dy
        val distance = px * px + py * py
        if (distance <= best) {
            val fix = if (fraction < 0.5) points[i - 1] else point
            val time = (fix.elapsedNs - origin) / span
            if (distance < best || result == null || abs(time - cursor) < abs(result - cursor)) {
                best = distance
                result = time
            }
        }
        x = nextX
        y = nextY
    }
    return result
}

/** Projects the selected fix without updating native route sources during a drag. */
@Composable
internal fun SelectionMarker(map: MapLibreMap, timeline: TripTimeline, view: MapView) {
    var revision by remember(map) { mutableIntStateOf(0) }
    DisposableEffect(map) {
        val listener = MapLibreMap.OnCameraMoveListener { revision++ }
        map.addOnCameraMoveListener(listener)
        onDispose { map.removeOnCameraMoveListener(listener) }
    }
    LaunchedEffect(map, timeline) {
        snapshotFlow { timeline.point }.collect { point ->
            if (point == null || !view.isAttachedToWindow) return@collect
            val location = LatLng(point.latitude, point.longitude)
            val pixel = map.projection.toScreenLocation(location)
            val inset = minOf(28 * view.resources.displayMetrics.density, view.width / 4f, view.height / 4f)
            val dx = pixel.x - pixel.x.coerceIn(inset, view.width - inset)
            val dy = pixel.y - pixel.y.coerceIn(inset, view.height - inset)
            if (abs(dx) > 0.5f || abs(dy) > 0.5f) {
                val target = PointF(view.width / 2f + dx, view.height / 2f + dy)
                map.moveCamera(CameraUpdateFactory.newLatLng(map.projection.fromScreenLocation(target)))
            }
        }
    }
    Canvas(Modifier.fillMaxSize().clipToBounds()) {
        val point = timeline.point ?: return@Canvas
        if (!view.isAttachedToWindow) return@Canvas
        // Observe native camera movement in the draw phase only.
        revision
        val pixel = map.projection.toScreenLocation(LatLng(point.latitude, point.longitude))
        val center = Offset(pixel.x, pixel.y)
        drawCircle(blackboxColors.primary.copy(alpha = 0.28f), 17.dp.toPx(), center)
        drawCircle(blackboxColors.onBackground, 9.dp.toPx(), center)
        drawCircle(blackboxColors.primary, 6.dp.toPx(), center)
    }
}
