/*
 * Auto-search: walk the user's accessible locations until blocked sites open through the tunnel.
 * Part of abpardevpn, a fork of Windscribe Android (GPL-2.0).
 */

package com.windscribe.mobile.autosearch

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.VpnService
import com.windscribe.vpn.Windscribe.Companion.appContext
import com.windscribe.vpn.apppreference.PreferencesHelper
import com.windscribe.vpn.autoconnection.AutoConnectionManager
import com.windscribe.vpn.backend.Util
import com.windscribe.vpn.backend.VPNState
import com.windscribe.vpn.backend.utils.ConnectSource
import com.windscribe.vpn.backend.utils.LastSelectedLocation
import com.windscribe.vpn.backend.utils.USER_DISCONNECT
import com.windscribe.vpn.backend.utils.WindVpnController
import com.windscribe.vpn.localdatabase.LocalDbInterface
import com.windscribe.vpn.model.User
import com.windscribe.vpn.repository.LocationRepository
import com.windscribe.vpn.repository.UserRepository
import com.windscribe.vpn.serverlist.entity.DatacenterAndLocation
import com.windscribe.vpn.serverlist.entity.DatacenterStatus
import com.windscribe.vpn.serverlist.entity.DatacenterStatusHelper
import com.windscribe.vpn.state.VPNConnectionStateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.slf4j.LoggerFactory
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

sealed class AutoSearchState {
    object Idle : AutoSearchState()

    data class Searching(
        val status: String,
    ) : AutoSearchState()

    data class Found(
        val location: String,
    ) : AutoSearchState()

    data class Failed(
        val status: String,
    ) : AutoSearchState()
}

@Singleton
class AutoSearchManager
    @Inject
    constructor(
        private val appScope: CoroutineScope,
        private val vpnConnectionStateManager: VPNConnectionStateManager,
        private val vpnController: WindVpnController,
        private val autoConnectionManager: AutoConnectionManager,
        private val localDb: LocalDbInterface,
        private val userRepository: UserRepository,
        private val locationRepository: LocationRepository,
        private val preferences: PreferencesHelper,
    ) {
        private val logger = LoggerFactory.getLogger("autosearch")
        private val _state = MutableStateFlow<AutoSearchState>(AutoSearchState.Idle)
        val state: StateFlow<AutoSearchState> = _state
        private var job: Job? = null
        private var connectJob: Job? = null

        val isRunning: Boolean
            get() = job?.isActive == true

        fun start() {
            if (isRunning) return
            job =
                appScope.launch(Dispatchers.IO) {
                    autoConnectionManager.suppressDialogs = true
                    try {
                        search()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        logger.error("Auto search failed", e)
                        _state.value = AutoSearchState.Failed(AutoSearchStrings.ERROR)
                    } finally {
                        autoConnectionManager.suppressDialogs = false
                    }
                }
        }

        fun cancel() {
            job?.cancel()
            job = null
            stopConnecting()
            preferences.globalUserConnectionPreference = false
            vpnController.disconnectAsync(USER_DISCONNECT)
            _state.value = AutoSearchState.Idle
        }

        /** Disconnects a location auto search found and returns to idle. */
        fun disconnect() = cancel()

        fun reset() {
            if (!isRunning) _state.value = AutoSearchState.Idle
        }

        private suspend fun search() {
            val user = userRepository.user.value
            if (user?.accountStatus == User.AccountStatus.Expired || user?.accountStatus == User.AccountStatus.Banned) {
                _state.value = AutoSearchState.Failed(AutoSearchStrings.ACCOUNT_BLOCKED)
                return
            }
            val candidates = candidates(user)
            logger.info("Auto search over ${candidates.size} locations.")
            if (candidates.isEmpty()) {
                _state.value = AutoSearchState.Failed(AutoSearchStrings.NO_LOCATIONS)
                return
            }
            if (vpnConnectionStateManager.state.value.status != VPNState.Status.Disconnected) {
                _state.value = AutoSearchState.Searching(AutoSearchStrings.PREPARING)
                disconnectAndWait()
            }
            for ((index, candidate) in candidates.withIndex()) {
                val name = displayName(candidate)
                _state.value = AutoSearchState.Searching(AutoSearchStrings.trying(name, index + 1, candidates.size))
                if (!connectTo(candidate)) {
                    logger.info("Auto search: $name did not connect.")
                    _state.value = AutoSearchState.Searching(AutoSearchStrings.NOT_CONNECTED_NEXT)
                    disconnectAndWait()
                    continue
                }
                _state.value = AutoSearchState.Searching(AutoSearchStrings.checking(name))
                if (sitesReachable()) {
                    logger.info("Auto search: $name opens blocked sites.")
                    _state.value = AutoSearchState.Found(name)
                    return
                }
                logger.info("Auto search: $name connected but sites did not open.")
                _state.value = AutoSearchState.Searching(AutoSearchStrings.SITES_FAILED_NEXT)
                disconnectAndWait()
            }
            _state.value = AutoSearchState.Failed(AutoSearchStrings.NOTHING_WORKED)
        }

        private suspend fun candidates(user: User?): List<DatacenterAndLocation> {
            val isPro = user?.isPro ?: false
            return localDb
                .getDatacentersAsync()
                .mapNotNull { localDb.getDatacenterAndLocation(it.id) }
                .filter { dl ->
                    val dc = dl.datacenter
                    val hasAlc = user?.hasAlcAccess(dl.location?.countryCode) ?: false
                    val serverCount = localDb.getServersByDatacenter(dc.id).size
                    val accessible = isPro || hasAlc || dc.pro != 1
                    accessible &&
                        DatacenterStatusHelper.getStatus(dc, serverCount, isPro, hasAlc) == DatacenterStatus.Available
                }.distinctBy { it.datacenter.id }
        }

        private fun displayName(dl: DatacenterAndLocation): String {
            val node = dl.datacenter.nodeName ?: ""
            val nick = dl.datacenter.nickName ?: ""
            return listOf(node, nick).filter { it.isNotBlank() }.joinToString(" ").ifBlank { dl.location?.name ?: "?" }
        }

        private suspend fun connectTo(dl: DatacenterAndLocation): Boolean {
            val dc = dl.datacenter
            val coordinates = (dc.coordinates ?: "").split(",")
            val lastLocation =
                LastSelectedLocation(
                    dc.id,
                    dc.nodeName ?: "",
                    dc.nickName ?: "",
                    dl.location?.countryCode,
                    coordinates.getOrNull(0) ?: "",
                    coordinates.getOrNull(1) ?: "",
                )
            Util.saveSelectedLocation(lastLocation)
            locationRepository.setSelectedCity(dc.id)
            preferences.globalUserConnectionPreference = true
            preferences.isConnectingToStaticIp = false
            preferences.isConnectingToConfigured = false
            val needsPermission = VpnService.prepare(appContext) != null
            connectJob =
                appScope.launch {
                    try {
                        autoConnectionManager.connectInForeground(ConnectSource.User)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        logger.warn("connectInForeground threw: ${e.message}")
                    }
                }
            // The first attempt may wait on the system VPN consent dialog.
            val timeout = if (needsPermission) PERMISSION_TIMEOUT_MS else CONNECT_TIMEOUT_MS
            val connected =
                withTimeoutOrNull(timeout) {
                    vpnConnectionStateManager.state.first { it.status == VPNState.Status.Connected }
                } != null
            if (!connected) stopConnecting()
            return connected
        }

        private fun stopConnecting() {
            connectJob?.cancel()
            connectJob = null
            autoConnectionManager.stop()
        }

        private suspend fun disconnectAndWait() {
            stopConnecting()
            vpnController.disconnectAsync(USER_DISCONNECT)
            withTimeoutOrNull(DISCONNECT_TIMEOUT_MS) {
                vpnConnectionStateManager.state.first { it.status == VPNState.Status.Disconnected }
            }
            delay(SETTLE_MS)
        }

        private suspend fun sitesReachable(): Boolean =
            withContext(Dispatchers.IO) {
                // Give routes and DNS a moment after the state flips to Connected.
                delay(SETTLE_MS)
                val network = vpnNetwork()
                CHECK_URLS.all { url ->
                    val ok = probe(url, network) || (network != null && probe(url, null))
                    logger.info("Auto search probe $url -> $ok")
                    ok
                }
            }

        private fun vpnNetwork(): Network? {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
            return try {
                cm.allNetworks.firstOrNull { n ->
                    cm.getNetworkCapabilities(n)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
                }
            } catch (_: Exception) {
                null
            }
        }

        private fun probe(
            url: String,
            network: Network?,
        ): Boolean {
            var connection: HttpURLConnection? = null
            return try {
                val target = URL(url)
                connection = (network?.openConnection(target) ?: target.openConnection()) as HttpURLConnection
                connection.connectTimeout = PROBE_TIMEOUT_MS
                connection.readTimeout = PROBE_TIMEOUT_MS
                connection.instanceFollowRedirects = false
                connection.requestMethod = "GET"
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) abpardevpn")
                val code = connection.responseCode
                // Any real HTTPS answer means TLS to the blocked host completed.
                code in 200..399
            } catch (_: Exception) {
                false
            } finally {
                try {
                    connection?.disconnect()
                } catch (_: Exception) {
                }
            }
        }

        companion object {
            private const val CONNECT_TIMEOUT_MS = 25_000L
            private const val PERMISSION_TIMEOUT_MS = 60_000L
            private const val DISCONNECT_TIMEOUT_MS = 8_000L
            private const val SETTLE_MS = 1_000L
            private const val PROBE_TIMEOUT_MS = 8_000
            private val CHECK_URLS =
                listOf(
                    "https://www.google.com/generate_204",
                    "https://www.youtube.com",
                )
        }
    }
