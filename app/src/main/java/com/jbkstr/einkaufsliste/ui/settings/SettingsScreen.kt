package com.jbkstr.einkaufsliste.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jbkstr.einkaufsliste.data.backup.BackupData
import com.jbkstr.einkaufsliste.data.backup.BackupFormatException
import com.jbkstr.einkaufsliste.data.backup.BackupImportMode
import com.jbkstr.einkaufsliste.data.backup.BackupSerializer
import com.jbkstr.einkaufsliste.data.preferences.ThemeMode
import com.jbkstr.einkaufsliste.data.repository.ShoppingRepository
import com.jbkstr.einkaufsliste.ui.theme.AppShapes
import com.jbkstr.einkaufsliste.ui.theme.LiquidGlassSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    repository: ShoppingRepository,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onOpenSavedLists: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedLists by repository.observeSavedListsWithItems()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var isBusy by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<BackupData?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            try {
                val backup = repository.exportBackup()
                val json = BackupSerializer.toJson(backup)
                withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Zieldatei konnte nicht geöffnet werden.")
                    stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                        writer.write(json)
                    }
                }
                snackbarHostState.showSnackbar(
                    "Sicherung gespeichert (${formatCountsShort(backup)})"
                )
            } catch (e: Exception) {
                snackbarHostState.showSnackbar(
                    "Sicherung fehlgeschlagen: ${e.message ?: "Unbekannter Fehler"}"
                )
            } finally {
                isBusy = false
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isBusy = true
            try {
                val rawJson = withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Datei konnte nicht gelesen werden.")
                    stream.bufferedReader(Charsets.UTF_8).use { reader ->
                        reader.readText()
                    }
                }
                val parsed = BackupSerializer.fromJson(rawJson)
                pendingImport = parsed
            } catch (e: BackupFormatException) {
                snackbarHostState.showSnackbar(e.message ?: "Ungültige Sicherungsdatei.")
            } catch (e: Exception) {
                snackbarHostState.showSnackbar(
                    "Import fehlgeschlagen: ${e.message ?: "Unbekannter Fehler"}"
                )
            } finally {
                isBusy = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = AppShapes.Control,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    actionColor = MaterialTheme.colorScheme.primary
                )
            }
        },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Zurück",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Einstellungen",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Darstellung",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = AppShapes.Card,
                elevation = 4.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ThemeOptionRow(
                        title = "Systemstandard",
                        subtitle = "Folgt dem Hell-/Dunkelmodus deines Geräts",
                        icon = Icons.Rounded.BrightnessAuto,
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = { onChangeThemeMode(ThemeMode.SYSTEM) }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    ThemeOptionRow(
                        title = "Hell",
                        subtitle = "Warmes Papierweiß mit Moos & Terrakotta",
                        icon = Icons.Rounded.LightMode,
                        selected = themeMode == ThemeMode.LIGHT,
                        onClick = { onChangeThemeMode(ThemeMode.LIGHT) }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    ThemeOptionRow(
                        title = "Dunkel",
                        subtitle = "Warmes Steingrau mit Moos & Terrakotta",
                        icon = Icons.Rounded.DarkMode,
                        selected = themeMode == ThemeMode.DARK,
                        onClick = { onChangeThemeMode(ThemeMode.DARK) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Listen",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = AppShapes.Card,
                elevation = 4.dp
            ) {
                val savedSubtitle = when (savedLists.size) {
                    0 -> "Noch keine Listen gespeichert"
                    1 -> "1 gespeicherte Liste abrufen"
                    else -> "${savedLists.size} gespeicherte Listen abrufen"
                }
                NavigationActionRow(
                    title = "Gespeicherte Listen",
                    subtitle = savedSubtitle,
                    icon = Icons.Rounded.Bookmarks,
                    onClick = onOpenSavedLists
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Datensicherung",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = AppShapes.Card,
                elevation = 4.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BackupActionRow(
                        title = "Sicherung erstellen",
                        subtitle = "Aktive & gespeicherte Listen, Artikel, Preise & Verlauf lokal sichern",
                        icon = Icons.Rounded.SaveAlt,
                        enabled = !isBusy,
                        onClick = {
                            val dateStamp = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                            exportLauncher.launch("taeschchen-backup-$dateStamp.json")
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    BackupActionRow(
                        title = "Sicherung importieren",
                        subtitle = "Lokale JSON-Sicherung wiederherstellen oder zusammenführen",
                        icon = Icons.Rounded.FolderOpen,
                        enabled = !isBusy,
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                    )
                }
            }

            Text(
                text = "Enthält alle aktiven und gespeicherten Listen, eingegebenen Artikel, gespeicherte Preise, gelernte Positionen sowie die Tabs Häufig und Aktuell.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    pendingImport?.let { backup ->
        ImportBackupDialog(
            backup = backup,
            onDismiss = { pendingImport = null },
            onConfirm = { mode ->
                pendingImport = null
                scope.launch {
                    isBusy = true
                    try {
                        repository.importBackup(backup, mode)
                        val actionLabel = if (mode == BackupImportMode.REPLACE) {
                            "wiederhergestellt"
                        } else {
                            "zusammengeführt"
                        }
                        snackbarHostState.showSnackbar(
                            "Sicherung $actionLabel (${formatCountsShort(backup)})"
                        )
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(
                            "Import fehlgeschlagen: ${e.message ?: "Unbekannter Fehler"}"
                        )
                    } finally {
                        isBusy = false
                    }
                }
            }
        )
    }
}

@Composable
private fun ImportBackupDialog(
    backup: BackupData,
    onDismiss: () -> Unit,
    onConfirm: (BackupImportMode) -> Unit
) {
    var selectedMode by remember { mutableStateOf(BackupImportMode.MERGE) }
    val dateText = remember(backup.exportedAt) {
        if (backup.exportedAt > 0L) {
            runCatching {
                Instant.ofEpochMilli(backup.exportedAt)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm 'Uhr'"))
            }.getOrNull()
        } else {
            null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sicherung importieren") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = buildString {
                        append("Die Datei enthält ${formatCountsDetailed(backup)}.")
                        if (dateText != null) {
                            append("\nErstellt am $dateText.")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ImportModeOption(
                    title = "Zusammenführen",
                    subtitle = "Bestehende und gespeicherte Listen behalten, importierte hinzufügen und Verlauf ergänzen",
                    selected = selectedMode == BackupImportMode.MERGE,
                    onClick = { selectedMode = BackupImportMode.MERGE }
                )

                ImportModeOption(
                    title = "Alles ersetzen",
                    subtitle = "Aktuelle Listen, gespeicherte Listen, Artikel und gesamten Verlauf ersetzen",
                    selected = selectedMode == BackupImportMode.REPLACE,
                    onClick = { selectedMode = BackupImportMode.REPLACE }
                )
            }
        },
        confirmButton = {
            val isReplace = selectedMode == BackupImportMode.REPLACE
            Button(
                onClick = { onConfirm(selectedMode) },
                colors = if (isReplace) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                Text(if (isReplace) "Ersetzen" else "Importieren")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

@Composable
private fun ImportModeOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        label = "importModeContainer"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppShapes.Control)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary
                    else Color.Transparent
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Ausgewählt",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun NavigationActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun BackupActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ThemeOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val iconBg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        label = "themeIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "themeIconTint"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary
                    else Color.Transparent
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Ausgewählt",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun formatCountsShort(backup: BackupData): String {
    val parts = mutableListOf(
        if (backup.listCount == 1) "1 Liste" else "${backup.listCount} Listen"
    )
    if (backup.savedListCount > 0) {
        parts.add(
            if (backup.savedListCount == 1) "1 gespeicherte Liste"
            else "${backup.savedListCount} gespeicherte Listen"
        )
    }
    parts.add(
        if (backup.catalogCount == 1) "1 Verlaufseintrag" else "${backup.catalogCount} Verlaufseinträge"
    )
    return parts.joinToString(", ")
}

private fun formatCountsDetailed(backup: BackupData): String {
    val listsLabel = if (backup.listCount == 1) "1 Liste" else "${backup.listCount} Listen"
    val itemsLabel = if (backup.itemCount == 1) "1 Artikel" else "${backup.itemCount} Artikel"
    val catalogLabel = if (backup.catalogCount == 1) "1 Verlaufseintrag" else "${backup.catalogCount} Verlaufseinträge"
    return if (backup.savedListCount > 0) {
        val savedLabel = if (backup.savedListCount == 1) {
            "1 gespeicherte Liste"
        } else {
            "${backup.savedListCount} gespeicherte Listen"
        }
        "$listsLabel, $itemsLabel, $savedLabel und $catalogLabel"
    } else {
        "$listsLabel, $itemsLabel und $catalogLabel"
    }
}
