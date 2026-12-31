package com.dualspace.curve

import android.app.Application
import android.content.Context
import com.dualspace.curve.data.SandboxLogger

class DualSpaceApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        SandboxLogger.install(base)
        DualSpaceBootstrap.attachBaseContext(base)
    }

    override fun onCreate() {
        super.onCreate()
        SandboxLogger.install(this)
        DualSpaceBootstrap.onCreate()
    }
}
