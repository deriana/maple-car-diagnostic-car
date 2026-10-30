package com.x431pro3s.app

import android.app.Application
import com.x431pro3s.core.common.AppLogger
import com.x431pro3s.security.SecurityAuthenticationManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class X431ProApplication : Application() {

    @Inject
    lateinit var securityManager: SecurityAuthenticationManager

    override fun onCreate() {
        super.onCreate()
        AppLogger.i("X431ProApplication", "Unified X-431 PRO3S Application initializing...")

        // Asynchronously prepare security assets
        CoroutineScope(Dispatchers.IO).launch {
            securityManager.initializeSecurityAssets()
        }
    }
}
