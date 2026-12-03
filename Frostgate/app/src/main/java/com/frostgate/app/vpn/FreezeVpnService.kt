package com.frostgate.app.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.frostgate.app.FrostgateApp
import com.frostgate.app.MainActivity
import com.frostgate.app.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import java.io.FileInputStream
import java.io.IOException
import kotlin.concurrent.thread

/**
 * How "freeze" works
 * ------------------
 * A per-app VPN is built with addAllowedApplication(frozenPkgs). Android then routes ONLY those
 * apps into our TUN interface; every other app keeps using the normal network and never touches
 * this service. We never forward what we read from the TUN, so the frozen apps' packets are
 * blackholed: to them the network exists but nothing ever comes back.
 *
 * (addDisallowedApplication is the opposite: it EXCLUDES apps from the VPN, which would leave
 *  the frozen apps untouched. The two lists are mutually exclusive on one Builder.)
 *
 * Battery
 * -------
 * - Event-driven: the only trigger is a DataStore change (user toggled something).
 * - The drain thread sits in a blocking read(); when frozen apps are silent it costs nothing.
 * - No timers, no AlarmManager, no WorkManager, no polling of any kind.
 * - When nothing is frozen the service stops itself and the notification disappears.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class FreezeVpnService : VpnService() {

    private val frost get() = application as FrostgateApp
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))

    private var tun: ParcelFileDescriptor? = null
    private var drain: Thread? = null
    private var observer: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { shutdown(); return START_NOT_STICKY }
            ACTION_RELEASE_ALL -> {
                frost.appScope.launch { frost.repository.releaseAll() }
                return START_STICKY
            }
        }
        // Also reached with a null intent (sticky restart) or the system's VpnService action
        // (Always-on VPN). In both cases we simply re-read the persisted state.
        promoteToForeground(count = 0)
        if (observer == null) observer = scope.launch { observe() }
        return START_STICKY
    }

    private suspend fun observe() {
        frost.repository.activeTargets
            .debounce(150) // collapses rapid taps into a single tunnel rebuild
            .collectLatest { targets -> if (targets.isEmpty()) shutdown() else applyTargets(targets) }
    }

    /** Make-before-break: build the new tunnel first, then close the old one. */
    private fun applyTargets(pkgs: Set<String>) {
        val builder = Builder()
            .setSession("Frostgate")
            .setBlocking(true)             // establish() returns a non-blocking fd by default
            .setMtu(1500)
            .addAddress("10.111.222.1", 32)
            .addAddress("fd11:2233:4455::1", 128)
            .addRoute("0.0.0.0", 0)        // everything from the allowed apps goes into the TUN...
            .addRoute("::", 0)             // ...for both IP families (no IPv6 leak)

        val added = linkedSetOf<String>()
        for (p in pkgs) {
            try { builder.addAllowedApplication(p); added += p }
            catch (_: PackageManager.NameNotFoundException) { /* uninstalled since freezing */ }
        }
        if (added.isEmpty()) { shutdown(); return }

        val fresh = try { builder.establish() } catch (_: Exception) { null }
        if (fresh == null) { fail("VPN permission was revoked. Open Frostgate and freeze again."); return }

        swapTunnel(fresh)
        VpnState.frozenNow.value = added
        VpnState.running.value = true
        VpnState.error.value = null
        promoteToForeground(added.size)
    }

    @Synchronized
    private fun swapTunnel(fresh: ParcelFileDescriptor) {
        val oldTun = tun
        val oldDrain = drain
        tun = fresh
        drain = startDrain(fresh)
        oldDrain?.interrupt()
        oldTun?.close() // closing the fd also unblocks the old thread's read()
    }

    /** Reads and discards packets. This is the "no connection" behaviour. */
    private fun startDrain(pfd: ParcelFileDescriptor): Thread =
        thread(name = "frostgate-drain", isDaemon = true) {
            val input = FileInputStream(pfd.fileDescriptor)
            val buf = ByteArray(32 * 1024)
            try {
                while (!Thread.currentThread().isInterrupted) {
                    if (input.read(buf) < 0) break
                }
            } catch (_: IOException) { /* tunnel closed */ }
        }

    @Synchronized
    private fun teardown() {
        drain?.interrupt(); drain = null
        tun?.close(); tun = null
        VpnState.running.value = false
        VpnState.frozenNow.value = emptySet()
    }

    private fun shutdown() {
        observer?.cancel(); observer = null
        teardown()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun fail(message: String) {
        VpnState.error.value = message
        frost.appScope.launch { frost.repository.setMaster(false) }
        shutdown()
    }

    /** Another VPN app took over (only one VPN can be active per user). */
    override fun onRevoke() {
        VpnState.error.value = "Another VPN took over, so freeze mode was paused."
        frost.appScope.launch { frost.repository.setMaster(false) }
        shutdown()
        super.onRevoke()
    }

    override fun onDestroy() {
        scope.cancel()
        teardown()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- notification

    private fun promoteToForeground(count: Int) {
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        else ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST
        try {
            ServiceCompat.startForeground(this, NOTIF_ID, buildNotification(count), type)
        } catch (_: Exception) {
            // Android 12+ may refuse a background FGS start (e.g. sticky restart). The VPN itself
            // is held alive by the system, so freezing still works without the notification.
        }
    }

    private fun buildNotification(count: Int): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.channel_name), NotificationManager.IMPORTANCE_MIN)
        )
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val release = PendingIntent.getService(
            this, 1, Intent(this, FreezeVpnService::class.java).setAction(ACTION_RELEASE_ALL), PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_freeze)
            .setContentTitle(resources.getQuantityString(R.plurals.frozen_count, count, count))
            .setContentText(getString(R.string.freeze_active_hint))
            .setContentIntent(open)
            .addAction(0, getString(R.string.release_all), release)
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        const val ACTION_START = "com.frostgate.app.START"
        const val ACTION_STOP = "com.frostgate.app.STOP"
        const val ACTION_RELEASE_ALL = "com.frostgate.app.RELEASE_ALL"
        private const val CHANNEL_ID = "freeze_status"
        private const val NOTIF_ID = 1

        /** Call only while the app is visible (FGS background-start rules on Android 12+). */
        fun start(ctx: Context) {
            try {
                ContextCompat.startForegroundService(
                    ctx, Intent(ctx, FreezeVpnService::class.java).setAction(ACTION_START)
                )
            } catch (e: Exception) {
                VpnState.error.value = "Could not start freeze service: ${e.message}"
            }
        }
    }
}
