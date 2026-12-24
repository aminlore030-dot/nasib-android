package com.windscribe.mobile.autosearch

import androidx.lifecycle.ViewModel
import com.windscribe.vpn.backend.VPNState
import com.windscribe.vpn.state.VPNConnectionStateManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class AutoSearchViewModel
    @Inject
    constructor(
        private val manager: AutoSearchManager,
        vpnConnectionStateManager: VPNConnectionStateManager,
    ) : ViewModel() {
        val state: StateFlow<AutoSearchState> = manager.state
        val vpnState: StateFlow<VPNState> = vpnConnectionStateManager.state

        fun onButtonClick() {
            when (state.value) {
                is AutoSearchState.Searching -> manager.cancel()
                is AutoSearchState.Found -> {
                    if (vpnState.value.status == VPNState.Status.Disconnected) {
                        manager.reset()
                        manager.start()
                    } else {
                        manager.disconnect()
                    }
                }
                else -> {
                    if (vpnState.value.status == VPNState.Status.Connected) {
                        manager.disconnect()
                    } else {
                        manager.start()
                    }
                }
            }
        }
    }
