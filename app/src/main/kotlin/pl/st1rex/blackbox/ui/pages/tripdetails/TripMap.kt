package pl.st1rex.blackbox.ui.pages.tripdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.GeoJsonOptions
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.InstrumentCard
import zed.rainxch.rikkaui.foundation.RikkaTheme

private const val EMPTY_STYLE = """{"version":8,"sources":{},"layers":[{"id":"dark","type":"background","paint":{"background-color":"#151b23"}}]}"""

/** Shares one map between the preview and an immersive gesture surface. */
@Composable
internal fun TripMap(route: MapRoute) {
    val app = LocalContext.current.applicationContext as BlackboxApplication
    val file by app.maps.archive.collectAsStateWithLifecycle()
    var full by rememberSaveable { mutableStateOf(false) }
    var speed by rememberSaveable { mutableStateOf(false) }
    var background by rememberSaveable { mutableStateOf(true) }
    val archive = file.takeIf { background }
    val json by produceState<String?>(null, archive) {
        value = if (archive == null) EMPTY_STYLE else withContext(Dispatchers.IO) {
            app.assets.open("poland.json").bufferedReader().use { it.readText() }
                .replace("ARCHIVE_PATH", archive.absolutePath)
        }
    }
    val colors = RikkaTheme.colors
    val caption = RikkaTheme.typography.small.copy(color = colors.onMuted)
    val attribution = stringResource(if (archive == null) R.string.map_plain else R.string.map_attribution)
    val style = json ?: return
    if (full) {
        Spacer(Modifier.height(260.dp))
        Dialog(onDismissRequest = { full = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
                MapSurface(route, style, speed, Modifier.fillMaxWidth().weight(1f))
                BasicText(attribution, Modifier.padding(8.dp), style = caption)
                ActionButton(stringResource(R.string.map_close), { full = false }, Modifier.fillMaxWidth())
            }
        }
    } else {
        InstrumentCard(Modifier.fillMaxWidth()) {
            MapSurface(route, style, speed, Modifier.fillMaxWidth().height(260.dp))
            BasicText(attribution, style = caption)
            BasicText(stringResource(R.string.map_markers), style = caption)
            if (speed) BasicText(stringResource(R.string.map_bands), style = caption)
            ActionButton(stringResource(R.string.map_full), { full = true }, Modifier.fillMaxWidth())
            val mode = if (speed) R.string.map_one_color else R.string.map_by_speed
            ActionButton(stringResource(mode), { speed = !speed }, Modifier.fillMaxWidth())
            if (file != null) {
                val toggle = if (background) R.string.map_hide else R.string.map_show
                ActionButton(stringResource(toggle), { background = !background }, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Binds the native view to the navigation entry and fits the route after layout. */
@Composable
private fun MapSurface(route: MapRoute, json: String, speed: Boolean, modifier: Modifier) {
    val bounds = route.bounds ?: return
    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current
    key(route, json, speed, owner) {
        val view = remember {
            MapLibre.getInstance(context.applicationContext)
            MapLibre.setConnected(false)
            MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(true)).apply {
                onCreate(null)
                getMapAsync { map ->
                    map.uiSettings.isAttributionEnabled = false
                    map.uiSettings.isLogoEnabled = false
                    map.setStyle(Style.Builder().fromJson(json)) { style ->
                        style.addRoute(route, speed)
                        post {
                            if (!isAttachedToWindow) return@post
                            val padding = (32 * resources.displayMetrics.density).toInt()
                            val camera = if (bounds.latitudeSpan < 0.0005 && bounds.longitudeSpan < 0.0005) {
                                CameraUpdateFactory.newLatLngZoom(bounds.center, 16.0)
                            } else {
                                CameraUpdateFactory.newLatLngBounds(bounds, padding)
                            }
                            map.moveCamera(camera)
                        }
                    }
                }
            }
        }
        DisposableEffect(view) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> view.onStart()
                    Lifecycle.Event.ON_RESUME -> view.onResume()
                    Lifecycle.Event.ON_PAUSE -> view.onPause()
                    Lifecycle.Event.ON_STOP -> view.onStop()
                    else -> Unit
                }
            }
            owner.lifecycle.addObserver(observer)
            onDispose {
                owner.lifecycle.removeObserver(observer)
                if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view.onPause()
                if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view.onStop()
                view.onDestroy()
            }
        }
        AndroidView(factory = { view }, modifier = modifier)
    }
}

/** Draws both overlays above the local basemap or the plain background. */
private fun Style.addRoute(route: MapRoute, speed: Boolean) {
    addSource(GeoJsonSource("route", route.lines, GeoJsonOptions().withTolerance(0.5f)))
    addSource(GeoJsonSource("markers", route.markers))
    val color = Expression.toColor(Expression.get("color"))
    addLayer(
        LineLayer("track", "route").withProperties(
            PropertyFactory.lineWidth(4f),
            PropertyFactory.lineJoin("round"),
            PropertyFactory.lineCap("round"),
            if (speed) PropertyFactory.lineColor(color) else PropertyFactory.lineColor("#FF762B"),
        ),
    )
    addLayer(
        CircleLayer("points", "markers").withProperties(
            PropertyFactory.circleRadius(Expression.get("radius")),
            PropertyFactory.circleColor(color),
            PropertyFactory.circleStrokeColor("#11151b"),
            PropertyFactory.circleStrokeWidth(1.5f),
        ),
    )
}
