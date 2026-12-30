package com.dualspace.curve

import android.content.Context
import com.dualspace.curve.engine.CloneEngine
import com.dualspace.curve.engine.ManagedProfileCloneEngine

object DualSpaceBootstrap {
    fun attachBaseContext(base: Context) = Unit
    fun onCreate() = Unit
    fun createEngine(context: Context): CloneEngine = ManagedProfileCloneEngine(context)
}
