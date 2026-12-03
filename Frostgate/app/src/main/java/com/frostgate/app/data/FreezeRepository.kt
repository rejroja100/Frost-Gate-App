package com.frostgate.app.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.*
import java.io.IOException

private val Context.store by preferencesDataStore(name = "frostgate")

/**
 * Single source of truth for freeze state. Everything downstream (VPN service, UI)
 * reacts to this DataStore; nothing polls it.
 */
class FreezeRepository(private val context: Context) {

    private object K {
        val FROZEN = stringSetPreferencesKey("frozen")
        val MASTER = booleanPreferencesKey("master")
        val SYSTEM = booleanPreferencesKey("show_system")
    }

    private val data = context.store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val frozen: Flow<Set<String>> = data.map { it[K.FROZEN].orEmpty() }.distinctUntilChanged()
    val masterEnabled: Flow<Boolean> = data.map { it[K.MASTER] ?: true }.distinctUntilChanged()
    val showSystem: Flow<Boolean> = data.map { it[K.SYSTEM] ?: false }.distinctUntilChanged()

    /** Packages that must be blackholed right now (empty when paused). One flow = no torn reads. */
    val activeTargets: Flow<Set<String>> = data
        .map { if (it[K.MASTER] ?: true) it[K.FROZEN].orEmpty() else emptySet() }
        .distinctUntilChanged()

    /** Atomic toggle. Freezing an app also turns freeze mode on. */
    suspend fun toggle(pkg: String) {
        context.store.edit {
            val cur = it[K.FROZEN].orEmpty()
            if (pkg in cur) it[K.FROZEN] = cur - pkg
            else { it[K.FROZEN] = cur + pkg; it[K.MASTER] = true }
        }
    }

    suspend fun release(pkg: String) = context.store.edit { it[K.FROZEN] = it[K.FROZEN].orEmpty() - pkg }.let {}
    suspend fun releaseAll() = context.store.edit { it[K.FROZEN] = emptySet() }.let {}
    suspend fun setMaster(on: Boolean) = context.store.edit { it[K.MASTER] = on }.let {}
    suspend fun setShowSystem(on: Boolean) = context.store.edit { it[K.SYSTEM] = on }.let {}
}
