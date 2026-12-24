package pl.st1rex.blackbox.data.maps

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.net.ConnectivityManager
import android.os.Build
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** Quantizes a location to a 0.005 degree grid before any provider or cache access. */
@ConsistentCopyVisibility
internal data class PlaceCell private constructor(val lat: Int, val lon: Int) {
    companion object {
        /** Drops precise coordinates, timestamps and session identifiers. */
        fun of(latitude: Double, longitude: Double) =
            PlaceCell((latitude * 200).roundToInt(), (longitude * 200).roundToInt())
    }
}

/** Resolves only requested cells and shares a single network observer across visible rows. */
internal class PlaceNames(private val context: Context) {
    private val cache by lazy { context.getSharedPreferences("place_names", Context.MODE_PRIVATE) }
    private val lock = Mutex()
    private val network = context.getSystemService(ConnectivityManager::class.java)
    private val online = network?.mapConnectivity(validated = true)
        ?.catch { emit(false) }
        ?.shareIn(
            CoroutineScope(SupervisorJob() + Dispatchers.IO),
            SharingStarted.WhileSubscribed(replayExpirationMillis = 0), replay = 1,
        )

    /** Reads cached names offline and retries missing results on reconnection or a new visit. */
    fun name(cell: PlaceCell): Flow<String> = flow {
        val key = "${cell.lat}:${cell.lon}"
        val stored = cache.getString(key, null)
        if (stored != null) {
            emit(stored)
            return@flow
        }
        if (!Geocoder.isPresent()) return@flow
        var resolved: String? = null
        online?.first { connected ->
            if (!connected) return@first false
            resolved = lock.withLock {
                cache.getString(key, null) ?: if (network?.validatedInternet() == true) {
                    lookup(cell)?.also { cache.edit().putString(key, it).apply() }
                } else null
            }
            resolved != null
        }
        resolved?.let { emit(it) }
    }.catch { error ->
        // Missing platform services or an unreadable cache must not take down the history screen.
        if (error !is RuntimeException || error is CancellationException) throw error
    }.flowOn(Dispatchers.IO)

    /** Uses the asynchronous platform API when available and keeps older blocking calls on IO. */
    @Suppress("DEPRECATION")
    private suspend fun lookup(cell: PlaceCell): String? {
        val lat = cell.lat / 200.0
        val lon = cell.lon / 200.0
        return try {
            val provider = Geocoder(context, Locale.forLanguageTag("pl-PL"))
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(8_000L) {
                    suspendCancellableCoroutine<List<Address>> { pending ->
                        provider.getFromLocation(lat, lon, 3, object : Geocoder.GeocodeListener {
                            /** Delivers the provider response to the requesting row. */
                            override fun onGeocode(addresses: MutableList<Address>) {
                                pending.resume(addresses)
                            }

                            /** Treats a provider failure as an uncached name. */
                            override fun onError(errorMessage: String?) {
                                pending.resume(emptyList())
                            }
                        })
                    }
                }
            } else provider.getFromLocation(lat, lon, 3)
            addresses?.firstNotNullOfOrNull { it.locality?.trim()?.takeIf(String::isNotEmpty) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }
}
