package com.frostgate.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun VaultScreen(vm: MainViewModel, pad: PaddingValues) {
    val apps by vm.frozenApps.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = pad.calculateTopPadding() + 8.dp, bottom = pad.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
                shape = RoundedCornerShape(28.dp)
            ) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Frozen Vault", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            if (apps.isEmpty()) "Nothing is frozen" else "${apps.size} held offline",
                            style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(onClick = vm::releaseAll, enabled = apps.isNotEmpty()) { Text("Release all") }
                }
            }
        }
        if (apps.isEmpty()) {
            item { EmptyState("Your vault is empty", "Freeze apps from the Home tab. Release them here in one tap.") }
        } else {
            items(apps, key = { it.packageName }) { app ->
                Surface(
                    Modifier.animateItem(), shape = RoundedCornerShape(20.dp), color = cs.surfaceContainerLow
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AppIcon(app.packageName)
                        Text(
                            app.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Button(onClick = { vm.release(app.packageName) }) { Text("Release") }
                    }
                }
            }
        }
    }
}
