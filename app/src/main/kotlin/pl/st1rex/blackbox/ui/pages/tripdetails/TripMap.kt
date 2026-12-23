package pl.st1rex.blackbox.ui.pages.tripdetails

import android.net.ConnectivityManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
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
import kotlinx.coroutines.delay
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
import pl.st1rex.blackbox.data.maps.MapSource
import pl.st1rex.blackbox.ui.components.ActionButton
import pl.st1rex.blackbox.ui.components.TripAction
import pl.st1rex.blackbox.ui.theme.blackboxColors
import zed.rainxch.rikkaui.foundation.RikkaTheme

private const val EMPTY_STYLE = """{"version":8,"sources":{},"layers":[{"id":"dark","type":"background","paint":{"background-color":"#151b23"}}]}"""

/** Shares one map between the preview and an immersive gesture surface. */
@Composable
internal fun TripMap(route: MapRoute) {
    val app = LocalContext.current.applicationContext as BlackboxApplication
    val selected = app.settings.state.collectAsStateWithLifecycle().value.mapSource
    val file by app.maps.archive.collectAsStateWithLifecycle()
    var full by rememberSaveable { mutableStateOf(false) }
    var options by rememberSaveable { mutableStateOf(false) }
    var speed by rememberSaveable { mutableStateOf(false) }
    var background by rememberSaveable(selected) { mutableStateOf(true) }
    var failed by remember(selected) { mutableStateOf(false) }
    val available = when (selected) {
        MapSource.LOCAL -> file != null
        MapSource.OPEN_FREE_MAP -> true
        MapSource.NONE -> false
    }
    val offline = if (selected == MapSource.OPEN_FREE_MAP && background) {
        val manager = remember { app.getSystemService(ConnectivityManager::class.java) }
        val connection = remember { manager?.mapConnectivity() }
        val initial = remember { manager?.canLoadMap() == true }
        connection?.collectAsStateWithLifecycle(initialValue = initial)?.value != true
    } else false
    val source = if (available && background && !failed && !offline) selected else MapSource.NONE
    val style = key(source, file) {
        val json by produceState<String?>(null) {
            value = when (source) {
                MapSource.NONE -> EMPTY_STYLE
                MapSource.LOCAL -> withContext(Dispatchers.IO) {
                    app.assets.open("poland.json").bufferedReader().use { it.readText() }
                        .replace("ARCHIVE_PATH", checkNotNull(file).absolutePath)
                }
                MapSource.OPEN_FREE_MAP -> withContext(Dispatchers.IO) {
                    app.assets.open("openfreemap.json").bufferedReader().use { it.readText() }
                }
            }
        }
        json
    }
    val colors = RikkaTheme.colors
    val caption = RikkaTheme.typography.small.copy(color = colors.onMuted)
    val attribution = stringResource(
        when {
            failed || offline -> R.string.map_unavailable
            source == MapSource.OPEN_FREE_MAP -> R.string.map_online_attribution
            source == MapSource.LOCAL -> R.string.map_attribution
            else -> R.string.map_plain
        },
    )
    if (style == null) {
        Spacer(Modifier.height(240.dp))
        return
    }
    val online = source == MapSource.OPEN_FREE_MAP
    if (full) {
        Spacer(Modifier.height(240.dp))
        Dialog(onDismissRequest = { full = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
                MapSurface(route, style, speed, online, Modifier.fillMaxWidth().weight(1f)) { failed = true }
                BasicText(attribution, Modifier.padding(8.dp), style = caption)
                ActionButton(stringResource(R.string.map_close), { full = false }, Modifier.fillMaxWidth())
            }
        }
    } else {
        Column(Modifier.fillMaxWidth()) {
            MapSurface(route, style, speed, online, Modifier.fillMaxWidth().height(240.dp)) { failed = true }
            BasicText(attribution, Modifier.padding(top = RikkaTheme.spacing.sm), style = caption)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TripAction(stringResource(R.string.map_full)) { full = true }
                TripAction(stringResource(if (options) R.string.map_less else R.string.map_options)) { options = !options }
            }
            if (failed && !offline) {
                TripAction(stringResource(R.string.map_retry)) { failed = false }
            }
            if (options) {
                BasicText(stringResource(R.string.map_markers), style = caption)
                if (speed) BasicText(stringResource(R.string.map_bands), style = caption)
                val mode = if (speed) R.string.map_one_color else R.string.map_by_speed
                TripAction(stringResource(mode)) { speed = !speed }
                if (available) {
                    val toggle = if (background) R.string.map_hide else R.string.map_show
                    TripAction(stringResource(toggle)) {
                        failed = false
                        background = !background
                    }
                }
            }
        }
    }
}

/** Binds the native view to the navigation entry and fits the route after layout. */
@Composable
private fun MapSurface(
    route: MapRoute,
    json: String,
    speed: Boolean,
    online: Boolean,
    modifier: Modifier,
    onUnavailable: () -> Unit,
) {
    val bounds = route.bounds ?: return
    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current
    key(route, json, speed, owner) {
        var ready by remember { mutableStateOf(false) }
        if (online && !ready) {
            LaunchedEffect(Unit) {
                delay(10_000L)
                onUnavailable()
            }
        }
        val view = remember {
            MapLibre.getInstance(context.applicationContext)
            MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(true)).apply {
                if (online) addOnDidFailLoadingMapListener { onUnavailable() }
                onCreate(null)
                getMapAsync { map ->
                    map.uiSettings.isAttributionEnabled = false
                    map.uiSettings.isLogoEnabled = false
                    map.setStyle(Style.Builder().fromJson(json)) { style ->
                        style.addRoute(route, speed)
                        ready = true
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
            if (speed) PropertyFactory.lineColor(color) else PropertyFactory.lineColor(blackboxColors.primary.toArgb()),
        ),
    )
    addLayer(
        CircleLayer("points", "markers").withProperties(
            PropertyFactory.circleRadius(Expression.get("radius")),
            PropertyFactory.circleColor(color),
            PropertyFactory.circleStrokeColor(blackboxColors.surface.toArgb()),
            PropertyFactory.circleStrokeWidth(1.5f),
        ),
    )
}
