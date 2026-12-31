package com.dualspace.curve

import android.content.Context
import com.dualspace.curve.data.SandboxLogger
import com.dualspace.curve.engine.BlackBoxCloneEngine
import com.dualspace.curve.engine.CloneEngine
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.app.configuration.ClientConfiguration

object DualSpaceBootstrap {
    fun attachBaseContext(base: Context) {
        try {
            BlackBoxCore.get().doAttachBaseContext(base, object : ClientConfiguration() {
                override fun getHostPackageName(): String = base.packageName
            })
            val flags = describeProcessFlags()
            SandboxLogger.log("BlackBox", "doAttachBaseContext OK pkg=${base.packageName} $flags")
        } catch (e: Throwable) {
            SandboxLogger.log("BlackBox", "doAttachBaseContext FAIL: ${e.javaClass.simpleName}: ${e.message}")
            e.printStackTrace()
        }
    }

    fun onCreate() {
        try {
            BlackBoxCore.get().doCreate()
            SandboxLogger.log("BlackBox", "doCreate OK ${describeProcessFlags()}")
        } catch (e: Throwable) {
            SandboxLogger.log("BlackBox", "doCreate FAIL: ${e.javaClass.simpleName}: ${e.message}")
            e.printStackTrace()
        }
    }

    private fun describeProcessFlags(): String {
        val core = runCatching { BlackBoxCore.get() }.getOrNull() ?: return "core=null"
        val names = listOf("isMainProcess", "isServerProcess", "isBlackProcess")
        return names.mapNotNull { name ->
            runCatching {
                val m = core.javaClass.methods.firstOrNull { it.name == name && it.parameterTypes.isEmpty() }
                if (m != null) "$name=${m.invoke(core)}" else null
            }.getOrNull()
        }.joinToString(" ")
    }

    fun createEngine(context: Context): CloneEngine = BlackBoxCloneEngine(context)
}
