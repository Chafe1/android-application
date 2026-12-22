package com.ams.attendance.app

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AMSApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val remote = RemoteAppContainer(this)
        container = remote
        appScope.launch {
            runCatching { remote.restoreSessionIfAvailable() }
        }
    }
}
