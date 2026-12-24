package pl.st1rex.blackbox.ui.pages.tripdetails

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import pl.st1rex.blackbox.R
import pl.st1rex.blackbox.data.export.ExportFormat
import pl.st1rex.blackbox.ui.components.Caption
import pl.st1rex.blackbox.ui.components.InstrumentIcon
import pl.st1rex.blackbox.ui.components.Notice
import pl.st1rex.blackbox.ui.components.OrbitRing
import pl.st1rex.blackbox.ui.components.OrbitSheet
import pl.st1rex.blackbox.ui.components.PanelTitle
import pl.st1rex.blackbox.ui.components.SatinAction
import pl.st1rex.blackbox.ui.components.SatinChoice
import pl.st1rex.blackbox.ui.components.SatinMotion
import pl.st1rex.blackbox.ui.components.SatinRow
import pl.st1rex.blackbox.ui.components.ScreenContent
import pl.st1rex.blackbox.ui.components.Symbol
import pl.st1rex.blackbox.ui.components.distanceLabel
import pl.st1rex.blackbox.ui.components.formatDuration
import pl.st1rex.blackbox.ui.components.satinGradient
import zed.rainxch.rikkaui.foundation.RikkaTheme

private val fileTime = DateTimeFormatter.ofPattern("uuuuMMdd_HHmmss'Z'", Locale.ROOT).withZone(ZoneOffset.UTC)

/** Keeps the launcher and progress dialog alive independently of lazy list composition. */
@Composable
internal fun rememberTripExport(
    id: UUID,
    model: TripDetailsViewModel,
    details: TripDetails?,
    place: String?,
): () -> Unit {
    val resolver = LocalContext.current.applicationContext.contentResolver
    var open by rememberSaveable(id) { mutableStateOf(false) }
    var selected by rememberSaveable(id) { mutableStateOf(ExportFormat.GPX) }
    var pending by rememberSaveable(id) { mutableStateOf<ExportFormat?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val format = pending
        pending = null
        if (result.resultCode == Activity.RESULT_OK && format != null) {
            val uri = result.data?.data
            if (uri == null) model.pickerFailed() else model.export(resolver, uri, format)
        }
    }
    val state by model.exportState.collectAsStateWithLifecycle()
    if (open && details != null && details.analysis.sampleCount > 0) {
        val format = if (details.analysis.points.isEmpty()) ExportFormat.CSV else selected
        val writing = state is ExportState.Writing
        val close = { if (model.exportState.value !is ExportState.Writing) open = false }
        val stamp = fileTime.format(Instant.ofEpochMilli(details.trip.startedAtUtcMs))
        val name = "BLACKBOX_${stamp}_${id.toString().take(8)}.${format.extension}"

        /** Requests a fresh local document, including on retry after a partial write. */
        fun choose() {
            if (pending != null || writing) return
            pending = format
            model.prepareExport()
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(format.mimeType)
                .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
                .putExtra(Intent.EXTRA_TITLE, name)
            try {
                picker.launch(intent)
            } catch (_: ActivityNotFoundException) {
                pending = null
                model.pickerFailed()
            } catch (_: SecurityException) {
                pending = null
                model.pickerFailed()
            }
        }

        Dialog(
            onDismissRequest = close,
            properties = DialogProperties(dismissOnBackPress = !writing, dismissOnClickOutside = false, usePlatformDefaultWidth = false),
        ) {
            Box(Modifier.fillMaxSize().background(RikkaTheme.colors.background).safeDrawingPadding()) {
                AnimatedContent(
                    state, contentKey = { it?.javaClass },
                    transitionSpec = { fadeIn(tween(SatinMotion.RESPONSE)) togetherWith fadeOut(tween(SatinMotion.FADE_OUT)) },
                    label = "Export phase",
                ) { phase ->
                    ScreenContent(stringResource(R.string.export_title), if (phase is ExportState.Writing) null else close, orbit = true) {
                        when (phase) {
                            null -> {
                                ExportSummary(details, place)
                                OrbitSheet {
                                    PanelTitle(stringResource(R.string.export_format))
                                    Crossfade(format, animationSpec = tween(SatinMotion.RESPONSE), label = "Format description") { choice ->
                                        val note = if (choice == ExportFormat.GPX) R.string.export_route_note else R.string.export_csv_note
                                        Caption(stringResource(note), Modifier.padding(top = 6.dp, bottom = 12.dp))
                                    }
                                    val route = details.analysis.points.isNotEmpty()
                                    if (!route) Notice(stringResource(R.string.export_raw_only))
                                    Column(Modifier.selectableGroup()) {
                                        SatinChoice(Symbol.ROUTE, "GPX", stringResource(R.string.export_gpx),
                                            format == ExportFormat.GPX, route) { selected = ExportFormat.GPX }
                                        SatinChoice(Symbol.TABLE, "CSV", stringResource(R.string.export_csv),
                                            format == ExportFormat.CSV) { selected = ExportFormat.CSV }
                                    }
                                    SatinAction(stringResource(R.string.export_save, format.name),
                                        enabled = pending == null, symbol = Symbol.EXPORT, onClick = ::choose)
                                    Caption(stringResource(R.string.export_private), Modifier.fillMaxWidth().padding(top = 10.dp), true)
                                }
                            }
                            is ExportState.Writing -> {
                                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    OrbitRing("${phase.percent}%", phase.percent / 100f, format.name)
                                    PanelTitle(stringResource(R.string.export_writing, format.name))
                                    Caption(name, Modifier.padding(top = 12.dp), true)
                                }
                                OrbitSheet { SatinAction(stringResource(R.string.export_cancel), primary = false, onClick = model::cancelExport) }
                            }
                            else -> ExportResult(phase, close, model::prepareExport, ::choose)
                        }
                    }
                }
            }
        }
    }
    return {
        model.prepareExport()
        open = true
    }
}

/** Identifies the selected trip without guessing a location or an end time. */
@Composable
private fun ExportSummary(details: TripDetails, place: String?) {
    val stats = details.analysis.statistics
    val date = Instant.ofEpochMilli(details.trip.startedAtUtcMs).atZone(ZoneId.systemDefault())
    val title = if (details.analysis.points.isEmpty()) stringResource(R.string.export_no_route)
        else listOfNotNull(place, stats.distanceMeters?.let { distanceLabel(it) }).joinToString(" · ")
            .ifEmpty { stringResource(R.string.map_title) }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)
            .background(satinGradient, RoundedCornerShape(23.dp)).padding(19.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { PanelTitle(title) }
            InstrumentIcon(Symbol.ROUTE)
        }
        Caption(tripDate.format(date) + " · " + tripHours(details), Modifier.padding(top = 6.dp, bottom = 12.dp))
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Caption(stats.durationMs?.let { formatDuration(it).removePrefix("00:") } ?: "—")
            Caption(stringResource(R.string.export_samples, details.analysis.sampleCount))
        }
    }
}

/** Distinguishes picker failures from incomplete documents and allows a fresh destination. */
@Composable
private fun ColumnScope.ExportResult(state: ExportState, close: () -> Unit, formats: () -> Unit, retry: () -> Unit) {
    val saved = state as? ExportState.Saved
    val colors = RikkaTheme.colors
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).background(colors.secondary, RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
            InstrumentIcon(if (saved != null) Symbol.CHECK else Symbol.ALERT,
                if (saved != null) colors.success else colors.warning, Modifier.size(30.dp))
        }
        Spacer(Modifier.height(16.dp))
        if (saved != null) {
            PanelTitle(stringResource(R.string.export_saved, saved.format.name))
            saved.fileName?.let { SatinRow(Symbol.FOLDER, it) }
        } else {
            PanelTitle(stringResource(if (state == ExportState.Cancelled) R.string.export_interrupted else R.string.export_problem))
            val text = when (state) {
                ExportState.PickerFailed -> R.string.export_picker_failed
                ExportState.Cancelled -> R.string.export_cancelled
                else -> R.string.export_failed
            }
            Caption(stringResource(text), Modifier.padding(top = 12.dp), true)
        }
    }
    OrbitSheet {
        if (saved != null) SatinAction(stringResource(R.string.action_done), onClick = close)
        else {
            SatinAction(stringResource(R.string.export_retry), onClick = retry)
            SatinAction(stringResource(R.string.export_formats), primary = false, onClick = formats)
        }
    }
}
