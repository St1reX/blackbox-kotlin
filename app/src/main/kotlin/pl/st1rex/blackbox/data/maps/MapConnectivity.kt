package pl.st1rex.blackbox.data.maps

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Checks the initial network state without waiting for a callback on an offline device. */
internal fun ConnectivityManager.canLoadMap(): Boolean =
    getNetworkCapabilities(activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

/** Rechecks queued lookups after another request has released the shared lock. */
internal fun ConnectivityManager.validatedInternet(): Boolean =
    getNetworkCapabilities(activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

/** Allows optional lookups to wait for validation without delaying existing map requests. */
internal fun ConnectivityManager.mapConnectivity(validated: Boolean = false) = callbackFlow {
    /** Captive portals must not trigger place lookups. */
    fun available(capabilities: NetworkCapabilities?) =
        capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
            (!validated || capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))

    val listener = object : ConnectivityManager.NetworkCallback() {
        /** Picks up Internet capability changes on the active network. */
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            trySend(available(capabilities))
        }

        /** Falls back to route-only rendering when there is no replacement network. */
        override fun onLost(network: Network) {
            trySend(false)
        }
    }
    registerDefaultNetworkCallback(listener)
    trySend(available(getNetworkCapabilities(activeNetwork)))
    awaitClose { unregisterNetworkCallback(listener) }
}.distinctUntilChanged()
