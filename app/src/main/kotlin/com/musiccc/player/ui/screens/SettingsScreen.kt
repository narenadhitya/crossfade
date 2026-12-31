package com.musiccc.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.ScanProgress
import com.musiccc.player.data.prefs.UserSettings
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyCard
import com.musiccc.player.ui.theme.SpotifyDivider
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyError
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyTrueBlack
import com.musiccc.player.ui.theme.SpotifyWhite

private const val SUPPORTED_FORMATS_SHORT = "MP3, M4A, AAC, FLAC, WAV, OGG, Opus, ALAC, MKA"

@Composable
fun SettingsScreen(
    settings: UserSettings,
    scanProgress: ScanProgress,
    bottomPadding: PaddingValues,
    onBack: () -> Unit,
    onPickFolder: () -> Unit,
    onRescan: () -> Unit,
    onToggleAutoRescan: (Boolean) -> Unit,
    onToggleHideShortClips: (Boolean) -> Unit,
    onChangeMinDuration: (Int) -> Unit,
    onChangeCrossfade: (Int) -> Unit,
    onToggleDynamicTint: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
) {
    var showRescanDialog by remember { mutableStateOf(false) }
    var showFormatsDialog by remember { mutableStateOf(false) }
    val hasFolder = !settings.parentFolderUri.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyBlack),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = SpotifyWhite)
            }
            Text("Settings", style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = bottomPadding.calculateBottomPadding() + 32.dp,
            ),
        ) {
            // Library & Single-Parent-Folder section
            item { SettingsCategory("Library & Single Music Folder") }
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    color = SpotifyCard,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = SpotifyGreen,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = settings.parentFolderName ?: "No folder selected",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Single parent music folder",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SpotifyGreen,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "All subfolders inside this single folder become playlists automatically — nothing else on your phone is scanned.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SpotifyGray,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            when {
                                scanProgress.isScanning -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = SpotifyGreen,
                                    )
                                    Text(
                                        text = scanProgress.statusText.ifBlank { "Scanning..." },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SpotifyWhite,
                                    )
                                }
                                scanProgress.lastScanError != null -> {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = SpotifyError,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = scanProgress.lastScanError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SpotifyError,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                scanProgress.statusText.isNotBlank() -> {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = SpotifyGreen,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = scanProgress.statusText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SpotifyWhite,
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = SpotifyGray,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = if (hasFolder) "Scoped strictly to this folder" else "Tap below to choose your music folder",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SpotifyGray,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onPickFolder,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SpotifyGreen,
                                    contentColor = SpotifyTrueBlack,
                                ),
                                shape = CircleShape,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = if (hasFolder) "Change Folder" else "Choose Folder",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (hasFolder) {
                                OutlinedButton(
                                    onClick = { showRescanDialog = true },
                                    enabled = !scanProgress.isScanning,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (!scanProgress.isScanning) SpotifyGray else SpotifyDivider,
                                    ),
                                    shape = CircleShape,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = if (!scanProgress.isScanning) SpotifyWhite else SpotifyGray,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Rescan",
                                        color = if (!scanProgress.isScanning) SpotifyWhite else SpotifyGray,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                SettingsActionRow(
                    icon = Icons.Rounded.AudioFile,
                    title = "Supported audio formats",
                    subtitle = SUPPORTED_FORMATS_SHORT,
                    onClick = { showFormatsDialog = true },
                )
            }
            item {
                SettingsToggleRow(
                    title = "Auto-rescan on launch",
                    subtitle = "Automatically check this folder for added or removed songs when opening the app",
                    checked = settings.autoRescanOnLaunch,
                    onCheckedChange = onToggleAutoRescan,
                )
            }
            item {
                SettingsToggleRow(
                    title = "Hide short audio clips",
                    subtitle = "Skip ringtones, voice notes, and clips shorter than ${settings.minDurationSec}s",
                    checked = settings.hideShortClips,
                    onCheckedChange = onToggleHideShortClips,
                )
            }
            if (settings.hideShortClips) {
                item {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        Text(
                            "Minimum duration: ${settings.minDurationSec} seconds",
                            style = MaterialTheme.typography.bodySmall,
                            color = SpotifyGray,
                        )
                        Slider(
                            value = settings.minDurationSec.toFloat(),
                            onValueChange = { onChangeMinDuration(it.toInt()) },
                            valueRange = 5f..90f,
                            colors = SliderDefaults.colors(
                                thumbColor = SpotifyGreen,
                                activeTrackColor = SpotifyGreen,
                                inactiveTrackColor = SpotifyDivider,
                            ),
                        )
                    }
                }
            }

            item { HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 10.dp)) }

            // Playback section
            item { SettingsCategory("Playback") }
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Crossfade", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = if (settings.crossfadeSeconds == 0) "Off (Gapless)" else "${settings.crossfadeSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = SpotifyGreen,
                        )
                    }
                    Text(
                        "Smoothly fade between consecutive songs. Set to 0s for pure gapless playback.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SpotifyGray,
                    )
                    Slider(
                        value = settings.crossfadeSeconds.toFloat(),
                        onValueChange = { onChangeCrossfade(it.toInt()) },
                        valueRange = 0f..12f,
                        steps = 11,
                        colors = SliderDefaults.colors(
                            thumbColor = SpotifyGreen,
                            activeTrackColor = SpotifyGreen,
                            inactiveTrackColor = SpotifyDivider,
                        ),
                    )
                }
            }

            item { HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 10.dp)) }

            // Appearance section
            item { SettingsCategory("Appearance") }
            item {
                SettingsToggleRow(
                    title = "Subtle album-art color tint",
                    subtitle = "Softly tint Now Playing, Playlist, and Mini Player backgrounds from artwork",
                    checked = settings.dynamicTintEnabled,
                    onCheckedChange = onToggleDynamicTint,
                )
            }

            item { HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 10.dp)) }

            // Backup & Restore section (#30)
            item { SettingsCategory("Backup & Restore") }
            item {
                SettingsActionRow(
                    icon = Icons.Rounded.CloudUpload,
                    title = "Export backup JSON",
                    subtitle = "Save likes, custom playlists, pins, play counts & settings",
                    onClick = onExportBackup,
                )
            }
            item {
                SettingsActionRow(
                    icon = Icons.Rounded.CloudDownload,
                    title = "Restore from backup JSON",
                    subtitle = "Import previously exported library data & preferences",
                    onClick = onImportBackup,
                )
            }

            item { HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 10.dp)) }

            // Reminder card for vinyl home screen widget (#29)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    color = SpotifyCard,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Album, null, tint = SpotifyGreen, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                "Home Screen Widget (Vinyl Design)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Ready to be designed once you share your vinyl player layout!",
                                style = MaterialTheme.typography.bodySmall,
                                color = SpotifyGray,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRescanDialog) {
        AlertDialog(
            onDismissRequest = { showRescanDialog = false },
            containerColor = SpotifyElevated,
            titleContentColor = SpotifyWhite,
            textContentColor = SpotifyGray,
            title = { Text("Rescan music folder?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Only \"${settings.parentFolderName ?: "your selected folder"}\" and its subfolders will be checked. " +
                        "Likes, custom playlists, play counts, tag edits, and custom covers are preserved.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRescanDialog = false
                        onRescan()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpotifyGreen,
                        contentColor = SpotifyTrueBlack,
                    ),
                    shape = CircleShape,
                ) {
                    Text("Rescan now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRescanDialog = false }) {
                    Text("Cancel", color = SpotifyGray)
                }
            },
        )
    }

    if (showFormatsDialog) {
        AlertDialog(
            onDismissRequest = { showFormatsDialog = false },
            containerColor = SpotifyElevated,
            titleContentColor = SpotifyWhite,
            textContentColor = SpotifyGray,
            title = { Text("Supported Audio Formats", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = SUPPORTED_FORMATS_SHORT,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = SpotifyWhite,
                    )
                    Text(
                        text = "Also detected when present: OGA, 3GP, WebM, and WMA.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SpotifyGray,
                    )
                    Text(
                        text = "Embedded album art and folder cover images (cover.jpg, folder.jpg, front.jpg, etc.) are loaded automatically. Hidden, Android, and trash folders are skipped.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SpotifyGray,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showFormatsDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpotifyGreen,
                        contentColor = SpotifyTrueBlack,
                    ),
                    shape = CircleShape,
                ) {
                    Text("Got it")
                }
            },
        )
    }
}

@Composable
private fun SettingsCategory(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = SpotifyGreen,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = SpotifyWhite, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SpotifyGray)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SpotifyGray)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SpotifyWhite,
                checkedTrackColor = SpotifyGreen,
                uncheckedThumbColor = SpotifyGray,
                uncheckedTrackColor = SpotifyCard,
            ),
        )
    }
}
