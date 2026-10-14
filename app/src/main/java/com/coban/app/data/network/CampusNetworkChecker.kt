package com.coban.app.data.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.coban.app.domain.model.CampusNetworkStatus
import com.coban.app.domain.model.CampusRules
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

// Wi-Fi'a bağlı değilse sistem hiç geri çağırmaz; bu kadar bekleyip "eduroam'da değil" sayarız.
private const val WIFI_LOOKUP_TIMEOUT_MILLIS = 2_000L

/**
 * Telefonun şu an eduroam'a bağlı olup olmadığını söyler. Android ağ adını (SSID) yalnızca konum
 * izni verilmiş ve konum açıkken gösterir. Android 12+ cihazlarda ağın kurumsal (802.1X/EAP)
 * doğrulama kullandığı da denetlenir; böylece "eduroam" adlı sıradan bir hotspot geçemez.
 */
@Singleton
class CampusNetworkChecker @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun check(): CampusNetworkStatus {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return CampusNetworkStatus.LocationPermissionMissing

        val locationManager = context.getSystemService(LocationManager::class.java)
        if (locationManager == null || !LocationManagerCompat.isLocationEnabled(locationManager)) {
            return CampusNetworkStatus.LocationOff
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val info = currentWifiInfo()
            CampusRules.evaluate(info?.ssid, info?.let { isEnterprise(it.currentSecurityType) })
        } else {
            @Suppress("DEPRECATION")
            val ssid = context.getSystemService(WifiManager::class.java)?.connectionInfo?.ssid
            CampusRules.evaluate(ssid, isEnterprise = null)
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun isEnterprise(securityType: Int): Boolean = securityType in setOf(
        WifiInfo.SECURITY_TYPE_EAP,
        WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE,
        WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE_192_BIT
    )

    // Android 12+ ağ adını yalnızca FLAG_INCLUDE_LOCATION_INFO ile kaydedilmiş bir geri çağrıya verir.
    @RequiresApi(Build.VERSION_CODES.S)
    private suspend fun currentWifiInfo(): WifiInfo? {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java) ?: return null
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        var callback: ConnectivityManager.NetworkCallback? = null
        return try {
            withTimeoutOrNull(WIFI_LOOKUP_TIMEOUT_MILLIS) {
                suspendCancellableCoroutine { continuation ->
                    val wifiCallback = object : ConnectivityManager.NetworkCallback(FLAG_INCLUDE_LOCATION_INFO) {
                        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                            val info = capabilities.transportInfo as? WifiInfo ?: return
                            if (continuation.isActive) continuation.resume(info)
                        }
                    }
                    callback = wifiCallback
                    connectivityManager.registerNetworkCallback(request, wifiCallback)
                }
            }
        } finally {
            callback?.let { runCatching { connectivityManager.unregisterNetworkCallback(it) } }
        }
    }
}
