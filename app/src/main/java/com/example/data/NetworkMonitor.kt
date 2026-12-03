package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class ConnectivityTier {
    OFFLINE,
    CELLULAR_DATA,
    WIFI_CONNECTED
}

data class ConnectivityStatus(
    val tier: ConnectivityTier = ConnectivityTier.OFFLINE,
    val allowMobileDataForAi: Boolean = false
) {
    val isOnline: Boolean
        get() = tier != ConnectivityTier.OFFLINE

    val isWifiConnected: Boolean
        get() = tier == ConnectivityTier.WIFI_CONNECTED

    val isCloudAiAllowed: Boolean
        get() = tier == ConnectivityTier.WIFI_CONNECTED ||
            (tier == ConnectivityTier.CELLULAR_DATA && allowMobileDataForAi)

    val pillEmoji: String
        get() = when (tier) {
            ConnectivityTier.WIFI_CONNECTED -> "📶"
            ConnectivityTier.CELLULAR_DATA -> "📱"
            ConnectivityTier.OFFLINE -> "✈️"
        }

    val pillLabel: String
        get() = when {
            tier == ConnectivityTier.WIFI_CONNECTED -> "Wi-Fi Ready"
            tier == ConnectivityTier.CELLULAR_DATA && allowMobileDataForAi -> "Data AI On"
            tier == ConnectivityTier.CELLULAR_DATA -> "Wi-Fi Needed for AI"
            else -> "Offline Mode"
        }
}

class NetworkMonitor(context: Context) {
    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private fun resolveTier(caps: NetworkCapabilities?): ConnectivityTier {
        if (caps == null) return ConnectivityTier.OFFLINE
        val hasValidatedInternet =
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        if (!hasValidatedInternet) return ConnectivityTier.OFFLINE
        return if (
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        ) {
            ConnectivityTier.WIFI_CONNECTED
        } else {
            ConnectivityTier.CELLULAR_DATA
        }
    }

    fun currentConnectivityTier(): ConnectivityTier {
        val cm = connectivityManager ?: return ConnectivityTier.OFFLINE
        val activeNetwork = cm.activeNetwork ?: return ConnectivityTier.OFFLINE
        val caps = cm.getNetworkCapabilities(activeNetwork)
        return resolveTier(caps)
    }

    fun isOnlineNow(): Boolean = currentConnectivityTier() != ConnectivityTier.OFFLINE

    val connectivityTierFlow: Flow<ConnectivityTier> = callbackFlow {
        val cm = connectivityManager
        if (cm == null) {
            trySend(ConnectivityTier.OFFLINE)
            close()
            return@callbackFlow
        }

        trySend(currentConnectivityTier())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(currentConnectivityTier())
            }

            override fun onLost(network: Network) {
                trySend(currentConnectivityTier())
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(resolveTier(networkCapabilities))
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        runCatching { cm.registerNetworkCallback(request, callback) }
            .onFailure { trySend(currentConnectivityTier()) }

        awaitClose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }.distinctUntilChanged()

    val isOnlineFlow: Flow<Boolean> = connectivityTierFlow
        .map { it != ConnectivityTier.OFFLINE }
        .distinctUntilChanged()

    fun connectivityStatusFlow(allowMobileDataFlow: Flow<Boolean>): Flow<ConnectivityStatus> =
        combine(connectivityTierFlow, allowMobileDataFlow) { tier, allowMobile ->
            ConnectivityStatus(
                tier = tier,
                allowMobileDataForAi = allowMobile
            )
        }.distinctUntilChanged()
}

