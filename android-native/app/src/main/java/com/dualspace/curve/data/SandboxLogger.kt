package com.dualspace.curve.data

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Process
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Lightweight multi-process crash & sandbox diagnostic logger.
 * Captures the real host filesDir path BEFORE BlackBox applies IO redirection,
 * so child processes (:black, :p0, :p1, ...) append directly to the host log file.
 */
object SandboxLogger {
    private const val LOG_FILE_NAME = "sandbox_crash.log"
    private const val MAX_FILE_BYTES = 18_000
    private val lock = Any()

    @Volatile
    private var logFilePath: String? = null

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (logFilePath == null) {
            runCatching {
                logFilePath = File(context.filesDir, LOG_FILE_NAME).absolutePath
            }
        }
        if (installed) return
        installed = true

        val procName = resolveProcessName(context)
        log("Init", "process=$procName sdk=${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE}) model=${Build.MANUFACTURER} ${Build.MODEL} abis=${Build.SUPPORTED_ABIS.joinToString(",")}")

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                val trace = sw.toString().take(3500)
                log("CRASH[$procName:${thread.name}]", trace)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun log(tag: String, message: String) {
        val path = logFilePath ?: return
        val timestamp = runCatching {
            SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        }.getOrDefault("--:--:--")
        val entry = "[$timestamp] $tag: $message\n"

        synchronized(lock) {
            runCatching {
                val file = File(path)
                file.parentFile?.mkdirs()
                if (file.exists() && file.length() > MAX_FILE_BYTES) {
                    val tail = file.readText(Charsets.UTF_8).takeLast(MAX_FILE_BYTES / 2)
                    file.writeText("--- log trimmed ---\n$tail", Charsets.UTF_8)
                }
                file.appendText(entry, Charsets.UTF_8)
            }
        }
    }

    fun readFileLog(context: Context): String {
        val path = logFilePath ?: runCatching {
            File(context.filesDir, LOG_FILE_NAME).absolutePath
        }.getOrNull() ?: return ""
        return synchronized(lock) {
            runCatching {
                val f = File(path)
                if (f.exists()) f.readText(Charsets.UTF_8) else ""
            }.getOrDefault("")
        }
    }

    fun readCombinedLog(context: Context, includeLogcat: Boolean = true): String {
        val sb = StringBuilder()
        sb.appendLine("=== DualSpace Sandbox Log ===")
        sb.appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
        sb.appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
        sb.appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
        sb.appendLine("App targetSdk: ${runCatching { context.applicationInfo.targetSdkVersion }.getOrNull()}")
        sb.appendLine()

        val saved = readFileLog(context).trim()
        sb.appendLine("--- App & Crash Events ---")
        if (saved.isEmpty()) {
            sb.appendLine("(no recorded events yet)")
        } else {
            sb.appendLine(saved)
        }

        if (includeLogcat) {
            sb.appendLine()
            sb.appendLine("--- Recent Logcat (this UID) ---")
            val logcatText = captureLogcatTail()
            if (logcatText.isBlank()) {
                sb.appendLine("(no logcat lines available)")
            } else {
                sb.appendLine(logcatText)
            }
        }
        return sb.toString().trimEnd()
    }

    fun clear(context: Context) {
        val path = logFilePath ?: runCatching {
            File(context.filesDir, LOG_FILE_NAME).absolutePath
        }.getOrNull() ?: return
        synchronized(lock) {
            runCatching {
                File(path).writeText("", Charsets.UTF_8)
            }
        }
        log("Log", "cleared by user")
    }

    private fun captureLogcatTail(): String {
        return runCatching {
            val proc = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-v", "time", "-t", "160"))
            val finished = proc.waitFor(2, TimeUnit.SECONDS)
            val output = proc.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val all = reader.readText()
                if (all.length > 10_000) all.takeLast(10_000) else all
            }
            if (!finished) {
                runCatching { proc.destroyForcibly() }
            }
            val keywords = listOf(
                "blackbox", "bcore", "vactivity", "bactivity", "androidruntime",
                "fatal", "exception", "error", "unsatisfiedlink", "linker",
                "dlopen", "securityexception", "dualspace", "dex", "stub", "loading"
            )
            val lines = output.lineSequence()
                .filter { line ->
                    val low = line.lowercase(Locale.US)
                    keywords.any { kw -> low.contains(kw) }
                }
                .toList()
            if (lines.isNotEmpty()) {
                lines.takeLast(80).joinToString("\n")
            } else {
                output.lineSequence().toList().takeLast(40).joinToString("\n")
            }
        }.getOrElse { err ->
            "(logcat unavailable: ${err.message})"
        }
    }

    private fun resolveProcessName(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { return Application.getProcessName() }
        }
        return runCatching {
            val pid = Process.myPid()
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName ?: "pid-$pid"
        }.getOrDefault("unknown")
    }
}
