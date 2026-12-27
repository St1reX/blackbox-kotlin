package pl.st1rex.blackbox.data.backup

import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.UUID
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import pl.st1rex.blackbox.data.local.AccelerationRun
import pl.st1rex.blackbox.data.local.EventEntity
import pl.st1rex.blackbox.data.local.GpsSampleEntity
import pl.st1rex.blackbox.data.local.MotionBlock
import pl.st1rex.blackbox.data.local.TripDao
import pl.st1rex.blackbox.data.local.TripEntity
import pl.st1rex.blackbox.data.maps.MapSource
import pl.st1rex.blackbox.data.settings.AppSettings
import pl.st1rex.blackbox.domain.analysis.BLOCK_BYTES
import pl.st1rex.blackbox.domain.analysis.RunMode
import pl.st1rex.blackbox.domain.analysis.readMotion
import pl.st1rex.blackbox.tracking.gps.GpsSample

private const val PAGE = 512
private const val MAX_TRIPS = 500_000

internal data class ImportSummary(val added: Int, val skipped: Int, val options: AppSettings)

/** Preserves UUID bits independently of the Room type converter. */
private fun DataOutputStream.uuid(id: UUID) {
    writeLong(id.mostSignificantBits)
    writeLong(id.leastSignificantBits)
}

/** Reassembles the two halves in network byte order. */
private fun DataInputStream.uuid() = UUID(readLong(), readLong())

/** Rejects noncanonical boolean values in untrusted archives. */
private fun DataInputStream.flag() = readUnsignedByte().also { require(it <= 1) } == 1

/** Records presence separately so zero and missing measurements remain distinct. */
private fun DataOutputStream.optional(value: Float?) {
    writeBoolean(value != null)
    if (value != null) writeFloat(value)
}

/** Reads one nullable single-precision measurement. */
private fun DataInputStream.optional(): Float? = if (flag()) readFloat() else null

/** Encodes the original fix without applying route or speed filters. */
private fun DataOutputStream.fix(sample: GpsSample) {
    writeLong(sample.timestampUtcMs)
    writeLong(sample.elapsedRealtimeNs)
    writeDouble(sample.latitudeDegrees)
    writeDouble(sample.longitudeDegrees)
    writeBoolean(sample.altitudeMeters != null)
    sample.altitudeMeters?.let(::writeDouble)
    optional(sample.speedMps)
    optional(sample.bearingDegrees)
    optional(sample.horizontalAccuracyMeters)
    optional(sample.verticalAccuracyMeters)
    optional(sample.speedAccuracyMps)
    optional(sample.bearingAccuracyDegrees)
}

/** Decodes all raw fields in the version-one order. */
private fun DataInputStream.fix() = GpsSample(
    timestampUtcMs = readLong(),
    elapsedRealtimeNs = readLong(),
    latitudeDegrees = readDouble(),
    longitudeDegrees = readDouble(),
    altitudeMeters = if (flag()) readDouble() else null,
    speedMps = optional(),
    bearingDegrees = optional(),
    horizontalAccuracyMeters = optional(),
    verticalAccuracyMeters = optional(),
    speedAccuracyMps = optional(),
    bearingAccuracyDegrees = optional(),
)

/** Streams closed sessions and checks each sample count against the same Room snapshot. */
internal suspend fun DataOutputStream.writeRecords(dao: TripDao, options: AppSettings): Int {
    writeUTF(options.mapSource.name)
    writeBoolean(options.confirmStop)
    writeBoolean(options.keepScreenOn)
    writeInt(options.batteryWarningPercent)
    writeInt(options.storageWarningMb)
    writeInt(options.gpsLossSeconds)
    writeBoolean(options.recordMotion)
    val trips = dao.allTrips()
    require(trips.size <= MAX_TRIPS)
    writeInt(trips.size)
    for (trip in trips) {
        uuid(trip.id)
        writeLong(trip.startedAtUtcMs)
        writeLong(checkNotNull(trip.endedAtUtcMs))
        val events = dao.events(trip.id)
        writeInt(events.size)
        for (event in events) {
            uuid(event.id)
            writeLong(event.timestampUtcMs)
            writeUTF(event.type)
        }
        var remaining = dao.sampleCount(trip.id)
        writeInt(remaining)
        var after = Long.MIN_VALUE
        while (remaining > 0) {
            val page = dao.samplePage(trip.id, after, PAGE)
            check(page.size in 1..remaining)
            for (row in page) fix(row.sample)
            after = page.last().sample.elapsedRealtimeNs
            remaining -= page.size
        }
        writeMeasurements(dao, trip.id)
    }
    flush()
    return trips.size
}

/** Checks record structure and merges missing UUIDs without changing existing trips. */
internal suspend fun DataInputStream.readRecords(dao: TripDao, expected: Int, version: Int): ImportSummary {
    val options = AppSettings(
        mapSource = MapSource.valueOf(readUTF()),
        confirmStop = flag(),
        keepScreenOn = flag(),
        batteryWarningPercent = readInt().also { require(it in AppSettings.batteryOptions) },
        storageWarningMb = readInt().also { require(it in AppSettings.storageOptions) },
        gpsLossSeconds = if (version == 1) 5 else readInt().also { require(it in AppSettings.gpsLossOptions) },
        recordMotion = version >= 3 && flag(),
    )
    val count = readInt()
    require(count in 0..MAX_TRIPS && count == expected)
    val ids = HashSet<UUID>()
    var added = 0
    repeat(count) {
        val id = uuid()
        require(ids.add(id))
        val trip = TripEntity(id, readLong(), readLong())
        val insert = dao.trip(id) == null
        if (insert) {
            dao.insertTrip(trip)
            added++
        }
        repeat(readInt().also { require(it >= 0) }) {
            currentCoroutineContext().ensureActive()
            val event = EventEntity(uuid(), id, readLong(), readUTF())
            require(event.type.isNotBlank())
            if (insert) check(dao.insertEvent(event) != -1L)
        }
        var remaining = readInt().also { require(it >= 0) }
        var after = Long.MIN_VALUE
        while (remaining > 0) {
            currentCoroutineContext().ensureActive()
            val size = minOf(remaining, PAGE)
            val rows = ArrayList<GpsSampleEntity>(size)
            repeat(size) {
                val sample = fix()
                require(sample.elapsedRealtimeNs > after)
                after = sample.elapsedRealtimeNs
                if (insert) rows.add(GpsSampleEntity(id, sample))
            }
            if (insert) dao.restoreSamples(rows)
            remaining -= size
        }
        if (version >= 3) readMeasurements(dao, id, insert, version)
    }
    require(read() == -1)
    return ImportSummary(added, count - added, options)
}

/** Streams motion pages terminated by a zero count, then the usually short list of runs. */
private suspend fun DataOutputStream.writeMeasurements(dao: TripDao, id: UUID) {
    var after = -1
    while (true) {
        val page = dao.motionPage(id, after)
        writeInt(page.size)
        if (page.isEmpty()) break
        for (block in page) {
            writeInt(block.payload.size)
            write(block.payload)
        }
        after = page.last().sequence
    }
    val runs = dao.runs(id)
    writeInt(runs.size)
    for (run in runs) {
        writeLong(run.startedAtUtcMs)
        writeLong(run.startBeforeNs)
        writeLong(run.startAfterNs)
        writeLong(run.finishBeforeNs)
        writeLong(run.finishNs)
        writeDouble(run.distanceMeters)
        writeFloat(run.worstSpeedErrorMps)
        writeUTF(run.mode.name)
    }
}

/** Validates even skipped trips and prevents results referencing absent GPS boundaries. */
private suspend fun DataInputStream.readMeasurements(dao: TripDao, id: UUID, insert: Boolean, version: Int) {
    var sequence = 0
    while (true) {
        currentCoroutineContext().ensureActive()
        val count = readInt().also { require(it in 0..128) }
        if (count == 0) break
        val blocks = ArrayList<MotionBlock>(count)
        repeat(count) {
            val payload = ByteArray(readInt().also { require(it in 1..BLOCK_BYTES) })
            readFully(payload)
            readMotion(payload)
            if (insert) blocks.add(MotionBlock(id, sequence++, payload))
        }
        if (insert) dao.insertMotion(blocks)
    }
    var last = -1L
    repeat(readInt().also { require(it >= 0) }) {
        currentCoroutineContext().ensureActive()
        val run = AccelerationRun(
            id, readLong(), readLong(), readLong(), readLong(), readLong(), readDouble(), readFloat(),
            if (version >= 4) RunMode.valueOf(readUTF()) else RunMode.ZERO_TO_100,
        )
        require(run.startBeforeNs > last && run.startBeforeNs < run.startAfterNs)
        require(run.startAfterNs <= run.finishBeforeNs && run.finishBeforeNs < run.finishNs)
        require(run.distanceMeters.isFinite() && run.distanceMeters >= 0 && run.worstSpeedErrorMps in 0f..2f)
        last = run.finishNs
        if (insert) {
            for (time in listOf(run.startBeforeNs, run.startAfterNs, run.finishBeforeNs, run.finishNs)) {
                require(dao.sample(id, time) != null)
            }
            dao.insertRun(run)
        }
    }
}
