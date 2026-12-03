package com.frostgate.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frostgate.app.vpn.VpnState

@Composable
fun HomeScreen(vm: MainViewModel, pad: PaddingValues, ensureVpn: (() -> Unit) -> Unit) {
    val apps by vm.visibleApps.collectAsStateWithLifecycle()
    val frozen by vm.frozen.collectAsStateWithLifecycle()
    val master by vm.master.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val running by VpnState.running.collectAsStateWithLifecycle()
    val error by VpnState.error.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = pad.calculateTopPadding() + 8.dp,
            bottom = pad.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            MasterCard(master, running, frozen.size, error) { on ->
                if (on) ensureVpn { vm.setMaster(true) } else vm.setMaster(false)
            }
        }
        item {
            OutlinedTextField(
                value = query, onValueChange = vm::setQuery,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                singleLine = true, placeholder = { Text("Search apps") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton({ vm.setQuery("") }) { Icon(Icons.Default.Clear, "Clear search") }
                },
                shape = MaterialTheme.shapes.extraLarge
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Filter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f, onClick = { vm.setFilter(f) },
                        label = { Text(if (f == Filter.Frozen) "Frozen · ${frozen.size}" else f.label) }
                    )
                }
            }
        }
        when {
            loading -> item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            apps.isEmpty() -> item { EmptyState("No apps found", "Try a different search or filter.") }
            else -> items(apps, key = { it.packageName }) { app ->
                val isFrozen = app.packageName in frozen
                AppRow(
                    app, isFrozen,
                    onToggle = {
                        // Releasing never needs VPN consent; freezing might (first run).
                        if (isFrozen) vm.toggle(app.packageName) else ensureVpn { vm.toggle(app.packageName) }
                    },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}
