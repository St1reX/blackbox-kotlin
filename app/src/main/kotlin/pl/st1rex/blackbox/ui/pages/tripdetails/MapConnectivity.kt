package pl.st1rex.blackbox.ui.pages.tripdetails

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Checks the initial network state without waiting for a callback on an offline device. */
internal fun ConnectivityManager.canLoadMap(): Boolean =
    getNetworkCapabilities(activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

/** Watches the default network only for a visible online map, without probing any server. */
internal fun ConnectivityManager.mapConnectivity() = callbackFlow {
    val listener = object : ConnectivityManager.NetworkCallback() {
        /** Picks up Internet capability changes on the active network. */
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            trySend(capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
        }

        /** Falls back to route-only rendering when there is no replacement network. */
        override fun onLost(network: Network) {
            trySend(false)
        }
    }
    registerDefaultNetworkCallback(listener)
    trySend(canLoadMap())
    awaitClose { unregisterNetworkCallback(listener) }
}.distinctUntilChanged()
