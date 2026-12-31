package com.musiccc.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.ScanProgress
import com.musiccc.player.data.prefs.UserSettings
import com.musiccc.player.ui.components.StudioSlider
import com.musiccc.player.ui.theme.AccentTheme
import com.musiccc.player.ui.theme.DiamondPrism
import com.musiccc.player.ui.theme.SpotifyAccentInk
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyCard
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyError
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyHairline
import com.musiccc.player.ui.theme.SpotifyMuted
import com.musiccc.player.ui.theme.SpotifyWhite
import com.musiccc.player.ui.theme.diamondChromaticGlow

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
    onSelectAccentTheme: (AccentTheme) -> Unit,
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
        // Aligned 56dp top app bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = SpotifyWhite,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                "Settings",
                style = MaterialTheme.typography.titleLarge,
                color = SpotifyWhite,
            )
        }
        HorizontalDivider(color = SpotifyHairline, thickness = 1.dp)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 32.dp,
            ),
        ) {
            item { SettingsCategory("Music folder") }
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    color = SpotifyCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SpotifyHairline),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(8.dp), // nested: 16 - 8 = 8
                                color = SpotifyElevated,
                                border = BorderStroke(1.dp, SpotifyHairline),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderOpen,
                                        contentDescription = null,
                                        tint = SpotifyGreen,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = settings.parentFolderName ?: "No folder selected",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SpotifyWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Single parent folder",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SpotifyMuted,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Every subfolder inside becomes a playlist automatically. Nothing outside this folder is scanned.",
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
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = SpotifyGreen,
                                    )
                                    Text(
                                        text = scanProgress.statusText.ifBlank { "Scanning" },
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
                                        tint = SpotifyMuted,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = if (hasFolder) "Scoped strictly to this folder" else "Select a folder to start",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SpotifyMuted,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onPickFolder,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SpotifyGreen,
                                    contentColor = SpotifyAccentInk,
                                ),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text(
                                    text = if (hasFolder) "Change folder" else "Choose folder",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                    color = SpotifyAccentInk,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (hasFolder) {
                                OutlinedButton(
                                    onClick = { showRescanDialog = true },
                                    enabled = !scanProgress.isScanning,
                                    border = BorderStroke(1.dp, SpotifyHairline),
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = if (!scanProgress.isScanning) SpotifyWhite else SpotifyMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Rescan",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (!scanProgress.isScanning) SpotifyWhite else SpotifyMuted,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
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
                    subtitle = "Check this folder for added or removed songs on open",
                    checked = settings.autoRescanOnLaunch,
                    onCheckedChange = onToggleAutoRescan,
                )
            }
            item {
                SettingsToggleRow(
                    title = "Hide short clips",
                    subtitle = "Skip ringtones and voice notes shorter than ${settings.minDurationSec}s",
                    checked = settings.hideShortClips,
                    onCheckedChange = onToggleHideShortClips,
                )
            }
            if (settings.hideShortClips) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Minimum duration",
                                style = MaterialTheme.typography.bodySmall,
                                color = SpotifyGray,
                            )
                            Text(
                                "${settings.minDurationSec} s",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = SpotifyWhite,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        StudioSlider(
                            value = settings.minDurationSec.toFloat(),
                            onValueChange = { onChangeMinDuration(it.toInt()) },
                            valueRange = 5f..90f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                HorizontalDivider(
                    color = SpotifyHairline,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                )
            }

            item { SettingsCategory("Playback") }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Crossfade",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SpotifyWhite,
                        )
                        Text(
                            text = if (settings.crossfadeSeconds == 0) "Off · gapless" else "${settings.crossfadeSeconds} s",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = SpotifyGray,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Fade smoothly between consecutive songs. Set to 0 s for gapless playback.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SpotifyMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    StudioSlider(
                        value = settings.crossfadeSeconds.toFloat(),
                        onValueChange = { onChangeCrossfade(it.toInt()) },
                        valueRange = 0f..12f,
                        steps = 11,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                HorizontalDivider(
                    color = SpotifyHairline,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                )
            }

            item { SettingsCategory("Appearance") }
            item {
                AccentThemePickerRow(
                    selected = settings.accentTheme,
                    onSelect = onSelectAccentTheme,
                )
            }
            item {
                SettingsToggleRow(
                    title = "Album-art color tint",
                    subtitle = "Softly tint Now Playing, playlists, and mini player from artwork",
                    checked = settings.dynamicTintEnabled,
                    onCheckedChange = onToggleDynamicTint,
                )
            }

            item {
                HorizontalDivider(
                    color = SpotifyHairline,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                )
            }

            item { SettingsCategory("Backup") }
            item {
                SettingsActionRow(
                    icon = Icons.Rounded.CloudUpload,
                    title = "Export backup",
                    subtitle = "Save likes, playlists, pins, play counts, and settings to JSON",
                    onClick = onExportBackup,
                )
            }
            item {
                SettingsActionRow(
                    icon = Icons.Rounded.CloudDownload,
                    title = "Restore backup",
                    subtitle = "Import previously exported library data and preferences",
                    onClick = onImportBackup,
                )
            }
        }
    }

    if (showRescanDialog) {
        AlertDialog(
            onDismissRequest = { showRescanDialog = false },
            containerColor = SpotifyElevated,
            titleContentColor = SpotifyWhite,
            textContentColor = SpotifyGray,
            shape = RoundedCornerShape(16.dp),
            title = { Text("Rescan music folder", style = MaterialTheme.typography.titleLarge, color = SpotifyWhite) },
            text = {
                Text(
                    "Only \"${settings.parentFolderName ?: "your selected folder"}\" and its subfolders will be checked. " +
                        "Likes, custom playlists, play counts, tag edits, and custom covers stay preserved.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpotifyGray,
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
                        contentColor = SpotifyAccentInk,
                    ),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Text("Rescan", style = MaterialTheme.typography.labelLarge, color = SpotifyAccentInk, textAlign = TextAlign.Center)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRescanDialog = false },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge, color = SpotifyGray)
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
            shape = RoundedCornerShape(16.dp),
            title = { Text("Supported audio formats", style = MaterialTheme.typography.titleLarge, color = SpotifyWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = SUPPORTED_FORMATS_SHORT,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = SpotifyWhite,
                    )
                    Text(
                        text = "Also detected when present: OGA, 3GP, WebM, and WMA.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SpotifyGray,
                    )
                    Text(
                        text = "Embedded artwork and folder cover images (cover.jpg, folder.jpg, front.jpg) load automatically. Hidden and system folders are skipped.",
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
                        contentColor = SpotifyAccentInk,
                    ),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Text("Done", style = MaterialTheme.typography.labelLarge, color = SpotifyAccentInk, textAlign = TextAlign.Center)
                }
            },
        )
    }
}

@Composable
private fun SettingsCategory(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = SpotifyMuted,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = SpotifyGray, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = SpotifyWhite)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SpotifyMuted)
        }
    }
}

@Composable
private fun AccentThemePickerRow(
    selected: AccentTheme,
    onSelect: (AccentTheme) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text("Accent color", style = MaterialTheme.typography.bodyLarge, color = SpotifyWhite)
        Spacer(Modifier.height(2.dp))
        Text(
            "Choose your app signature accent",
            style = MaterialTheme.typography.bodySmall,
            color = SpotifyMuted,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AccentTheme.entries.forEach { option ->
                val isSelected = option == selected
                val isDiamondOption = option == AccentTheme.DIAMOND
                val swatchMod = if (isDiamondOption) {
                    Modifier
                        .size(20.dp)
                        .let {
                            if (isSelected) it.diamondChromaticGlow(isCircle = true, scale = 0.6f, glowScale = 0.8f) else it
                        }
                        .clip(CircleShape)
                        .background(DiamondPrism.faceBrush())
                        .border(0.75.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                } else {
                    Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(option.primary)
                }
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onSelect(option) },
                    shape = CircleShape,
                    color = if (isSelected) SpotifyElevated else SpotifyCard,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) option.primary else SpotifyHairline,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(modifier = swatchMod)
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isSelected) SpotifyWhite else SpotifyGray,
                        )
                    }
                }
            }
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = SpotifyWhite)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SpotifyMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SpotifyWhite,
                checkedTrackColor = SpotifyGreen,
                checkedBorderColor = SpotifyGreen,
                uncheckedThumbColor = SpotifyGray,
                uncheckedTrackColor = SpotifyElevated,
                uncheckedBorderColor = SpotifyHairline,
            ),
        )
    }
}
