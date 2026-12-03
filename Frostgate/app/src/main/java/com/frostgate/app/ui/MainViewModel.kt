package com.frostgate.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.frostgate.app.FrostgateApp
import com.frostgate.app.data.AppInfo
import com.frostgate.app.data.AppLoader
import com.frostgate.app.vpn.FreezeVpnService
import com.frostgate.app.vpn.VpnState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class Filter(val label: String) { All("All"), Frozen("Frozen"), Active("Active") }

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as FrostgateApp).repository
    private val loader = AppLoader(application)
    private val share = SharingStarted.WhileSubscribed(5_000)

    private val allApps = MutableStateFlow<List<AppInfo>>(emptyList())
    private val _query = MutableStateFlow("")
    private val _filter = MutableStateFlow(Filter.All)
    private val _loading = MutableStateFlow(true)

    val query = _query.asStateFlow()
    val filter = _filter.asStateFlow()
    val loading = _loading.asStateFlow()

    val frozen = repo.frozen.stateIn(viewModelScope, share, emptySet())
    val master = repo.masterEnabled.stateIn(viewModelScope, share, true)
    val showSystem = repo.showSystem.stateIn(viewModelScope, share, false)
    val allCount = allApps.map { it.size }.stateIn(viewModelScope, share, 0)

    val visibleApps: StateFlow<List<AppInfo>> =
        combine(allApps, frozen, showSystem, _query, _filter) { apps, fz, sys, q, f ->
            apps.asSequence()
                .filter { sys || !it.isSystem || it.packageName in fz }
                .filter { q.isBlank() || it.label.contains(q.trim(), ignoreCase = true) }
                .filter {
                    when (f) {
                        Filter.All -> true
                        Filter.Frozen -> it.packageName in fz
                        Filter.Active -> it.packageName !in fz
                    }
                }.toList()
        }.flowOn(Dispatchers.Default).stateIn(viewModelScope, share, emptyList())

    val frozenApps: StateFlow<List<AppInfo>> =
        combine(allApps, frozen) { apps, fz -> apps.filter { it.packageName in fz } }
            .stateIn(viewModelScope, share, emptyList())

    init {
        // Restores freeze mode when the app is opened after a reboot / process death.
        viewModelScope.launch {
            repo.activeTargets.collect { targets ->
                if (targets.isNotEmpty() && !VpnState.running.value) FreezeVpnService.start(application)
            }
        }
    }

    fun refresh() { viewModelScope.launch { allApps.value = loader.load(); _loading.value = false } }
    fun setQuery(q: String) { _query.value = q }
    fun setFilter(f: Filter) { _filter.value = f }

    fun toggle(pkg: String) { viewModelScope.launch { repo.toggle(pkg) } }
    fun release(pkg: String) { viewModelScope.launch { repo.release(pkg) } }
    fun releaseAll() { viewModelScope.launch { repo.releaseAll() } }
    fun setMaster(on: Boolean) { viewModelScope.launch { repo.setMaster(on) } }
    fun setShowSystem(on: Boolean) { viewModelScope.launch { repo.setShowSystem(on) } }
}
