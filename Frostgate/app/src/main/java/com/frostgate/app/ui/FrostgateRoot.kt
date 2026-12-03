package com.frostgate.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frostgate.app.R

private data class Tab(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrostgateRoot(vm: MainViewModel, ensureVpn: (() -> Unit) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val frozenApps by vm.frozenApps.collectAsStateWithLifecycle()
    val tabs = listOf(Tab("Home", Icons.Default.Home), Tab("Vault", Icons.Default.Lock), Tab("Settings", Icons.Default.Settings))

    // Re-scan only when the user returns to the app: catches installs/uninstalls without receivers.
    LifecycleEventEffect(Lifecycle.Event.ON_START) { vm.refresh() }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.ic_logo_mark), contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text("Frostgate", style = MaterialTheme.typography.titleLarge)
                }
            })
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { tab = i }, label = { Text(t.label) },
                        icon = {
                            if (i == 1 && frozenApps.isNotEmpty()) {
                                BadgedBox(badge = { Badge { Text("${frozenApps.size}") } }) { Icon(t.icon, null) }
                            } else Icon(t.icon, null)
                        }
                    )
                }
            }
        }
    ) { pad ->
        when (tab) {
            0 -> HomeScreen(vm, pad, ensureVpn)
            1 -> VaultScreen(vm, pad)
            else -> SettingsScreen(vm, pad)
        }
    }
}
