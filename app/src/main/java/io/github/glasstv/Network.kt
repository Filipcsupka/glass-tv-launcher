package io.github.glasstv

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network as AndroidNetwork
import android.net.NetworkCapabilities
import android.os.Handler

enum class Link { Offline, NoInternet, Ethernet, Wifi }

data class Network(val link: Link, val bars: Int = 0) {
    val online: Boolean get() = link == Link.Ethernet || link == Link.Wifi

    companion object {
        val Offline = Network(Link.Offline)

        fun of(capabilities: NetworkCapabilities?): Network {
            if (capabilities == null) return Offline
            if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) return Network(Link.NoInternet)
            return when {
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
                    Network(Link.Wifi, bars(capabilities.signalStrength))
                else -> Network(Link.Ethernet)
            }
        }

        private fun bars(rssi: Int): Int = when {
            rssi == NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED -> 3
            rssi >= -60 -> 3
            rssi >= -72 -> 2
            else -> 1
        }
    }
}

class NetworkWatch(context: Context, private val handler: Handler, private val onChange: (Network) -> Unit) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private var registered = false
    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: AndroidNetwork, capabilities: NetworkCapabilities) =
            onChange(Network.of(capabilities))

        override fun onLost(network: AndroidNetwork) = onChange(Network.Offline)
    }

    fun start() {
        if (registered || connectivity == null) return
        onChange(Network.of(connectivity.activeNetwork?.let(connectivity::getNetworkCapabilities)))
        connectivity.registerDefaultNetworkCallback(callback, handler)
        registered = true
    }

    fun stop() {
        if (!registered) return
        connectivity?.unregisterNetworkCallback(callback)
        registered = false
    }
}
