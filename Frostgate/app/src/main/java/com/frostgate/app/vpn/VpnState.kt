package com.frostgate.app.vpn

import kotlinx.coroutines.flow.MutableStateFlow

/** In-process runtime state published by the service; UI and notification filter observe it. */
object VpnState {
    val running = MutableStateFlow(false)
    val frozenNow = MutableStateFlow<Set<String>>(emptySet())
    val error = MutableStateFlow<String?>(null)
}
