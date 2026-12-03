package com.frostgate.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SettingsScreen(vm: MainViewModel, pad: PaddingValues) {
    val ctx = LocalContext.current
    val pkg = ctx.packageName
    val appCount by vm.allCount.collectAsStateWithLifecycle()
    val showSystem by vm.showSystem.collectAsStateWithLifecycle()

    // Statuses are re-read only when returning from a system settings screen.
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val vpnOk = remember(tick) { VpnService.prepare(ctx) == null }
    val notifOk = remember(tick) {
        Build.VERSION.SDK_INT < 33 ||
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
    val unrestricted = remember(tick) { ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(pkg) }
    val listenerOk = remember(tick) { NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(pkg) }

    fun open(intent: Intent) { runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(pad).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatusRow(
            "VPN permission",
            if (vpnOk) "Granted. Frozen apps are held offline by a local, on-device VPN."
            else "Not granted yet. Android asks the first time you freeze an app.",
            vpnOk, "VPN settings"
        ) { open(Intent(Settings.ACTION_VPN_SETTINGS)) }

        StatusRow(
            "Package visibility",
            "$appCount launchable apps visible. Uses a launcher query, so QUERY_ALL_PACKAGES is not needed.",
            appCount > 0
        )

        StatusRow(
            "Notifications",
            if (notifOk) "Allowed. A quiet status notification shows only while apps are frozen."
            else "Blocked. Freezing still works, but you won't see the status notification.",
            notifOk, "Open"
        ) {
            open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg))
        }

        StatusRow(
            "Battery optimization",
            if (unrestricted) "Unrestricted. Not required: Frostgate has no background loop."
            else "Optimized (default). Fine for most phones; only exempt it if your OEM stops the VPN.",
            true, "Change"
        ) { open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }

        StatusRow(
            "Notification filter (optional)",
            if (listenerOk) "On. Push notifications for frozen apps are hidden."
            else "Off. Push services can still show a notification for a frozen app.",
            listenerOk, if (listenerOk) null else "Enable"
        ) { open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }

        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Show system apps", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Pre-installed apps are hidden by default.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = showSystem, onCheckedChange = vm::setShowSystem)
            }
        }
    }
}
