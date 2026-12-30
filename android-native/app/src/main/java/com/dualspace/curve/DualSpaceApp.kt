package com.dualspace.curve

import android.app.Application
import android.content.Context

class DualSpaceApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        DualSpaceBootstrap.attachBaseContext(base)
    }

    override fun onCreate() {
        super.onCreate()
        DualSpaceBootstrap.onCreate()
    }
}
