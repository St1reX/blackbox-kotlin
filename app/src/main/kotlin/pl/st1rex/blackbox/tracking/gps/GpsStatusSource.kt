package pl.st1rex.blackbox.tracking.gps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import pl.st1rex.blackbox.tracking.RecorderConfig

enum class GpsStatus { CHECKING, ENABLED, DISABLED }

class GpsStatusSource(private val context: Context) {
    /** Observes the system provider switch without requesting location fixes. */
    val isEnabled: Flow<Boolean> = callbackFlow {
        val manager = context.getSystemService(LocationManager::class.java)

        /** Read the current setting directly, including after returning to the app. */
        fun publishStatus() {
            trySend(manager?.isProviderEnabled(RecorderConfig.PROVIDER) == true)
        }

        val receiver = object : BroadcastReceiver() {
            /** Refresh the setting when Android reports a provider change. */
            override fun onReceive(context: Context, intent: Intent) {
                publishStatus()
            }
        }

        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        publishStatus()
        awaitClose { context.unregisterReceiver(receiver) }
    }.distinctUntilChanged()
}
