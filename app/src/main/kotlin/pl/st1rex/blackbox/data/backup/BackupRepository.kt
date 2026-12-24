package pl.st1rex.blackbox.data.backup

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.room.withTransaction
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pl.st1rex.blackbox.data.local.BlackboxDatabase
import pl.st1rex.blackbox.data.settings.SettingsRepository
import pl.st1rex.blackbox.tracking.RecorderConfig

private const val PAYLOAD = "blackbox.bin"
private const val MANIFEST = "manifest.json"
private const val VERSION = 2
private const val MAX_BYTES = 8L * 1024 * 1024 * 1024

private data class BackupHeader(val version: Int, val trips: Int)

internal data class RestoreResult(val added: Int, val skipped: Int, val settingsFailed: Boolean)

/** Uses document streams for external files and never extracts archive paths to disk. */
internal class BackupRepository(
    private val context: Context,
    private val database: BlackboxDatabase,
    private val settings: SettingsRepository,
) {
    private val dao = database.trips()

    /** Writes a consistent database snapshot and a digest covering settings and all records. */
    suspend fun create(uri: Uri): Int = withContext(Dispatchers.IO) {
        val options = settings.snapshot()
        val digest = MessageDigest.getInstance("SHA-256")
        val output = checkNotNull(context.contentResolver.openOutputStream(uri, "w"))
        ZipOutputStream(output.buffered()).use { zip ->
            val payload = ZipEntry(PAYLOAD)
            zip.putNextEntry(payload)
            val data = DataOutputStream(DigestOutputStream(zip, digest).buffered())
            val count = database.withTransaction {
                data.writeRecords(dao, options)
            }
            zip.closeEntry()
            require(payload.size in 1L..MAX_BYTES && payload.compressedSize <= MAX_BYTES - 4096)
            val manifest = JSONObject()
                .put("format", "BLACKBOX")
                .put("version", VERSION)
                .put("createdUtcMs", System.currentTimeMillis())
                .put("trips", count)
                .put("sha256", Base64.encodeToString(digest.digest(), Base64.NO_WRAP))
            zip.putNextEntry(ZipEntry(MANIFEST))
            zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            count
        }
    }

    /** Stages a private immutable copy so validation and import read the same document. */
    suspend fun restore(uri: Uri, includeSettings: Boolean): RestoreResult = withContext(Dispatchers.IO) {
        val file = File(context.cacheDir, "restore.part")
        try {
            stage(uri, file)
            val summary = ZipFile(file).use { zip ->
                val expected = validate(zip)
                DataInputStream(zip.getInputStream(zip.getEntry(PAYLOAD)).buffered()).use { data ->
                    database.withTransaction {
                        check(dao.openTrips().isEmpty())
                        data.readRecords(dao, expected.trips, expected.version)
                    }
                }
            }
            // DataStore has its own transaction. A failed preference write can be retried safely.
            val failed = try {
                if (includeSettings) settings.restore(summary.options)
                false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                true
            }
            RestoreResult(summary.added, summary.skipped, failed)
        } finally {
            file.delete()
        }
    }

    /** Bounds local staging and leaves the recorder's storage reserve untouched. */
    private suspend fun stage(uri: Uri, file: File) {
        val limit = minOf(MAX_BYTES, context.cacheDir.usableSpace - RecorderConfig.STORAGE_RESERVE_BYTES)
        checkNotNull(context.contentResolver.openInputStream(uri)).use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val n = input.read(buffer)
                    if (n < 0) break
                    total += n
                    require(total <= limit)
                    output.write(buffer, 0, n)
                }
            }
        }
    }

    /** Validates both entries, version, lengths and digest before starting a Room transaction. */
    private suspend fun validate(zip: ZipFile): BackupHeader {
        require(zip.size() == 2)
        val header = requireNotNull(zip.getEntry(MANIFEST))
        require(header.size in 1L..4096L)
        val bytes = ByteArray(header.size.toInt())
        DataInputStream(zip.getInputStream(header)).use {
            it.readFully(bytes)
            require(it.read() == -1)
        }
        require(CRC32().apply { update(bytes) }.value == header.crc)
        val manifest = JSONObject(bytes.toString(Charsets.UTF_8))
        val version = manifest.get("version") as Int
        require(manifest.getString("format") == "BLACKBOX" && version in 1..VERSION)
        val entry = requireNotNull(zip.getEntry(PAYLOAD))
        require(entry.size in 1L..MAX_BYTES)
        val digest = MessageDigest.getInstance("SHA-256")
        val crc = CRC32()
        zip.getInputStream(entry).use { input ->
            val buffer = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                currentCoroutineContext().ensureActive()
                val n = input.read(buffer)
                if (n < 0) break
                total += n
                require(total <= entry.size)
                digest.update(buffer, 0, n)
                crc.update(buffer, 0, n)
            }
            require(total == entry.size && crc.value == entry.crc)
        }
        require(manifest.getString("sha256") == Base64.encodeToString(digest.digest(), Base64.NO_WRAP))
        return BackupHeader(version, manifest.get("trips") as Int)
    }
}
