package pl.st1rex.blackbox.data

import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import pl.st1rex.blackbox.BlackboxApplication
import pl.st1rex.blackbox.data.local.DATABASE_NAME
import pl.st1rex.blackbox.data.local.StorageCounts
import pl.st1rex.blackbox.tracking.RecorderConfig

internal data class StorageReport(
    val databaseBytes: Long,
    val mapBytes: Long,
    val freeBytes: Long,
    val counts: StorageCounts?,
)

/** Includes the SQLite sidecars and avoids scanning GPS tables on the settings page. */
internal fun BlackboxApplication.storageReports(detailed: Boolean) = flow {
    val path = getDatabasePath(DATABASE_NAME).absolutePath
    while (true) {
        val report = try {
            val counts = if (detailed) trips.counts() else null
            val bytes = listOf("", "-wal", "-shm", "-journal").sumOf { File(path + it).length() }
            Result.success(StorageReport(bytes, maps.archive.value?.length() ?: 0L, filesDir.usableSpace, counts))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
        emit(report)
        delay(RecorderConfig.RESOURCE_INTERVAL_MS)
    }
}.flowOn(Dispatchers.IO)
