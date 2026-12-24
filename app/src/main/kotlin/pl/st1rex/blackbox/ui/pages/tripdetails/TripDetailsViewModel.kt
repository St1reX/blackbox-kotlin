package pl.st1rex.blackbox.ui.pages.tripdetails

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.data.export.ExportFormat
import pl.st1rex.blackbox.data.export.TripExporter
import pl.st1rex.blackbox.data.local.CompletedTrip
import pl.st1rex.blackbox.domain.analysis.TripAnalysis
import pl.st1rex.blackbox.domain.analysis.TripAnalyzer

internal class TripDetails(val trip: CompletedTrip, val analysis: TripAnalysis) {
    val route = mapRoute(analysis)
    val catalog = analysis.stops.filter { it.durationNs > 60_000_000_000L }
    val speed = ChartSeries(analysis.points, altitude = false)
    val altitude = ChartSeries(analysis.points, altitude = true)
    val gaps = buildList {
        val points = analysis.points
        if (points.size < 2) return@buildList
        val origin = points.first().elapsedNs
        val span = (points.last().elapsedNs - origin).toDouble()
        for (i in 1 until points.size) {
            if (points[i].segmentSpeedMps == null) {
                val start = (points[i - 1].elapsedNs - origin) / span
                val width = (points[i].elapsedNs - points[i - 1].elapsedNs) / span
                add(TimeWindow(start, width))
            }
        }
    }
}

internal sealed interface ExportState {
    data class Writing(val percent: Int) : ExportState
    data class Saved(val format: ExportFormat, val fileName: String?) : ExportState
    data object PickerFailed : ExportState
    data object Failed : ExportState
    data object Cancelled : ExportState
}

/** Keeps completed analysis across rotations and cancels work when leaving the trip. */
internal class TripDetailsViewModel(id: UUID, repository: TripRepository) : ViewModel() {
    private val result = MutableStateFlow<Result<TripDetails?>?>(null)
    val state = result.asStateFlow()
    private val exporter = TripExporter(repository)
    private val exportStatus = MutableStateFlow<ExportState?>(null)
    val exportState = exportStatus.asStateFlow()
    private var exportJob: Job? = null

    /** Clears the previous message when opening a new document picker. */
    fun prepareExport() {
        if (exportJob?.isCompleted != false) exportStatus.value = null
    }

    /** Handles devices without a usable document provider. */
    fun pickerFailed() {
        exportStatus.value = ExportState.PickerFailed
    }

    /** Waits for analysis if Android recreated the trip screen while the picker was open. */
    fun export(resolver: ContentResolver, uri: Uri, format: ExportFormat) {
        if (exportJob?.isCompleted == false) return
        exportStatus.value = ExportState.Writing(0)
        exportJob = viewModelScope.launch {
            try {
                val details = checkNotNull(state.filterNotNull().first().getOrThrow())
                val fileName = withContext(Dispatchers.IO) {
                    checkNotNull(resolver.openOutputStream(uri, "w")).use { stream ->
                        exporter.write(stream, format, details.trip.id, details.analysis) {
                            exportStatus.value = ExportState.Writing(it)
                        }
                    }
                    // A provider can rename the document or omit its display name.
                    runCatching {
                        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) cursor.getString(0) else null
                        }
                    }.getOrNull()
                }
                exportStatus.value = ExportState.Saved(format, fileName)
            } catch (cancelled: CancellationException) {
                exportStatus.value = ExportState.Cancelled
                throw cancelled
            } catch (_: Exception) {
                exportStatus.value = ExportState.Failed
            }
        }
    }

    /** Stops further reads and closes the selected output stream. */
    fun cancelExport() {
        exportJob?.cancel()
    }

    init {
        viewModelScope.launch(Dispatchers.Default) {
            result.value = try {
                Result.success(repository.read(id)?.let { trip ->
                    val analyzer = TripAnalyzer(trip.startedAtUtcMs, trip.endedAtUtcMs, trip.interrupted)
                    repository.forEachSample(id, analyzer::add)
                    val analysis = analyzer.finish()
                    TripDetails(trip, analysis)
                })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
        }
    }
}
