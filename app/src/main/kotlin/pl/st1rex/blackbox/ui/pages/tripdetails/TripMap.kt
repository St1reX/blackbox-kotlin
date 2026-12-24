package pl.st1rex.blackbox.ui.pages.tripdetails

import android.animation.ValueAnimator
import android.net.ConnectivityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.maps.MapSource
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.SatinMotion
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.TripAction
import pl.st1rex.blackbox.ui.components.panelEntrance
import pl.st1rex.blackbox.ui.components.satinClick
import pl.st1rex.blackbox.ui.theme.blackboxColors
import zed.rainxch.rikkaui.foundation.RikkaTheme

private const val EMPTY_STYLE = """{"version":8,"sources":{},"layers":[{"id":"dark","type":"background","paint":{"background-color":"#151b23"}}]}"""

private val snapshotMonth = DateTimeFormatter.ofPattern("MM/yyyy", Locale.ROOT).withZone(ZoneOffset.UTC)

/** Shares one map between the preview and an immersive gesture surface. */
@Composable
internal fun TripMap(details: TripDetails, onPlace: (String) -> Unit) {
    val points = details.analysis.points
    val timeline = rememberSaveable(details.trip.id, saver = TripTimeline.saver(points)) { TripTimeline(points) }
    val app = LocalContext.current.applicationContext as BlackboxApplication
    val selected = app.settings.state.collectAsStateWithLifecycle().value.mapSource
    val file by app.maps.archive.collectAsStateWithLifecycle()
    var full by rememberSaveable { mutableStateOf(false) }
    val density = LocalDensity.current
    var chartHeight by remember { mutableStateOf(380.dp) }
    var speed by rememberSaveable { mutableStateOf(false) }
    var failed by remember(selected) { mutableStateOf(false) }
    val available = when (selected) {
        MapSource.LOCAL -> file != null
        MapSource.OPEN_FREE_MAP -> true
        MapSource.NONE -> false
    }
    val offline = if (selected == MapSource.OPEN_FREE_MAP) {
        val manager = remember { app.getSystemService(ConnectivityManager::class.java) }
        val connection = remember { manager?.mapConnectivity() }
        val initial = remember { manager?.canLoadMap() == true }
        connection?.collectAsStateWithLifecycle(initialValue = initial)?.value != true
    } else false
    val source = if (available && !failed && !offline) selected else MapSource.NONE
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
    val online = source == MapSource.OPEN_FREE_MAP
    val month by produceState<String?>(null, source, file) {
        value = if (source == MapSource.LOCAL) app.maps.snapshotTime()?.let(snapshotMonth::format) else null
    }
    val surface: @Composable (Modifier) -> Unit = { modifier ->
        if (style == null) Spacer(modifier)
        else Box(modifier) {
            MapSurface(details, timeline, style, speed, online, full, onPlace) { failed = true }
            if (!full) {
                val open = stringResource(R.string.map_full)
                Box(
                    Modifier.matchParentSize().semantics { contentDescription = open }
                        .satinClick { full = true },
                ) {
                    InstrumentIcon(
                        Symbol.EXPAND, colors.onBackground,
                        Modifier.align(Alignment.TopEnd).padding(10.dp)
                            .background(colors.background.copy(alpha = 0.84f), CircleShape).padding(11.dp),
                    )
                }
            } else {
                val mode = stringResource(if (speed) R.string.map_one_color else R.string.map_by_speed)
                Box(
                    Modifier.align(Alignment.TopEnd).padding(8.dp).size(48.dp)
                        .clip(CircleShape).background(if (speed) colors.primary else colors.background.copy(alpha = 0.88f))
                        .semantics { contentDescription = mode }
                        .satinClick { speed = !speed },
                    contentAlignment = Alignment.Center,
                ) {
                    InstrumentIcon(Symbol.DIAL, if (speed) colors.onPrimary else colors.onBackground)
                }
            }
            AnimatedVisibility(
                speed, Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 8.dp, end = 60.dp),
                enter = fadeIn(tween(SatinMotion.RESPONSE)), exit = fadeOut(tween(SatinMotion.FADE_OUT)),
            ) {
                SpeedLegend()
            }
            val credit = buildAnnotatedString {
                if (source == MapSource.NONE) append(attribution)
                else withLink(LinkAnnotation.Url("https://www.openstreetmap.org/copyright")) {
                    append(attribution)
                    if (source == MapSource.LOCAL) month?.let { append(" $it") }
                }
            }
            BasicText(
                credit,
                Modifier.align(Alignment.BottomStart)
                    .background(colors.background.copy(alpha = 0.8f), RoundedCornerShape(topEnd = 7.dp))
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                style = caption.copy(fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 0.sp),
            )
        }
    }
    if (full) {
        Dialog(onDismissRequest = { full = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            BoxWithConstraints(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
                val controls: @Composable (Modifier) -> Unit = { modifier ->
                    Column(modifier.panelEntrance().verticalScroll(rememberScrollState())) {
                        TripCharts(details, timeline, atlas = true)
                        TripAction(stringResource(R.string.map_close), Modifier.padding(horizontal = 12.dp)) { full = false }
                    }
                }
                if (maxWidth > maxHeight) {
                    Row(Modifier.fillMaxSize()) {
                        surface(Modifier.weight(1f).fillMaxSize())
                        controls(Modifier.weight(1f))
                    }
                } else {
                    val limit = maxHeight * 0.62f
                    Column(Modifier.fillMaxSize()) {
                        surface(Modifier.fillMaxWidth().weight(1f))
                        controls(Modifier.fillMaxWidth().heightIn(max = limit))
                    }
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth()) {
        val preview = Modifier.fillMaxWidth().height(228.dp).clip(RikkaTheme.shapes.lg)
        if (full) Spacer(preview) else surface(preview)
        if (failed && !offline) {
            TripAction(stringResource(R.string.map_retry)) { failed = false }
        }
        if (full) {
            Spacer(Modifier.height(chartHeight))
        } else {
            Box(Modifier.onSizeChanged { chartHeight = with(density) { it.height.toDp() } }) {
                TripCharts(details, timeline, atlas = false)
            }
        }
    }
}

/** Binds the native view to the navigation entry and fits the route after layout. */
@Composable
private fun MapSurface(
    details: TripDetails,
    timeline: TripTimeline,
    json: String,
    speed: Boolean,
    online: Boolean,
    interactive: Boolean,
    onPlace: (String) -> Unit,
    onUnavailable: () -> Unit,
) {
    val route = details.route
    val bounds = route.bounds ?: return
    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current
    key(route, json, interactive, owner) {
        var active by remember { mutableStateOf<MapLibreMap?>(null) }
        val scope = rememberCoroutineScope()
        var showFit by remember { mutableStateOf(false) }
        if (online && active == null) {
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
                    map.uiSettings.setAllGesturesEnabled(interactive)
                    map.uiSettings.isCompassEnabled = false
                    var lookup: Job? = null
                    map.addOnCameraMoveStartedListener { reason ->
                        if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) showFit = true
                    }
                    map.setStyle(Style.Builder().fromJson(json)) { style ->
                        style.addRoute(route, speed)
                        if (interactive) map.addOnMapClickListener { location ->
                            val radius = map.projection.getMetersPerPixelAtLatitude(location.latitude) *
                                resources.displayMetrics.density * 24
                            lookup?.cancel()
                            val selection = timeline.cursor
                            lookup = scope.launch {
                                val time = withContext(Dispatchers.Default) {
                                    nearestTime(details.analysis.points, location, radius, selection)
                                }
                                if (time != null && timeline.cursor == selection) {
                                    timeline.interrupt()
                                    timeline.seek(time)
                                }
                            }
                            true
                        }
                        post {
                            if (!isAttachedToWindow) return@post
                            map.moveCamera(routeCamera(bounds, this))
                            if (json != EMPTY_STYLE) {
                                resolveStartPlace(style, details.analysis.points.first(), online, onPlace)
                            }
                            active = map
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
        Box(Modifier.fillMaxSize()) {
            AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
            active?.let { map ->
                LaunchedEffect(map, speed) {
                    map.style?.getLayerAs<LineLayer>("track")?.setProperties(routeColor(speed))
                }
                SelectionMarker(map, timeline, view)
                if (showFit) TripAction(
                    stringResource(R.string.map_fit),
                    Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 36.dp)
                        .background(blackboxColors.background.copy(alpha = 0.9f), RikkaTheme.shapes.lg)
                        .padding(horizontal = 12.dp),
                ) {
                    showFit = false
                    val camera = routeCamera(bounds, view)
                    if (ValueAnimator.areAnimatorsEnabled()) map.easeCamera(camera, SatinMotion.PAGE)
                    else map.moveCamera(camera)
                }
            }
        }
    }
}

/** Fits the route with room for markers in a short split-screen viewport. */
private fun routeCamera(bounds: LatLngBounds, view: MapView) =
    if (bounds.latitudeSpan < 0.0005 && bounds.longitudeSpan < 0.0005) {
        CameraUpdateFactory.newLatLngZoom(bounds.center, 16.0)
    } else {
        val padding = minOf((32 * view.resources.displayMetrics.density).toInt(), view.height / 4, view.width / 4)
        CameraUpdateFactory.newLatLngBounds(bounds, padding)
    }

/** Changes only the line paint so the camera and local tiles stay in place. */
private fun routeColor(speed: Boolean) = if (speed) {
    PropertyFactory.lineColor(Expression.toColor(Expression.get("color")))
} else {
    PropertyFactory.lineColor(blackboxColors.primary.toArgb())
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
            routeColor(speed),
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
