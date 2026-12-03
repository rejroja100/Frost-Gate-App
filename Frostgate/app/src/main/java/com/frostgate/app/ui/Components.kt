package com.frostgate.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frostgate.app.FrostgateApp
import com.frostgate.app.data.AppInfo

@Composable
fun AppIcon(pkg: String, modifier: Modifier = Modifier) {
    val cache = (LocalContext.current.applicationContext as FrostgateApp).iconCache
    val icon by produceState<ImageBitmap?>(null, pkg) { value = cache.get(pkg) }
    Box(modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
        icon?.let { Image(it, null, Modifier.fillMaxSize()) }
    }
}

@Composable
fun MasterCard(
    master: Boolean, running: Boolean, frozenCount: Int, error: String?,
    onToggle: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (running) cs.primaryContainer else cs.surfaceContainerHigh, label = "master"
    )
    val (title, sub) = when {
        running -> "Freeze mode on" to "$frozenCount ${if (frozenCount == 1) "app is" else "apps are"} held offline"
        !master -> "Freeze paused" to "Your list is saved. Everything is online."
        else -> "Ready" to "Freeze an app below to take it offline."
    }
    Card(colors = CardDefaults.cardColors(containerColor = container), shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(sub, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                }
                Switch(checked = master, onCheckedChange = onToggle)
            }
            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Text(error, style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
        }
    }
}

@Composable
fun AppRow(app: AppInfo, frozen: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier, shape = RoundedCornerShape(20.dp),
        color = if (frozen) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLow
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AppIcon(app.packageName)
            Column(Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    app.packageName, style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            FilterChip(
                selected = frozen, onClick = onToggle,
                label = { Text(if (frozen) "Frozen" else "Freeze") },
                leadingIcon = if (frozen) {
                    { Icon(Icons.Default.Lock, null, Modifier.size(FilterChipDefaults.IconSize)) }
                } else null
            )
        }
    }
}

@Composable
fun StatusRow(title: String, detail: String, ok: Boolean, actionLabel: String? = null, onAction: () -> Unit = {}) {
    val cs = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceContainerLow) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                if (ok) Icons.Default.CheckCircle else Icons.Default.Warning, null,
                tint = if (ok) cs.primary else cs.error
            )
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            if (actionLabel != null) TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun EmptyState(title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            body, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
