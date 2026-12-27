package pl.st1rex.blackbox.data.settings

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import pl.st1rex.blackbox.data.maps.MapSource

private val Context.settingsStore by preferencesDataStore(
    name = "blackbox_settings",
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(context, "onboarding", setOf("setupShown")),
            SharedPreferencesMigration(context, "maps", setOf("source")),
        )
    },
)

/** Owns one process-wide settings stream and finishes accepted writes across screen changes. */
class SettingsRepository(context: Context) {
    private val store = context.settingsStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val setup = booleanPreferencesKey("setupShown")
    private val source = stringPreferencesKey("source")
    private val confirm = booleanPreferencesKey("confirmStop")
    private val screen = booleanPreferencesKey("keepScreenOn")
    private val motion = booleanPreferencesKey("recordMotion")
    private val gpsLoss = intPreferencesKey("gpsLossSeconds")
    private val battery = intPreferencesKey("batteryWarningPercent")
    private val storage = intPreferencesKey("storageWarningMb")
    private val failure = MutableStateFlow(false)
    private val retry = Channel<Unit>()
    val failed = failure.asStateFlow()
    val state = store.data.map { preferences ->
        failure.value = false
        decode(preferences)
    }.retryWhen { error, _ ->
        if (error !is IOException) return@retryWhen false
        failure.value = true
        withTimeoutOrNull(5_000) { retry.receive() }
        true
    }.stateIn(scope, SharingStarted.Eagerly, AppSettings())

    /** Wakes a delayed read or checks storage again after a failed edit without replaying it. */
    fun retryRead() {
        if (retry.trySend(Unit).isSuccess) return
        scope.launch {
            try {
                snapshot()
                failure.value = false
            } catch (_: IOException) {
                failure.value = true
            }
        }
    }

    /** Treats unknown sources as local and rejects unsupported alert thresholds. */
    private fun decode(values: Preferences): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            setupShown = values[setup] ?: false,
            mapSource = MapSource.entries.find { it.name == values[source] } ?: defaults.mapSource,
            confirmStop = values[confirm] ?: defaults.confirmStop,
            keepScreenOn = values[screen] ?: defaults.keepScreenOn,
            recordMotion = values[motion] ?: defaults.recordMotion,
            gpsLossSeconds = values[gpsLoss]?.takeIf { it in AppSettings.gpsLossOptions } ?: defaults.gpsLossSeconds,
            batteryWarningPercent = values[battery]?.takeIf { it in AppSettings.batteryOptions }
                ?: defaults.batteryWarningPercent,
            storageWarningMb = values[storage]?.takeIf { it in AppSettings.storageOptions }
                ?: defaults.storageWarningMb,
        )
    }

    /** Updates only the requested key so concurrent edits cannot overwrite other settings. */
    private fun <T> save(key: Preferences.Key<T>, value: T) {
        scope.launch {
            try {
                store.edit { it[key] = value }
                failure.value = false
            } catch (_: IOException) {
                failure.value = true
            }
        }
    }

    /** Reads persisted preferences without falling back to the initial loading state. */
    internal suspend fun snapshot(): AppSettings = decode(store.data.first())

    /** Restores portable preferences together while retaining device onboarding. */
    internal suspend fun restore(options: AppSettings) {
        store.edit {
            it[source] = options.mapSource.name
            it[confirm] = options.confirmStop
            it[screen] = options.keepScreenOn
            it[motion] = options.recordMotion
            it[gpsLoss] = options.gpsLossSeconds
            it[battery] = options.batteryWarningPercent
            it[storage] = options.storageWarningMb
        }
    }

    /** Records that initial device setup has been presented. */
    fun markSetupShown() = save(setup, true)

    /** Changes the basemap without modifying the installed archive. */
    fun selectMap(value: MapSource) = save(source, value.name)

    /** Controls confirmation for manual stops on both surfaces. */
    fun confirmStop(enabled: Boolean) = save(confirm, enabled)

    /** Enables ordinary trip sensors without changing the mandatory measurement override. */
    fun recordMotion(enabled: Boolean) = save(motion, enabled)

    /** Enables the awake flag on the dashboard and timing screen. */
    fun keepScreenOn(enabled: Boolean) = save(screen, enabled)

    /** Changes only the warning delay, never fix freshness or trip analysis. */
    fun warnAfterGpsLoss(seconds: Int) {
        require(seconds in AppSettings.gpsLossOptions)
        save(gpsLoss, seconds)
    }

    /** Changes the advisory battery level without modifying the shutdown threshold. */
    fun warnAtBattery(percent: Int) {
        require(percent in AppSettings.batteryOptions)
        save(battery, percent)
    }

    /** Changes the advisory storage level in decimal megabytes. */
    fun warnAtStorage(mb: Int) {
        require(mb in AppSettings.storageOptions)
        save(storage, mb)
    }
}
