package com.dualspace.curve.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.dualspace.curve.admin.WorkProfileStatus
import com.dualspace.curve.data.AppLanguage
import com.dualspace.curve.data.AppSettings
import com.dualspace.curve.data.ClonedApp
import com.dualspace.curve.data.EngineMode
import com.dualspace.curve.data.InstalledAppInfo
import com.dualspace.curve.data.NumeralStyle
import com.dualspace.curve.data.ViewMode
import com.dualspace.curve.data.formatDigits
import com.dualspace.curve.ui.theme.LocalCurvePalette

@Composable
fun AppsLibraryTab(
    installedApps: List<InstalledAppInfo>,
    clones: List<ClonedApp>,
    settings: AppSettings,
    onQuickClone: (InstalledAppInfo) -> Unit
) {
    val isBn = settings.language == AppLanguage.BN
    val palette = LocalCurvePalette.current
    var query by remember { mutableStateOf("") }

    val cloneCounts = remember(clones) {
        clones.groupingBy { it.packageName }.eachCount()
    }
    val filtered = remember(installedApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) installedApps else installedApps.filter {
            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = if (isBn) "ইনস্টলড অ্যাপস" else "Installed Apps",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isBn)
                "যেকোনো অ্যাপের পাশে + চাপলেই সাথে সাথে আলাদা ক্লোন তৈরি হবে"
            else
                "Tap + next to any app to instantly create an isolated clone",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = {
                Text(if (isBn) "অ্যাপের নাম বা প্যাকেজ খুঁজুন..." else "Search installed apps...")
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        )

        if (filtered.isEmpty()) {
            EmptyCard(
                title = if (isBn) "কোনো অ্যাপ পাওয়া যায়নি" else "No apps found",
                subtitle = if (isBn) "অন্য নাম লিখে খুঁজে দেখুন" else "Try a different search query"
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 110.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items = filtered, key = { it.packageName }) { app ->
                    val count = cloneCounts[app.packageName] ?: 0
                    val shape = RoundedCornerShape(22.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(Brush.linearGradient(listOf(palette.cardTop, palette.cardBottom)))
                            .border(1.dp, palette.cardBorder, shape)
                            .clickable { onQuickClone(app) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RealAppIcon(
                            packageName = app.packageName,
                            fallbackLabel = app.appName,
                            accentHex = app.accentHex,
                            size = 46.dp,
                            cornerRadius = 14.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (count > 0) {
                                    val c = formatDigits(count, settings.numeralStyle)
                                    if (isBn) "${c}টি ক্লোন আছে" else "$c clone${if (count > 1) "s" else ""} created"
                                } else app.packageName,
                                fontSize = 12.sp,
                                color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalIconButton(
                            onClick = { onQuickClone(app) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VaultTab(
    hiddenClones: List<ClonedApp>,
    settings: AppSettings,
    savedPin: String?,
    unlocked: Boolean,
    onUnlock: () -> Unit,
    onLock: () -> Unit,
    onSetPin: (String) -> Unit,
    onLaunchClone: (ClonedApp) -> Unit,
    onEditClone: (ClonedApp) -> Unit,
    onUnhideClone: (ClonedApp) -> Unit
) {
    val isBn = settings.language == AppLanguage.BN
    val palette = LocalCurvePalette.current
    var enteredPin by remember(savedPin, unlocked) { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (isBn) "প্রাইভেট ভল্ট" else "Private Vault",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isBn)
                        "লুকানো ক্লোনগুলো ৪-ডিজিট PIN দিয়ে সুরক্ষিত"
                    else
                        "Hidden clones protected by a 4-digit PIN",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (unlocked && savedPin != null) {
                TextButton(onClick = onLock) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "লক" else "Lock")
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (!unlocked || savedPin == null) {
            val isSettingUp = savedPin == null
            val shape = RoundedCornerShape(28.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(palette.cardTop, palette.cardBottom)))
                    .border(1.dp, palette.cardBorder, shape)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(palette.accentGlow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSettingUp) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = when {
                        isSettingUp && isBn -> "নতুন ৪-ডিজিট PIN সেট করুন"
                        isSettingUp -> "Set a 4-digit Vault PIN"
                        isBn -> "ভল্ট আনলক করতে PIN দিন"
                        else -> "Enter PIN to unlock Vault"
                    },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    repeat(4) { index ->
                        val filled = index < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else palette.subtleFill
                                )
                                .border(
                                    1.dp,
                                    if (filled) MaterialTheme.colorScheme.primary else palette.cardBorder,
                                    CircleShape
                                )
                        )
                    }
                }

                if (pinError != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(pinError ?: "", color = palette.danger, fontSize = 12.sp)
                }

                Spacer(Modifier.height(20.dp))

                val keys = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "⌫")
                )
                keys.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(vertical = 6.dp)
                    ) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .size(width = 72.dp, height = 52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.subtleFill)
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                                    .clickable {
                                        pinError = null
                                        when (key) {
                                            "C" -> enteredPin = ""
                                            "⌫" -> if (enteredPin.isNotEmpty()) {
                                                enteredPin = enteredPin.dropLast(1)
                                            }
                                            else -> if (enteredPin.length < 4) {
                                                val next = enteredPin + key
                                                enteredPin = next
                                                if (next.length == 4) {
                                                    if (isSettingUp) {
                                                        onSetPin(next)
                                                        onUnlock()
                                                        enteredPin = ""
                                                    } else if (next == savedPin) {
                                                        onUnlock()
                                                        enteredPin = ""
                                                    } else {
                                                        pinError = if (isBn) "PIN ভুল হয়েছে" else "Incorrect PIN"
                                                        enteredPin = ""
                                                    }
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        } else if (hiddenClones.isEmpty()) {
            EmptyCard(
                title = if (isBn) "ভল্টে কোনো ক্লোন নেই" else "Vault is empty",
                subtitle = if (isBn)
                    "যেকোনো ক্লোনের Edit খুলে 'Hide to Vault' অন করুন"
                else
                    "Open any clone's Edit dialog and toggle 'Hide to Vault'"
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 110.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items = hiddenClones, key = { it.id }) { clone ->
                    val shape = RoundedCornerShape(22.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(Brush.linearGradient(listOf(palette.cardTop, palette.cardBottom)))
                            .border(1.dp, palette.cardBorder, shape)
                            .clickable { onLaunchClone(clone) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RealAppIcon(
                            packageName = clone.packageName,
                            fallbackLabel = clone.displayTitle,
                            accentHex = clone.accentHex,
                            size = 46.dp,
                            cornerRadius = 14.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${clone.displayTitle} ${clone.formattedNumber(settings.language, settings.numeralStyle)}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = clone.description.ifBlank {
                                    if (isBn) "ভল্টে সুরক্ষিত" else "Hidden in Vault"
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onUnhideClone(clone) }) {
                            Icon(
                                Icons.Rounded.Visibility,
                                contentDescription = if (isBn) "বের করুন" else "Unhide"
                            )
                        }
                        IconButton(onClick = { onEditClone(clone) }) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = if (isBn) "এডিট" else "Edit"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsTab(
    settings: AppSettings,
    engineMode: EngineMode,
    workProfileStatus: WorkProfileStatus,
    hasVaultPin: Boolean,
    cloneCount: Int,
    onUpdateSettings: (AppSettings) -> Unit,
    onClearVaultPin: () -> Unit,
    onCreateWorkProfile: () -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Unit,
    onInstallGms: () -> Unit,
    onReadSandboxLog: () -> String,
    onClearSandboxLog: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val isBn = settings.language == AppLanguage.BN
    val palette = LocalCurvePalette.current
    val context = LocalContext.current
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var sandboxLogText by remember { mutableStateOf("") }
    var loadingLog by remember { mutableStateOf(false) }

    fun refreshSandboxLog() {
        loadingLog = true
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching { onReadSandboxLog() }.getOrElse { "Error reading log: ${it.message}" }
            }
            sandboxLogText = loaded
            loadingLog = false
        }
    }

    LaunchedEffect(Unit) {
        refreshSandboxLog()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val payload = onExportJson()
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(payload.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }
                if (!content.isNullOrBlank()) {
                    onImportJson(content)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp)
            .padding(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isBn) "সেটিংস" else "Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = when (engineMode) {
                EngineMode.VIRTUAL_SANDBOX -> if (isBn)
                    "BlackBox স্যান্ডবক্স ইঞ্জিন সক্রিয় · ${formatDigits(cloneCount, settings.numeralStyle)}টি ক্লোন"
                else
                    "BlackBox Sandbox Engine Active · ${formatDigits(cloneCount, settings.numeralStyle)} clones"
                EngineMode.MANAGED_PROFILE -> if (isBn)
                    "ওয়ার্ক প্রোফাইল মোড"
                else
                    "Work Profile Mode"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SettingsCard(
            title = if (isBn) "হাইব্রিড ইঞ্জিন · Work Profile (OS আইসোলেশন)" else "Hybrid Engine · Work Profile (OS Isolation)"
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = if (workProfileStatus.hasProfile) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        workProfileStatus.isProfileOwner && isBn -> "সক্রিয় (DualSpace Owner)"
                        workProfileStatus.isProfileOwner -> "Active (DualSpace Owner)"
                        workProfileStatus.hasProfile && isBn -> "Work Profile পাওয়া গেছে"
                        workProfileStatus.hasProfile -> "Work Profile detected"
                        isBn -> "এখনো তৈরি করা হয়নি"
                        else -> "Not set up yet"
                    },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = if (workProfileStatus.hasProfile) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isBn)
                    "১ম ক্লোন (#1) ফোনের আসল Work Profile-এ ক্র্যাশ ছাড়া চলবে (Facebook, Brave, Chrome, Trust Wallet)। অতিরিক্ত ক্লোন (#2, #3, #4...) অটোমেটিক BlackBox Sandbox-এ আলাদাভাবে চলবে।"
                else
                    "#1 clone runs natively inside Android Work Profile with zero crashes (Facebook, Brave, Chrome, Trust Wallet). Extra clones (#2, #3, #4...) run separately in BlackBox Sandbox.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )
            if (!workProfileStatus.hasProfile) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onCreateWorkProfile,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBn) "Work Profile তৈরি করুন" else "Create Work Profile")
                }
            }
        }

        SettingsCard(title = if (isBn) "ভাষা ও সংখ্যা" else "Language & Numerals") {
            SettingsToggleRow(
                label = if (isBn) "অ্যাপের ভাষা" else "App Language",
                subtitle = if (isBn) "বাংলা / English" else "English / বাংলা"
            ) {
                SegmentedPill(
                    leftLabel = "EN",
                    rightLabel = "বাংলা",
                    leftSelected = settings.language == AppLanguage.EN,
                    onSelectLeft = { onUpdateSettings(settings.copy(language = AppLanguage.EN)) },
                    onSelectRight = { onUpdateSettings(settings.copy(language = AppLanguage.BN)) }
                )
            }
            HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 8.dp))
            SettingsToggleRow(
                label = if (isBn) "সংখ্যার ধরন" else "Numeral Style",
                subtitle = if (isBn) "1, 2, 3 বা ১, ২, ৩" else "Western or Bangla digits"
            ) {
                SegmentedPill(
                    leftLabel = "1,2,3",
                    rightLabel = "১,২,৩",
                    leftSelected = settings.numeralStyle == NumeralStyle.EN,
                    onSelectLeft = { onUpdateSettings(settings.copy(numeralStyle = NumeralStyle.EN)) },
                    onSelectRight = { onUpdateSettings(settings.copy(numeralStyle = NumeralStyle.BN)) }
                )
            }
        }

        SettingsCard(title = if (isBn) "থিম ও লেআউট" else "Appearance & Layout") {
            SettingsToggleRow(
                label = if (isBn) "ডার্ক মোড" else "Dark Theme",
                subtitle = if (isBn) "Obsidian কার্ভড থিম" else "Obsidian dark or Crisp light"
            ) {
                Switch(
                    checked = settings.darkTheme,
                    onCheckedChange = { onUpdateSettings(settings.copy(darkTheme = it)) }
                )
            }
            HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 8.dp))
            SettingsToggleRow(
                label = if (isBn) "ডিফল্ট ভিউ" else "Layout View",
                subtitle = if (isBn) "গ্রিড বা লিস্ট" else "Grid cards or List rows"
            ) {
                SegmentedPill(
                    leftLabel = if (isBn) "গ্রিড" else "Grid",
                    rightLabel = if (isBn) "লিস্ট" else "List",
                    leftSelected = settings.viewMode == ViewMode.GRID,
                    onSelectLeft = { onUpdateSettings(settings.copy(viewMode = ViewMode.GRID)) },
                    onSelectRight = { onUpdateSettings(settings.copy(viewMode = ViewMode.LIST)) }
                )
            }
            HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 8.dp))
            SettingsToggleRow(
                label = if (isBn) "অ্যাপ অনুযায়ী গ্রুপ" else "Group by App",
                subtitle = if (isBn) "একই অ্যাপের ক্লোন একসাথে রাখুন" else "Group numbered clones together"
            ) {
                Switch(
                    checked = settings.groupByApp,
                    onCheckedChange = { onUpdateSettings(settings.copy(groupByApp = it)) }
                )
            }
        }

        SettingsCard(title = if (isBn) "ভার্চুয়াল ইঞ্জিন ও ব্যাকআপ" else "Sandbox Engine & Backup") {
            if (engineMode == EngineMode.VIRTUAL_SANDBOX) {
                Button(
                    onClick = onInstallGms,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isBn) "Google Play Services (GMS) চালু করুন"
                        else "Enable Google Play Services (GMS)"
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = { exportLauncher.launch("dualspace-curve-backup.json") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBn) "ব্যাকআপ" else "Export")
                }
                FilledTonalButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBn) "রিস্টোর" else "Import")
                }
            }
            if (hasVaultPin) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClearVaultPin,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBn) "ভল্ট PIN রিসেট করুন" else "Reset Vault PIN")
                }
            }
        }

        SettingsCard(
            title = if (isBn) "স্যান্ডবক্স ডায়াগনস্টিক লগ (Crash & Logcat)" else "Sandbox Diagnostics Log (Crash & Logcat)"
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BugReport,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isBn)
                        "কোনো অ্যাপ স্যান্ডবক্সে আটকে গেলে বা ক্র্যাশ করলে নিচের Copy বাটনে চাপ দিয়ে লগটি পাঠান।"
                    else
                        "If any app hangs or crashes in Sandbox, tap Copy below and share this exact log.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 110.dp, max = 220.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A0D14))
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .padding(10.dp)
            ) {
                val vScroll = rememberScrollState()
                val hScroll = rememberScrollState()
                Text(
                    text = when {
                        loadingLog -> if (isBn) "লগ লোড হচ্ছে..." else "Loading log..."
                        sandboxLogText.isBlank() -> if (isBn) "এখনো কোনো লগ নেই" else "No log recorded yet"
                        else -> sandboxLogText
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = Color(0xFFD6E2FF),
                    modifier = Modifier
                        .verticalScroll(vScroll)
                        .horizontalScroll(hScroll)
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { refreshSandboxLog() },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "রিফ্রেশ" else "Refresh", fontSize = 12.sp, maxLines = 1)
                }
                Button(
                    onClick = {
                        val content = sandboxLogText
                        if (content.isNotBlank()) {
                            runCatching {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("DualSpace Sandbox Log", content))
                            }
                            onShowMessage(
                                if (isBn) "স্যান্ডবক্স লগ কপি হয়েছে" else "Sandbox log copied"
                            )
                        } else {
                            refreshSandboxLog()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "কপি" else "Copy", fontSize = 12.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        onClearSandboxLog()
                        refreshSandboxLog()
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "মুছুন" else "Clear", fontSize = 12.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalCurvePalette.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(palette.cardTop, palette.cardBottom)))
            .border(1.dp, palette.cardBorder, shape)
            .padding(16.dp)
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    subtitle: String,
    control: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = label, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        control()
    }
}

@Composable
private fun SegmentedPill(
    leftLabel: String,
    rightLabel: String,
    leftSelected: Boolean,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit
) {
    val palette = LocalCurvePalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.subtleFill)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(11.dp))
                .background(if (leftSelected) palette.chipActiveBg else Color.Transparent)
                .clickable(onClick = onSelectLeft)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = leftLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (leftSelected) palette.chipActiveText else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(11.dp))
                .background(if (!leftSelected) palette.chipActiveBg else Color.Transparent)
                .clickable(onClick = onSelectRight)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = rightLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (!leftSelected) palette.chipActiveText else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EmptyCard(title: String, subtitle: String) {
    val palette = LocalCurvePalette.current
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(palette.cardTop, palette.cardBottom)))
            .border(1.dp, palette.cardBorder, shape)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
        }
    }
}
