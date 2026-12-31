package com.dualspace.curve

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.dualspace.curve.admin.WorkProfileHelper
import com.dualspace.curve.admin.WorkProfileStatus
import com.dualspace.curve.data.AppLanguage
import com.dualspace.curve.data.AppSettings
import com.dualspace.curve.data.CloneEngineType
import com.dualspace.curve.data.CloneRepository
import com.dualspace.curve.data.ClonedApp
import com.dualspace.curve.data.InstalledAppInfo
import com.dualspace.curve.data.SandboxLogger
import com.dualspace.curve.engine.EngineResult
import com.dualspace.curve.ui.DualSpaceScreen
import com.dualspace.curve.ui.theme.DualSpaceCurveTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = CloneRepository(applicationContext)
        val engine = DualSpaceBootstrap.createEngine(applicationContext)

        setContent {
            var settings by remember { mutableStateOf(repository.loadSettings()) }
            var vaultPin by remember { mutableStateOf(repository.loadVaultPin()) }
            var clones by remember { mutableStateOf(repository.loadClones()) }
            var statusMessage by remember { mutableStateOf<String?>(null) }
            var workProfileStatus by remember { mutableStateOf(WorkProfileHelper.getStatus(applicationContext)) }
            val installedApps by remember { mutableStateOf(engine.getInstalledApps()) }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        workProfileStatus = WorkProfileHelper.getStatus(applicationContext)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            fun persistClones(next: List<ClonedApp>) {
                clones = next
                repository.saveClones(next)
            }

            fun updateSettings(next: AppSettings) {
                settings = next
                repository.saveSettings(next)
            }

            fun createCloneFor(
                app: InstalledAppInfo,
                description: String,
                preferredEngine: CloneEngineType? = null
            ) {
                lifecycleScope.launch {
                    val isBn = settings.language == AppLanguage.BN
                    val wpStatus = WorkProfileHelper.getStatus(applicationContext)
                    workProfileStatus = wpStatus
                    val alreadyHasWpClone = clones.any {
                        it.packageName == app.packageName && it.engineType == CloneEngineType.WORK_PROFILE
                    }

                    val chosenEngine = when (preferredEngine) {
                        CloneEngineType.WORK_PROFILE -> CloneEngineType.WORK_PROFILE
                        CloneEngineType.VIRTUAL_SANDBOX -> CloneEngineType.VIRTUAL_SANDBOX
                        null -> {
                            if (wpStatus.hasProfile && !alreadyHasWpClone) {
                                CloneEngineType.WORK_PROFILE
                            } else {
                                CloneEngineType.VIRTUAL_SANDBOX
                            }
                        }
                    }

                    val cloneNumber = repository.nextCloneNumber(clones, app.packageName)

                    if (chosenEngine == CloneEngineType.WORK_PROFILE) {
                        if (!wpStatus.hasProfile) {
                            statusMessage = if (isBn)
                                "আগে Settings থেকে Work Profile তৈরি করুন, অথবা Sandbox বেছে নিন"
                            else
                                "Create a Work Profile in Settings first, or pick Sandbox"
                            return@launch
                        }
                        val installResult = withContext(Dispatchers.IO) {
                            WorkProfileHelper.installExistingAppInWorkProfile(applicationContext, app.packageName)
                        }
                        if (installResult.isFailure && !WorkProfileHelper.isAppInstalledInWorkProfile(applicationContext, app.packageName)) {
                            statusMessage = installResult.exceptionOrNull()?.message
                                ?: if (isBn) "Work Profile-এ অ্যাপ চালু করা যায়নি" else "Could not enable app in Work Profile"
                            return@launch
                        }
                        val created = ClonedApp(
                            id = UUID.randomUUID().toString(),
                            packageName = app.packageName,
                            appName = app.appName,
                            cloneNumber = cloneNumber,
                            containerUserId = -1,
                            engineType = CloneEngineType.WORK_PROFILE,
                            description = description,
                            accentHex = app.accentHex
                        )
                        persistClones(listOf(created) + clones)
                        val numLabel = created.formattedNumber(settings.language, settings.numeralStyle)
                        statusMessage = if (isBn)
                            "${app.appName} $numLabel (Work Profile) তৈরি হয়েছে"
                        else
                            "${app.appName} $numLabel added to Work Profile"
                        return@launch
                    }

                    // Unlimited virtual sandbox clones (#2, #3, #4, #5... or when Work Profile isn't active)
                    val containerId = repository.nextSandboxUserIdForPackage(clones, app.packageName)
                    val res = withContext(Dispatchers.IO) {
                        engine.createIsolatedClone(app.packageName, containerId)
                    }
                    if (res is EngineResult.Failure && !res.isEngineMissing) {
                        statusMessage = res.reason
                        return@launch
                    }
                    val created = ClonedApp(
                        id = UUID.randomUUID().toString(),
                        packageName = app.packageName,
                        appName = app.appName,
                        cloneNumber = cloneNumber,
                        containerUserId = containerId,
                        engineType = CloneEngineType.VIRTUAL_SANDBOX,
                        description = description,
                        accentHex = app.accentHex
                    )
                    persistClones(listOf(created) + clones)
                    val numLabel = created.formattedNumber(settings.language, settings.numeralStyle)
                    statusMessage = when {
                        res is EngineResult.Failure -> res.reason
                        isBn -> "${app.appName} $numLabel (Sandbox) তৈরি হয়েছে"
                        else -> "${app.appName} $numLabel cloned in Sandbox"
                    }
                }
            }

            DualSpaceCurveTheme(darkTheme = settings.darkTheme) {
                DualSpaceScreen(
                    clones = clones,
                    installedApps = installedApps,
                    engineMode = engine.mode,
                    workProfileStatus = workProfileStatus,
                    settings = settings,
                    vaultPin = vaultPin,
                    statusMessage = statusMessage,
                    onClearStatus = { statusMessage = null },
                    onUpdateSettings = ::updateSettings,
                    onSetVaultPin = { pin ->
                        vaultPin = pin
                        repository.saveVaultPin(pin)
                        statusMessage = if (pin == null) {
                            if (settings.language == AppLanguage.BN) "ভল্ট PIN রিসেট হয়েছে" else "Vault PIN reset"
                        } else {
                            if (settings.language == AppLanguage.BN) "ভল্ট PIN সেট হয়েছে" else "Vault PIN set"
                        }
                    },
                    onCreateWorkProfile = {
                        val isBn = settings.language == AppLanguage.BN
                        val current = WorkProfileHelper.getStatus(applicationContext)
                        workProfileStatus = current
                        if (current.hasProfile) {
                            statusMessage = if (isBn)
                                "Work Profile ইতিমধ্যে চালু আছে"
                            else
                                "Work Profile is already active"
                            return@DualSpaceScreen
                        }
                        if (!current.provisioningAllowed) {
                            statusMessage = if (isBn)
                                "এই ফোনে ইতিমধ্যে অন্য একটি Work Profile আছে বা ডিভাইস এটি অনুমোদন করছে না"
                            else
                                "Work Profile provisioning isn't allowed on this device right now (another profile may already exist)"
                            return@DualSpaceScreen
                        }
                        val launched = runCatching {
                            startActivity(WorkProfileHelper.createProvisionIntent(this@MainActivity))
                        }
                        if (launched.isFailure) {
                            statusMessage = launched.exceptionOrNull()?.message
                                ?: if (isBn) "Work Profile চালু করা যায়নি" else "Could not open Work Profile setup"
                        }
                    },
                    onLaunchClone = { target ->
                        lifecycleScope.launch {
                            val isBn = settings.language == AppLanguage.BN
                            if (target.engineType == CloneEngineType.WORK_PROFILE) {
                                val opened = withContext(Dispatchers.IO) {
                                    if (!WorkProfileHelper.isAppInstalledInWorkProfile(applicationContext, target.packageName)) {
                                        WorkProfileHelper.installExistingAppInWorkProfile(applicationContext, target.packageName)
                                    }
                                    WorkProfileHelper.launchAppInWorkProfile(applicationContext, target.packageName)
                                }
                                if (opened) {
                                    persistClones(
                                        clones.map {
                                            if (it.id == target.id) {
                                                it.copy(lastOpenedAt = System.currentTimeMillis())
                                            } else it
                                        }
                                    )
                                } else {
                                    statusMessage = if (isBn)
                                        "Work Profile-এ ${target.displayTitle} পাওয়া যায়নি। ওখানে অ্যাপটা ইনস্টল করুন অথবা Edit থেকে Sandbox-এ বদলান।"
                                    else
                                        "${target.displayTitle} is not available in the Work Profile yet. Install it there or switch this clone to Sandbox in Edit."
                                }
                                return@launch
                            }

                            when (val res = withContext(Dispatchers.IO) { engine.launchClone(target) }) {
                                is EngineResult.Success -> {
                                    persistClones(
                                        clones.map {
                                            if (it.id == target.id) {
                                                it.copy(lastOpenedAt = System.currentTimeMillis())
                                            } else it
                                        }
                                    )
                                }
                                is EngineResult.Failure -> {
                                    statusMessage = res.reason
                                }
                            }
                        }
                    },
                    onAddClone = { app, desc, preferred ->
                        createCloneFor(app, desc, preferred)
                    },
                    onDuplicateClone = { source ->
                        // Always creates the next isolated copy (automatically uses Sandbox if Work Profile slot is taken)
                        createCloneFor(
                            InstalledAppInfo(
                                packageName = source.packageName,
                                appName = source.appName,
                                accentHex = source.accentHex
                            ),
                            source.description,
                            preferredEngine = null
                        )
                    },
                    onUpdateClone = { updated ->
                        lifecycleScope.launch {
                            val previous = clones.find { it.id == updated.id }
                            var resolved = updated
                            if (previous != null && previous.engineType != updated.engineType) {
                                if (updated.engineType == CloneEngineType.WORK_PROFILE) {
                                    val status = WorkProfileHelper.getStatus(applicationContext)
                                    if (!status.hasProfile) {
                                        statusMessage = if (settings.language == AppLanguage.BN)
                                            "আগে Settings থেকে Work Profile তৈরি করুন"
                                        else
                                            "Create a Work Profile in Settings first"
                                        return@launch
                                    }
                                    withContext(Dispatchers.IO) {
                                        WorkProfileHelper.installExistingAppInWorkProfile(applicationContext, updated.packageName)
                                    }
                                    resolved = updated.copy(containerUserId = -1)
                                } else {
                                    val newSpace = repository.nextSandboxUserIdForPackage(
                                        clones.filterNot { it.id == updated.id },
                                        updated.packageName
                                    )
                                    withContext(Dispatchers.IO) {
                                        engine.createIsolatedClone(updated.packageName, newSpace)
                                    }
                                    resolved = updated.copy(containerUserId = newSpace)
                                }
                            }
                            persistClones(clones.map { if (it.id == resolved.id) resolved else it })
                        }
                    },
                    onDeleteClone = { id ->
                        val target = clones.find { it.id == id }
                        lifecycleScope.launch {
                            if (target != null && target.engineType == CloneEngineType.VIRTUAL_SANDBOX) {
                                withContext(Dispatchers.IO) {
                                    engine.removeClone(target.packageName, target.containerUserId)
                                }
                            }
                            persistClones(clones.filterNot { it.id == id })
                        }
                    },
                    onExportJson = {
                        repository.exportBackupJson(clones, settings)
                    },
                    onInstallGms = {
                        lifecycleScope.launch {
                            val activeSpaces = clones
                                .filter { it.engineType == CloneEngineType.VIRTUAL_SANDBOX }
                                .map { it.containerUserId }
                                .toSet()
                                .ifEmpty { setOf(0) }
                            var okCount = 0
                            var lastError: String? = null
                            for (space in activeSpaces) {
                                val res = withContext(Dispatchers.IO) { engine.installGms(space) }
                                if (res is EngineResult.Success) {
                                    okCount++
                                } else if (res is EngineResult.Failure) {
                                    lastError = res.reason
                                }
                            }
                            statusMessage = if (okCount > 0) {
                                if (settings.language == AppLanguage.BN)
                                    "Google Play Services (GMS) ${okCount}টি Sandbox স্পেসে চালু হয়েছে"
                                else
                                    "Google Play Services (GMS) enabled in $okCount Sandbox space(s)"
                            } else {
                                lastError ?: if (settings.language == AppLanguage.BN)
                                    "GMS চালু করা যায়নি"
                                else
                                    "Could not enable GMS"
                            }
                        }
                    },
                    onImportJson = { raw ->
                        val parsed = repository.parseBackupClones(raw)
                        if (parsed == null) {
                            statusMessage = if (settings.language == AppLanguage.BN)
                                "ব্যাকআপ ফাইল সঠিক নয়"
                            else
                                "Invalid backup file"
                        } else {
                            val existingIds = clones.map { it.id }.toSet()
                            val merged = clones + parsed.filterNot { it.id in existingIds }
                            persistClones(merged)
                            statusMessage = if (settings.language == AppLanguage.BN)
                                "${parsed.size}টি ক্লোন রিস্টোর হয়েছে"
                            else
                                "Restored ${parsed.size} clone(s)"
                        }
                    },
                    onReadSandboxLog = {
                        SandboxLogger.readCombinedLog(applicationContext, includeLogcat = true)
                    },
                    onClearSandboxLog = {
                        SandboxLogger.clear(applicationContext)
                        statusMessage = if (settings.language == AppLanguage.BN)
                            "স্যান্ডবক্স লগ পরিষ্কার করা হয়েছে"
                        else
                            "Sandbox log cleared"
                    },
                    onShowMessage = { msg ->
                        statusMessage = msg
                    }
                )
            }
        }
    }
}
