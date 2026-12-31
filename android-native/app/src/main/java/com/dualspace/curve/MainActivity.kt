package com.dualspace.curve

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.dualspace.curve.data.AppLanguage
import com.dualspace.curve.data.CloneRepository
import com.dualspace.curve.data.ClonedApp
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
            var darkTheme by remember { mutableStateOf(repository.loadDarkTheme()) }
            var language by remember { mutableStateOf(repository.loadLanguage()) }
            var clones by remember { mutableStateOf(repository.loadClones()) }
            var statusMessage by remember { mutableStateOf<String?>(null) }
            val installedApps by remember { mutableStateOf(engine.getInstalledApps()) }

            fun persist(next: List<ClonedApp>) {
                val sorted = next.sortedWith(
                    compareByDescending<ClonedApp> { it.pinned }
                        .thenByDescending { it.lastOpenedAt ?: it.createdAt }
                )
                clones = sorted
                repository.saveClones(sorted)
            }

            DualSpaceCurveTheme(darkTheme = darkTheme) {
                DualSpaceScreen(
                    clones = clones,
                    installedApps = installedApps,
                    engineMode = engine.mode,
                    language = language,
                    darkTheme = darkTheme,
                    statusMessage = statusMessage,
                    onClearStatus = { statusMessage = null },
                    onToggleLanguage = {
                        val next = if (language == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
                        language = next
                        repository.saveLanguage(next)
                    },
                    onToggleTheme = {
                        val next = !darkTheme
                        darkTheme = next
                        repository.saveDarkTheme(next)
                    },
                    onLaunchClone = { target ->
                        lifecycleScope.launch {
                            when (val res = withContext(Dispatchers.IO) { engine.launchClone(target) }) {
                                is EngineResult.Success -> {
                                    persist(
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
                    onAddClone = { app, description ->
                        lifecycleScope.launch {
                            val cloneNumber = repository.nextCloneNumber(clones, app.packageName)
                            val containerId = repository.nextContainerUserId(clones)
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
                                description = description,
                                accentHex = app.accentHex
                            )
                            persist(listOf(created) + clones)
                            statusMessage = when {
                                res is EngineResult.Failure -> res.reason
                                language == AppLanguage.BN ->
                                    "${app.appName} ${created.formattedNumber(language)} ক্লোন তৈরি হয়েছে"
                                else ->
                                    "${app.appName} ${created.formattedNumber(language)} cloned"
                            }
                        }
                    },
                    onUpdateClone = { updated ->
                        persist(clones.map { if (it.id == updated.id) updated else it })
                    },
                    onDeleteClone = { id ->
                        val target = clones.find { it.id == id }
                        lifecycleScope.launch {
                            if (target != null) {
                                withContext(Dispatchers.IO) {
                                    engine.removeClone(target.packageName, target.containerUserId)
                                }
                            }
                            persist(clones.filterNot { it.id == id })
                        }
                    }
                )
            }
        }
    }
}
