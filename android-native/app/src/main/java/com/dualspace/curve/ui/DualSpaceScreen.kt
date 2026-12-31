package com.dualspace.curve.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dualspace.curve.data.AppLanguage
import com.dualspace.curve.data.ClonedApp
import com.dualspace.curve.data.EngineMode
import com.dualspace.curve.data.InstalledAppInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DualSpaceScreen(
    clones: List<ClonedApp>,
    installedApps: List<InstalledAppInfo>,
    engineMode: EngineMode,
    language: AppLanguage,
    darkTheme: Boolean,
    statusMessage: String?,
    onClearStatus: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onLaunchClone: (ClonedApp) -> Unit,
    onAddClone: (InstalledAppInfo, String) -> Unit,
    onUpdateClone: (ClonedApp) -> Unit,
    onDeleteClone: (String) -> Unit
) {
    val isBn = language == AppLanguage.BN
    var editingClone by remember { mutableStateOf<ClonedApp?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredClones = remember(clones, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) clones else clones.filter {
            it.appName.lowercase().contains(q) ||
                it.customLabel.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.cloneNumber.toString().contains(q)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        if (!statusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMessage)
            onClearStatus()
        }
    }

    val modeLabel = remember(engineMode, isBn) {
        when (engineMode) {
            EngineMode.VIRTUAL_SANDBOX -> if (isBn) "স্যান্ডবক্স ইঞ্জিন" else "Isolated Sandbox"
            EngineMode.MANAGED_PROFILE -> if (isBn) "ওয়ার্ক প্রোফাইল মোড" else "Work Profile Mode"
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "DualSpace",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                },
                actions = {
                    TextButton(onClick = onToggleLanguage) {
                        Text(if (isBn) "EN" else "বাংলা")
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (isBn) "থিম বদলান" else "Toggle theme"
                        )
                    }
                    Button(
                        onClick = { showAddSheet = true },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBn) "ক্লোন" else "Clone", maxLines = 1)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = if (isBn) "আমার ক্লোন স্পেস" else "My Clone Space",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$modeLabel · ${
                    if (isBn) "চেপে ধরে বা এডিট চাপুন বিবরণের জন্য"
                    else "Hold card or tap Edit for notes"
                }",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = {
                    Text(if (isBn) "নাম, নাম্বার বা বিবরণ খুঁজুন..." else "Search name, number or note...")
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            )

            if (filteredClones.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp))
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (clones.isEmpty()) {
                                if (isBn) "এখনো কোনো ক্লোন নেই" else "No clones yet"
                            } else {
                                if (isBn) "কোনো মিল পাওয়া যায়নি" else "No matches found"
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isBn)
                                "উপরের ক্লোন বাটনে চাপ দিয়ে অ্যাপ যোগ করুন"
                            else
                                "Tap Clone above to add numbered isolated apps",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items = filteredClones, key = { it.id }) { clone ->
                        CloneGridCard(
                            clone = clone,
                            language = language,
                            onClick = { onLaunchClone(clone) },
                            onEdit = { editingClone = clone }
                        )
                    }
                }
            }
        }
    }

    editingClone?.let { current ->
        EditCloneDialog(
            clone = current,
            isBn = isBn,
            onDismiss = { editingClone = null },
            onSave = { updated ->
                onUpdateClone(updated)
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
            onDismiss = { showAddSheet = false },
            onConfirm = { app, desc ->
                onAddClone(app, desc)
                showAddSheet = false
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CloneGridCard(
    clone: ClonedApp,
    language: AppLanguage,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(26.dp)
    val accent = Color(clone.accentHex)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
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
                Box(modifier = Modifier.size(56.dp)) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(accent.copy(alpha = 0.96f), accent.copy(alpha = 0.72f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = clone.displayTitle.take(1).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.onSurface)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = clone.cloneNumber.toString(),
                            color = MaterialTheme.colorScheme.surface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = if (language == AppLanguage.BN) "এডিট" else "Edit",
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
                    if (language == AppLanguage.BN) "বিবরণ যোগ করুন..." else "Add a note..."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = clone.formattedNumber(language),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun EditCloneDialog(
    clone: ClonedApp,
    isBn: Boolean,
    onDismiss: () -> Unit,
    onSave: (ClonedApp) -> Unit,
    onDelete: () -> Unit
) {
    var description by remember(clone.id) { mutableStateOf(clone.description) }
    var customLabel by remember(clone.id) { mutableStateOf(clone.customLabel) }
    var pinned by remember(clone.id) { mutableStateOf(clone.pinned) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("${clone.appName} #${clone.cloneNumber}")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isBn) "উপরে পিন করুন" else "Pin to top")
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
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
                            pinned = pinned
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
    onDismiss: () -> Unit,
    onConfirm: (InstalledAppInfo, String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(apps.firstOrNull()) }
    var description by remember { mutableStateOf("") }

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
                            .heightIn(max = 220.dp)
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
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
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
                onClick = { selected?.let { onConfirm(it, description.trim()) } }
            ) {
                Text(if (isBn) "ক্লোন করুন" else "Clone")
            }
        }
    )
}
