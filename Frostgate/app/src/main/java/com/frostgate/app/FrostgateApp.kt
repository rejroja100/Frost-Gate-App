package com.frostgate.app

import android.app.Application
import com.frostgate.app.data.FreezeRepository
import com.frostgate.app.data.IconCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Tiny manual DI container; nothing here runs until something asks for it. */
class FrostgateApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val repository by lazy { FreezeRepository(this) }
    val iconCache by lazy { IconCache(this) }
}
