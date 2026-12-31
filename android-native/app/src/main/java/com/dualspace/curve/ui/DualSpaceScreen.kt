package com.dualspace.curve.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dualspace.curve.R
import com.dualspace.curve.admin.WorkProfileStatus
import com.dualspace.curve.data.AppLanguage
import com.dualspace.curve.data.AppSettings
import com.dualspace.curve.data.AppTab
import com.dualspace.curve.data.CloneEngineType
import com.dualspace.curve.data.ClonedApp
import com.dualspace.curve.data.EngineMode
import com.dualspace.curve.data.FilterMode
import com.dualspace.curve.data.InstalledAppInfo
import com.dualspace.curve.data.SortMode
import com.dualspace.curve.data.ViewMode
import com.dualspace.curve.data.formatDigits
import com.dualspace.curve.ui.theme.LocalCurvePalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DualSpaceScreen(
    clones: List<ClonedApp>,
    installedApps: List<InstalledAppInfo>,
    engineMode: EngineMode,
    workProfileStatus: WorkProfileStatus,
    settings: AppSettings,
    vaultPin: String?,
    statusMessage: String?,
    onClearStatus: () -> Unit,
    onUpdateSettings: (AppSettings) -> Unit,
    onSetVaultPin: (String?) -> Unit,
    onCreateWorkProfile: () -> Unit,
    onLaunchClone: (ClonedApp) -> Unit,
    onAddClone: (InstalledAppInfo, String, CloneEngineType?) -> Unit,
    onDuplicateClone: (ClonedApp) -> Unit,
    onUpdateClone: (ClonedApp) -> Unit,
    onDeleteClone: (String) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Unit,
    onInstallGms: () -> Unit,
    onReadSandboxLog: () -> String,
    onClearSandboxLog: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val isBn = settings.language == AppLanguage.BN
    val palette = LocalCurvePalette.current

    var activeTab by remember { mutableStateOf(AppTab.SPACE) }
    var editingClone by remember { mutableStateOf<ClonedApp?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(FilterMode.ALL) }
    var vaultUnlocked by remember { mutableStateOf(false) }

    val visibleClones = remember(clones) { clones.filterNot { it.hidden } }
    val hiddenClones = remember(clones) { clones.filter { it.hidden } }

    val filteredClones = remember(visibleClones, searchQuery, filterMode, settings.sortMode) {
        val q = searchQuery.trim().lowercase()
        val matched = visibleClones.filter { clone ->
            val passFilter = when (filterMode) {
                FilterMode.ALL -> true
                FilterMode.PINNED -> clone.pinned
                FilterMode.WITH_NOTE -> clone.description.isNotBlank()
            }
            if (!passFilter) return@filter false
            if (q.isEmpty()) true else {
                clone.appName.lowercase().contains(q) ||
                    clone.customLabel.lowercase().contains(q) ||
                    clone.description.lowercase().contains(q) ||
                    clone.cloneNumber.toString().contains(q)
            }
        }
        when (settings.sortMode) {
            SortMode.RECENT -> matched.sortedWith(
                compareByDescending<ClonedApp> { it.pinned }
                    .thenByDescending { it.lastOpenedAt ?: it.createdAt }
            )
            SortMode.NAME -> matched.sortedWith(
                compareByDescending<ClonedApp> { it.pinned }
                    .thenBy { it.displayTitle.lowercase() }
                    .thenBy { it.cloneNumber }
            )
            SortMode.NUMBER -> matched.sortedWith(
                compareByDescending<ClonedApp> { it.pinned }
                    .thenBy { it.cloneNumber }
                    .thenBy { it.displayTitle.lowercase() }
            )
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMessage)
            onClearStatus()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = 86.dp)
                )
            },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.dualspace_logo),
                                contentDescription = "DualSpace Curve",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "DualSpace",
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                onUpdateSettings(settings.copy(darkTheme = !settings.darkTheme))
                            }
                        ) {
                            Icon(
                                imageVector = if (settings.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isBn) "থিম বদলান" else "Toggle theme"
                            )
                        }
                        Button(
                            onClick = { showAddSheet = true },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.padding(end = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBn) "ক্লোন" else "Clone", maxLines = 1)
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (activeTab) {
                    AppTab.SPACE -> SpaceTabContent(
                        filteredClones = filteredClones,
                        totalVisibleCount = visibleClones.size,
                        engineMode = engineMode,
                        settings = settings,
                        searchQuery = searchQuery,
                        filterMode = filterMode,
                        onSearchChange = { searchQuery = it },
                        onFilterChange = { filterMode = it },
                        onUpdateSettings = onUpdateSettings,
                        onLaunchClone = onLaunchClone,
                        onEditClone = { editingClone = it }
                    )
                    AppTab.APPS -> AppsLibraryTab(
                        installedApps = installedApps,
                        clones = clones,
                        settings = settings,
                        onQuickClone = { app ->
                            onAddClone(app, "", null)
                        }
                    )
                    AppTab.VAULT -> VaultTab(
                        hiddenClones = hiddenClones,
                        settings = settings,
                        savedPin = vaultPin,
                        unlocked = vaultUnlocked,
                        onUnlock = { vaultUnlocked = true },
                        onLock = { vaultUnlocked = false },
                        onSetPin = { onSetVaultPin(it) },
                        onLaunchClone = onLaunchClone,
                        onEditClone = { editingClone = it },
                        onUnhideClone = { onUpdateClone(it.copy(hidden = false)) }
                    )
                    AppTab.SETTINGS -> SettingsTab(
                        settings = settings,
                        engineMode = engineMode,
                        workProfileStatus = workProfileStatus,
                        hasVaultPin = vaultPin != null,
                        cloneCount = clones.size,
                        onUpdateSettings = onUpdateSettings,
                        onClearVaultPin = {
                            onSetVaultPin(null)
                            vaultUnlocked = false
                        },
                        onCreateWorkProfile = onCreateWorkProfile,
                        onExportJson = onExportJson,
                        onImportJson = onImportJson,
                        onInstallGms = onInstallGms,
                        onReadSandboxLog = onReadSandboxLog,
                        onClearSandboxLog = onClearSandboxLog,
                        onShowMessage = onShowMessage
                    )
                }
            }
        }

        CurvedBottomDock(
            activeTab = activeTab,
            isBn = isBn,
            hiddenCount = hiddenClones.size,
            onSelectTab = { tab ->
                if (tab != AppTab.VAULT) {
                    vaultUnlocked = false
                }
                activeTab = tab
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }

    editingClone?.let { current ->
        EditCloneDialog(
            clone = current,
            isBn = isBn,
            hasWorkProfile = workProfileStatus.hasProfile,
            onDismiss = { editingClone = null },
            onSave = { updated ->
                onUpdateClone(updated)
                editingClone = null
            },
            onDuplicate = {
                onDuplicateClone(current)
                editingClone = null
            },
            onDelete = {
                onDeleteClone(current.id)
                editingClone = null
            }
        )
    }

    if (showAddSheet) {
        AddCloneDialog(
            apps = installedApps,
            isBn = isBn,
            hasWorkProfile = workProfileStatus.hasProfile,
            onDismiss = { showAddSheet = false },
            onConfirm = { app, desc, preferred ->
                onAddClone(app, desc, preferred)
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun SpaceTabContent(
    filteredClones: List<ClonedApp>,
    totalVisibleCount: Int,
    engineMode: EngineMode,
    settings: AppSettings,
    searchQuery: String,
    filterMode: FilterMode,
    onSearchChange: (String) -> Unit,
    onFilterChange: (FilterMode) -> Unit,
    onUpdateSettings: (AppSettings) -> Unit,
    onLaunchClone: (ClonedApp) -> Unit,
    onEditClone: (ClonedApp) -> Unit
) {
    val isBn = settings.language == AppLanguage.BN
    val palette = LocalCurvePalette.current

    val modeLabel = remember(engineMode, isBn) {
        when (engineMode) {
            EngineMode.VIRTUAL_SANDBOX -> if (isBn) "BlackBox স্যান্ডবক্স" else "BlackBox Sandbox"
            EngineMode.MANAGED_PROFILE -> if (isBn) "ওয়ার্ক প্রোফাইল মোড" else "Work Profile Mode"
        }
    }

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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) "আমার ক্লোন স্পেস" else "My Clone Space",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$modeLabel · ${formatDigits(totalVisibleCount, settings.numeralStyle)} ${if (isBn) "টি" else "clones"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.subtleFill)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .clickable {
                        val nextLang = if (isBn) AppLanguage.EN else AppLanguage.BN
                        onUpdateSettings(settings.copy(language = nextLang))
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (isBn) "EN" else "বাংলা",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = {
                Text(if (isBn) "নাম, নাম্বার বা বিবরণ খুঁজুন..." else "Search name, number or note...")
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolbarChip(
                label = if (isBn) "সব" else "All",
                active = filterMode == FilterMode.ALL,
                onClick = { onFilterChange(FilterMode.ALL) }
            )
            ToolbarChip(
                label = if (isBn) "পিন্ড" else "Pinned",
                active = filterMode == FilterMode.PINNED,
                onClick = { onFilterChange(FilterMode.PINNED) }
            )
            ToolbarChip(
                label = if (isBn) "নোটসহ" else "Notes",
                active = filterMode == FilterMode.WITH_NOTE,
                onClick = { onFilterChange(FilterMode.WITH_NOTE) }
            )
            ToolbarChip(
                label = when (settings.sortMode) {
                    SortMode.RECENT -> if (isBn) "সাজানো: সাম্প্রতিক" else "Sort: Recent"
                    SortMode.NAME -> if (isBn) "সাজানো: নাম" else "Sort: Name"
                    SortMode.NUMBER -> if (isBn) "সাজানো: নং" else "Sort: #"
                },
                active = false,
                onClick = {
                    val next = when (settings.sortMode) {
                        SortMode.RECENT -> SortMode.NAME
                        SortMode.NAME -> SortMode.NUMBER
                        SortMode.NUMBER -> SortMode.RECENT
                    }
                    onUpdateSettings(settings.copy(sortMode = next))
                }
            )
            ToolbarChip(
                label = if (isBn) "গ্রুপ" else "Group",
                active = settings.groupByApp,
                onClick = { onUpdateSettings(settings.copy(groupByApp = !settings.groupByApp)) }
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.subtleFill)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                    .clickable {
                        val next = if (settings.viewMode == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID
                        onUpdateSettings(settings.copy(viewMode = next))
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (settings.viewMode == ViewMode.GRID) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                    contentDescription = if (isBn) "ভিউ বদলান" else "Toggle view",
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (filteredClones.isEmpty()) {
            EmptyCard(
                title = if (totalVisibleCount == 0) {
                    if (isBn) "এখনো কোনো ক্লোন নেই" else "No clones yet"
                } else {
                    if (isBn) "কোনো মিল পাওয়া যায়নি" else "No matches found"
                },
                subtitle = if (isBn)
                    "উপরের 'ক্লোন' বা নিচের 'Apps' ট্যাব থেকে অ্যাপ যোগ করুন"
                else
                    "Tap Clone above or open the Apps tab to create numbered clones"
            )
        } else if (settings.viewMode == ViewMode.GRID) {
            if (settings.groupByApp) {
                val grouped = remember(filteredClones) {
                    filteredClones.groupBy { it.packageName }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    grouped.forEach { (pkg, groupItems) ->
                        item(key = "header_$pkg", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = "${groupItems.first().appName} (${formatDigits(groupItems.size, settings.numeralStyle)})",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                            )
                        }
                        items(items = groupItems, key = { it.id }) { clone ->
                            CloneGridCard(
                                clone = clone,
                                settings = settings,
                                onClick = { onLaunchClone(clone) },
                                onEdit = { onEditClone(clone) }
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 110.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items = filteredClones, key = { it.id }) { clone ->
                        CloneGridCard(
                            clone = clone,
                            settings = settings,
                            onClick = { onLaunchClone(clone) },
                            onEdit = { onEditClone(clone) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 110.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items = filteredClones, key = { it.id }) { clone ->
                    CloneListRow(
                        clone = clone,
                        settings = settings,
                        onClick = { onLaunchClone(clone) },
                        onEdit = { onEditClone(clone) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolbarChip(label: String, active: Boolean, onClick: () -> Unit) {
    val palette = LocalCurvePalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) palette.chipActiveBg else palette.subtleFill)
            .border(1.dp, if (active) palette.chipActiveBg else palette.cardBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (active) palette.chipActiveText else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CloneGridCard(
    clone: ClonedApp,
    settings: AppSettings,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val isBn = settings.language == AppLanguage.BN
    val haptics = LocalHapticFeedback.current
    val palette = LocalCurvePalette.current
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(palette.cardTop, palette.cardBottom)))
            .border(1.dp, palette.cardBorder, shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEdit()
                }
            )
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.size(58.dp)) {
                    RealAppIcon(
                        packageName = clone.packageName,
                        fallbackLabel = clone.displayTitle,
                        accentHex = clone.accentHex,
                        size = 52.dp,
                        cornerRadius = 16.dp
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.badgeBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = formatDigits(clone.cloneNumber, settings.numeralStyle),
                            color = palette.badgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = if (isBn) "এডিট" else "Edit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = clone.displayTitle,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (clone.pinned) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(Modifier.height(3.dp))

            Text(
                text = clone.description.ifBlank {
                    if (isBn) "বিবরণ যোগ করুন..." else "Add a note..."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = clone.formattedNumber(settings.language, settings.numeralStyle),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                EngineBadge(engineType = clone.engineType)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CloneListRow(
    clone: ClonedApp,
    settings: AppSettings,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val isBn = settings.language == AppLanguage.BN
    val haptics = LocalHapticFeedback.current
    val palette = LocalCurvePalette.current
    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(listOf(palette.cardTop, palette.cardBottom)))
            .border(1.dp, palette.cardBorder, shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEdit()
                }
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(50.dp)) {
            RealAppIcon(
                packageName = clone.packageName,
                fallbackLabel = clone.displayTitle,
                accentHex = clone.accentHex,
                size = 46.dp,
                cornerRadius = 14.dp
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.badgeBg)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = formatDigits(clone.cloneNumber, settings.numeralStyle),
                    color = palette.badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = clone.displayTitle,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = clone.formattedNumber(settings.language, settings.numeralStyle),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(6.dp))
                EngineBadge(engineType = clone.engineType)
                if (clone.pinned) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Text(
                text = clone.description.ifBlank {
                    if (isBn) "বিবরণ যোগ করুন..." else "Add a note..."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = if (isBn) "এডিট" else "Edit",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CurvedBottomDock(
    activeTab: AppTab,
    isBn: Boolean,
    hiddenCount: Int,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCurvePalette.current
    val shape = RoundedCornerShape(28.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.dockBackground)
            .border(1.dp, palette.cardBorder, shape)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        DockItem(
            icon = Icons.Rounded.Layers,
            label = if (isBn) "স্পেস" else "Space",
            selected = activeTab == AppTab.SPACE,
            onClick = { onSelectTab(AppTab.SPACE) }
        )
        DockItem(
            icon = Icons.Rounded.Apps,
            label = if (isBn) "অ্যাপস" else "Apps",
            selected = activeTab == AppTab.APPS,
            onClick = { onSelectTab(AppTab.APPS) }
        )
        DockItem(
            icon = Icons.Rounded.Lock,
            label = if (hiddenCount > 0) {
                if (isBn) "ভল্ট ($hiddenCount)" else "Vault ($hiddenCount)"
            } else {
                if (isBn) "ভল্ট" else "Vault"
            },
            selected = activeTab == AppTab.VAULT,
            onClick = { onSelectTab(AppTab.VAULT) }
        )
        DockItem(
            icon = Icons.Rounded.Settings,
            label = if (isBn) "সেটিংস" else "Settings",
            selected = activeTab == AppTab.SETTINGS,
            onClick = { onSelectTab(AppTab.SETTINGS) }
        )
    }
}

@Composable
private fun RowScope.DockItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalCurvePalette.current
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) palette.accentGlow else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EngineBadge(engineType: CloneEngineType) {
    val isWp = engineType == CloneEngineType.WORK_PROFILE
    val bg = if (isWp) Color(0x2210B981) else Color(0x223B82F6)
    val fg = if (isWp) Color(0xFF10B981) else Color(0xFF60A5FA)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = if (isWp) "Work" else "Sandbox",
            color = fg,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EditCloneDialog(
    clone: ClonedApp,
    isBn: Boolean,
    hasWorkProfile: Boolean,
    onDismiss: () -> Unit,
    onSave: (ClonedApp) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var description by remember(clone.id) { mutableStateOf(clone.description) }
    var customLabel by remember(clone.id) { mutableStateOf(clone.customLabel) }
    var pinned by remember(clone.id) { mutableStateOf(clone.pinned) }
    var hidden by remember(clone.id) { mutableStateOf(clone.hidden) }
    var engineType by remember(clone.id) { mutableStateOf(clone.engineType) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RealAppIcon(
                    packageName = clone.packageName,
                    fallbackLabel = clone.displayTitle,
                    accentHex = clone.accentHex,
                    size = 38.dp,
                    cornerRadius = 12.dp
                )
                Spacer(Modifier.width(10.dp))
                Text("${clone.appName} #${clone.cloneNumber}", fontSize = 17.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isBn) "ডেসক্রিপশন / নোট" else "Description / Note") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    label = { Text(if (isBn) "কাস্টম নাম (ঐচ্ছিক)" else "Custom label (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToolbarChip(
                        label = if (hasWorkProfile) "Work Profile" else "Work (Setup)",
                        active = engineType == CloneEngineType.WORK_PROFILE,
                        onClick = { engineType = CloneEngineType.WORK_PROFILE }
                    )
                    ToolbarChip(
                        label = "Sandbox",
                        active = engineType == CloneEngineType.VIRTUAL_SANDBOX,
                        onClick = { engineType = CloneEngineType.VIRTUAL_SANDBOX }
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isBn) "উপরে পিন করুন" else "Pin to top", fontSize = 14.sp)
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "ভল্টে লুকিয়ে রাখুন" else "Hide to Vault", fontSize = 14.sp)
                    }
                    Switch(checked = hidden, onCheckedChange = { hidden = it })
                }
                FilledTonalButton(
                    onClick = onDuplicate,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBn) "আরেকটি ক্লোন তৈরি করুন" else "Clone another copy")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isBn) "মুছুন" else "Delete")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        clone.copy(
                            description = description.trim(),
                            customLabel = customLabel.trim(),
                            pinned = pinned,
                            hidden = hidden,
                            engineType = engineType
                        )
                    )
                }
            ) {
                Text(if (isBn) "সেভ" else "Save")
            }
        }
    )
}

@Composable
private fun AddCloneDialog(
    apps: List<InstalledAppInfo>,
    isBn: Boolean,
    hasWorkProfile: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (InstalledAppInfo, String, CloneEngineType?) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(apps.firstOrNull()) }
    var description by remember { mutableStateOf("") }
    var preferredEngine by remember { mutableStateOf<CloneEngineType?>(null) }

    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter {
            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "নতুন ক্লোন তৈরি করুন" else "Create Isolated Clone") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (apps.isEmpty()) {
                    Text(if (isBn) "কোনো অ্যাপ পাওয়া যায়নি।" else "No installed apps found.")
                } else {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text(if (isBn) "অ্যাপ খুঁজুন..." else "Search installed apps...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                    ) {
                        items(items = filtered, key = { it.packageName }) { app ->
                            val active = selected?.packageName == app.packageName
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        else Color.Transparent
                                    )
                                    .clickable { selected = app }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RealAppIcon(
                                    packageName = app.packageName,
                                    fallbackLabel = app.appName,
                                    accentHex = app.accentHex,
                                    size = 38.dp,
                                    cornerRadius = 11.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ToolbarChip(
                            label = if (isBn) "অটো" else "Auto",
                            active = preferredEngine == null,
                            onClick = { preferredEngine = null }
                        )
                        ToolbarChip(
                            label = if (hasWorkProfile) "Work Profile" else "Work (Setup)",
                            active = preferredEngine == CloneEngineType.WORK_PROFILE,
                            onClick = { preferredEngine = CloneEngineType.WORK_PROFILE }
                        )
                        ToolbarChip(
                            label = "Sandbox",
                            active = preferredEngine == CloneEngineType.VIRTUAL_SANDBOX,
                            onClick = { preferredEngine = CloneEngineType.VIRTUAL_SANDBOX }
                        )
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(if (isBn) "ডেসক্রিপশন (ঐচ্ছিক)" else "Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        },
        confirmButton = {
            Button(
                enabled = selected != null,
                onClick = { selected?.let { onConfirm(it, description.trim(), preferredEngine) } }
            ) {
                Text(if (isBn) "ক্লোন করুন" else "Clone")
            }
        }
    )
}
