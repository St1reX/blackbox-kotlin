package pl.st1rex.blackbox.data.maps

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pl.st1rex.blackbox.tracking.RecorderConfig

enum class MapSource { LOCAL, OPEN_FREE_MAP, NONE }

/** Stores the presentation preference separately from the private local map copy. */
class MapRepository(private val context: Context) {
    private val preferences = context.getSharedPreferences("maps", Context.MODE_PRIVATE)
    private val selected = MutableStateFlow(
        MapSource.entries.find { it.name == preferences.getString("source", null) } ?: MapSource.LOCAL,
    )
    val source = selected.asStateFlow()
    private val file = File(context.filesDir, "basemap.pmtiles")
    private val installed = MutableStateFlow(file.takeIf { it.isFile })
    val archive = installed.asStateFlow()
    private val lock = Mutex()

    /** Saves an explicit choice without opening a connection or modifying the archive. */
    fun select(value: MapSource) {
        preferences.edit().putString("source", value.name).apply()
        selected.value = value
    }

    /** Stages a cancellable copy and preserves the existing map until validation succeeds. */
    suspend fun install(uri: Uri, onProgress: (Long) -> Unit) = withContext(Dispatchers.IO) {
        lock.withLock {
            val temp = File(context.filesDir, "basemap.part")
            try {
                requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                    temp.outputStream().buffered().use { output ->
                        val buffer = ByteArray(256 * 1024)
                        var bytes = 0L
                        var nextCheck = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            if (bytes >= nextCheck) {
                                check(temp.usableSpace > RecorderConfig.STORAGE_RESERVE_BYTES + 16 * 1024 * 1024)
                                nextCheck = bytes + 8 * 1024 * 1024
                                onProgress(bytes)
                            }
                            output.write(buffer, 0, count)
                            bytes += count
                        }
                    }
                }
                validate(temp)
                currentCoroutineContext().ensureActive()
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                installed.value = file
            } finally {
                temp.delete()
            }
        }
    }

    /** Removes only the private map copy, leaving the original document intact. */
    suspend fun remove() = withContext(Dispatchers.IO) {
        lock.withLock {
            Files.deleteIfExists(file.toPath())
            installed.value = null
        }
    }

    /** Checks PMTiles v3 offsets, MVT tile type and the layers used by the local style. */
    private fun validate(candidate: File) {
        RandomAccessFile(candidate, "r").use { input ->
            val header = ByteBuffer.wrap(ByteArray(127).also { input.readFully(it) }).order(ByteOrder.LITTLE_ENDIAN)
            require(String(header.array(), 0, 7, Charsets.US_ASCII) == "PMTiles" && header.get(7).toInt() == 3)
            require(header.get(99).toInt() == 1)
            for (offset in listOf(8, 24, 40, 56)) {
                val start = header.getLong(offset)
                val size = header.getLong(offset + 8)
                require(start >= 0 && size >= 0 && start <= input.length() - size)
                if (offset != 40) require(start >= 127 && size > 0)
            }
            val length = header.getLong(32)
            require(length in 1..4_194_304L)
            input.seek(header.getLong(24))
            val raw = ByteArray(length.toInt()).also { input.readFully(it) }.inputStream()
            val stream = when (header.get(97).toInt()) {
                1 -> raw
                2 -> GZIPInputStream(raw)
                else -> error("Unsupported PMTiles metadata compression")
            }
            val json = stream.bufferedReader().use { reader ->
                val result = StringBuilder()
                val block = CharArray(8192)
                while (true) {
                    val count = reader.read(block)
                    if (count < 0) break
                    require(result.length + count <= 4_194_304)
                    result.append(block, 0, count)
                }
                JSONObject(result.toString())
            }
            val layers = json.getJSONArray("vector_layers")
            val names = (0 until layers.length()).map { layers.getJSONObject(it).getString("id") }
            require("roads" in names && "water" in names)
        }
    }
}
