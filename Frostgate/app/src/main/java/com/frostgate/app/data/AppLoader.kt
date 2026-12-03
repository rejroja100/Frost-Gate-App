package com.frostgate.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppInfo(val packageName: String, val label: String, val isSystem: Boolean)

/**
 * Lists launchable apps via a <queries> MAIN/LAUNCHER intent (no QUERY_ALL_PACKAGES).
 * Apps with no launcher icon are intentionally not listed: they are mostly services
 * the user never sees, and freezing them tends to break the system.
 */
class AppLoader(private val context: Context) {

    suspend fun load(): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val found = if (Build.VERSION.SDK_INT >= 33)
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.queryIntentActivities(intent, 0)

        found.asSequence()
            .map { it.activityInfo.applicationInfo }
            .filter { it.packageName != context.packageName && it.packageName !in PROTECTED }
            .distinctBy { it.packageName }
            .map { AppInfo(it.packageName, it.loadLabel(pm).toString(), it.isPureSystemApp()) }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun ApplicationInfo.isPureSystemApp() =
        flags and ApplicationInfo.FLAG_SYSTEM != 0 && flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0

    companion object {
        /** Freezing these would break push delivery, telephony or the app store for everyone. */
        val PROTECTED = setOf(
            "com.google.android.gms", "com.google.android.gsf", "com.android.vending",
            "com.android.phone", "com.android.providers.telephony", "com.android.systemui",
            "com.android.settings", "android"
        )
    }
}

/** Decodes launcher icons lazily, off the main thread, with a small LRU. */
class IconCache(private val context: Context) {
    private val cache = LruCache<String, ImageBitmap>(200)

    suspend fun get(pkg: String): ImageBitmap? {
        cache[pkg]?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching { context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()
        }?.also { cache.put(pkg, it) }
    }
}
