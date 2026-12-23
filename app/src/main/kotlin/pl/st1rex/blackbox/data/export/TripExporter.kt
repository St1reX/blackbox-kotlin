package pl.st1rex.blackbox.data.export

import java.io.OutputStream
import java.io.Writer
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import pl.st1rex.blackbox.data.TripRepository
import pl.st1rex.blackbox.domain.analysis.RoutePoint
import pl.st1rex.blackbox.domain.analysis.TripAnalysis
import pl.st1rex.blackbox.tracking.gps.GpsSample

internal enum class ExportFormat(val extension: String, val mimeType: String) {
    GPX("gpx", "application/gpx+xml"),
    CSV("csv", "text/csv"),
}

/** Streams one closed trip to the caller's document on the IO dispatcher. */
internal class TripExporter(private val repository: TripRepository) {
    /** Reports progress by percentage and leaves completion to the caller after close. */
    suspend fun write(
        output: OutputStream,
        format: ExportFormat,
        id: UUID,
        analysis: TripAnalysis,
        progress: (Int) -> Unit,
    ) {
        val total = if (format == ExportFormat.GPX) analysis.points.size else analysis.sampleCount
        require(total > 0)
        val context = currentCoroutineContext()
        var written = 0
        var percent = 0

        /** Checks cancellation even between adjacent rows of the same Room page. */
        fun advance() {
            context.ensureActive()
            written++
            val next = (written * 100L / total).toInt()
            if (next != percent && next < 100) progress(next)
            percent = next
        }

        val writer = output.bufferedWriter(Charsets.UTF_8)
        when (format) {
            ExportFormat.GPX -> writer.writeGpx(id, analysis.points, ::advance)
            ExportFormat.CSV -> {
                writer.write(CSV_HEADER)
                repository.forEachSample(id) { sample ->
                    writer.writeRow(id, sample)
                    advance()
                }
            }
        }
        check(written == total)
        writer.flush()
    }
}

private const val CSV_HEADER = "tripId,timestampUtcMs,elapsedRealtimeNs,latitudeDegrees,longitudeDegrees," +
    "altitudeMeters,speedMps,bearingDegrees,horizontalAccuracyMeters,verticalAccuracyMeters," +
    "speedAccuracyMps,bearingAccuracyDegrees\r\n"

/** Only UUID and numeric fields are emitted. Empty cells preserve absent measurements. */
private fun Writer.writeRow(id: UUID, sample: GpsSample) {
    val fields = listOf(
        id, sample.timestampUtcMs, sample.elapsedRealtimeNs, sample.latitudeDegrees, sample.longitudeDegrees,
        sample.altitudeMeters, sample.speedMps, sample.bearingDegrees, sample.horizontalAccuracyMeters,
        sample.verticalAccuracyMeters, sample.speedAccuracyMps, sample.bearingAccuracyDegrees,
    )
    write(fields.joinToString(",", postfix = "\r\n") { it?.toString().orEmpty() })
}

/** Uses full analysis points and starts a fresh track segment at every route break. */
private fun Writer.writeGpx(id: UUID, points: List<RoutePoint>, advance: () -> Unit) {
    write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
    write("<gpx xmlns=\"http://www.topografix.com/GPX/1/1\" version=\"1.1\" creator=\"BLACKBOX\">\n")
    write("<trk><name>BLACKBOX $id</name>\n<trkseg>\n")
    points.forEachIndexed { index, point ->
        if (index > 0 && point.segmentSpeedMps == null) write("</trkseg>\n<trkseg>\n")
        val lon = if (point.longitude == 180.0) -180.0 else point.longitude
        write("<trkpt lat=\"${point.latitude.decimal()}\" lon=\"${lon.decimal()}\">")
        point.altitudeMeters?.let { write("<ele>${it.decimal()}</ele>") }
        write("<time>${Instant.ofEpochMilli(point.utcMs)}</time></trkpt>\n")
        advance()
    }
    write("</trkseg>\n</trk>\n</gpx>\n")
}

/** GPX decimal values cannot use scientific notation. */
private fun Double.decimal(): String = BigDecimal.valueOf(this).toPlainString()
