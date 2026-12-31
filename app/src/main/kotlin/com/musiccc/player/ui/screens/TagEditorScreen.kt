package com.musiccc.player.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.TagEditRequest
import com.musiccc.player.data.model.Track
import com.musiccc.player.data.model.formatDuration
import com.musiccc.player.ui.components.TrackArtwork
import com.musiccc.player.ui.theme.SpotifyAccentInk
import com.musiccc.player.ui.theme.SpotifyAccentSoft
import com.musiccc.player.ui.theme.SpotifyBlack
import com.musiccc.player.ui.theme.SpotifyCard
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyHairline
import com.musiccc.player.ui.theme.SpotifyMuted
import com.musiccc.player.ui.theme.SpotifyWhite

@Composable
fun TagEditorScreen(
    track: Track,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: (TagEditRequest) -> Unit,
) {
    val context = LocalContext.current
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    var trackNumber by remember(track.id) { mutableStateOf(if (track.trackNumber > 0) track.trackNumber.toString() else "") }
    var year by remember(track.id) { mutableStateOf(if (track.year > 0) track.year.toString() else "") }
    var newCoverBytes by remember(track.id) { mutableStateOf<ByteArray?>(null) }
    var newCoverMimeType by remember(track.id) { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()?.let { bytes ->
                newCoverBytes = bytes
                newCoverMimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            }
        }
    }

    val previewBitmap = remember(newCoverBytes) {
        newCoverBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    val trimmedTitle = title.trim()
    val isTitleEmpty = trimmedTitle.isEmpty()
    val filenameFallback = remember(track.fileName) { track.fileName.substringBeforeLast('.') }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SpotifyGreen,
        focusedLabelColor = SpotifyGreen,
        cursorColor = SpotifyGreen,
        focusedTextColor = SpotifyWhite,
        unfocusedTextColor = SpotifyWhite,
        unfocusedBorderColor = SpotifyGray.copy(alpha = 0.5f),
        unfocusedLabelColor = SpotifyGray,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyBlack),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = SpotifyWhite, modifier = Modifier.size(22.dp))
            }
            Text("Edit tags", style = MaterialTheme.typography.titleLarge, color = SpotifyWhite, modifier = Modifier.weight(1f))
        }
        HorizontalDivider(color = SpotifyHairline, thickness = 1.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = "New cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    TrackArtwork(
                        artworkPath = track.artworkPath,
                        fallbackSeed = track.displayTitle,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(10.dp),
                        iconSize = 58.dp,
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SpotifyElevated.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Edit, "Change cover", tint = SpotifyGreen, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(10.dp))
            if (newCoverBytes != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SpotifyAccentSoft,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SpotifyGreen,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "New cover selected",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = SpotifyGreen,
                            )
                        }
                    }
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelMedium,
                        color = SpotifyGray,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                newCoverBytes = null
                                newCoverMimeType = null
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            } else {
                Text("Tap artwork to replace cover", style = MaterialTheme.typography.bodySmall, color = SpotifyGray)
            }
            Spacer(Modifier.height(18.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                supportingText = if (isTitleEmpty) {
                    {
                        Text(
                            text = "Title is empty — will save using \"$filenameFallback\"",
                            color = SpotifyGray,
                        )
                    }
                } else {
                    null
                },
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = artist,
                onValueChange = { artist = it },
                label = { Text("Artist") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = album,
                onValueChange = { album = it },
                label = { Text("Album") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = trackNumber,
                    onValueChange = { trackNumber = it.filter(Char::isDigit) },
                    label = { Text("Track #") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it.filter(Char::isDigit).take(4) },
                    label = { Text("Year") },
                    singleLine = true,
                    supportingText = if (year.isNotEmpty() && year.length < 4) {
                        { Text("Use a 4-digit year", color = SpotifyGray) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    onSave(
                        TagEditRequest(
                            trackId = track.id,
                            title = trimmedTitle.ifEmpty { filenameFallback },
                            artist = artist.trim(),
                            album = album.trim(),
                            trackNumber = trackNumber.toIntOrNull() ?: 0,
                            year = year.toIntOrNull() ?: 0,
                            newCoverBytes = newCoverBytes,
                            newCoverMimeType = if (newCoverBytes != null) (newCoverMimeType ?: "image/jpeg") else null,
                        )
                    )
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = SpotifyAccentInk),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 24.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SpotifyAccentInk, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    "Save tags",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = SpotifyAccentInk,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(24.dp))
            FileInfoCard(track = track)
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun FileInfoCard(track: Track) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SpotifyCard,
        border = BorderStroke(1.dp, SpotifyHairline),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = SpotifyMuted,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "File details",
                    style = MaterialTheme.typography.titleSmall,
                    color = SpotifyWhite,
                )
            }
            Spacer(Modifier.height(12.dp))
            FileInfoRow(label = "Filename", value = track.fileName)
            HorizontalDivider(color = SpotifyHairline, modifier = Modifier.padding(vertical = 8.dp))
            FileInfoRow(label = "Folder", value = track.folderPath.ifBlank { "Root music folder" })
            HorizontalDivider(color = SpotifyHairline, modifier = Modifier.padding(vertical = 8.dp))
            FileInfoRow(label = "Format", value = formatAudioFormat(track.fileName, track.mimeType))
            HorizontalDivider(color = SpotifyHairline, modifier = Modifier.padding(vertical = 8.dp))
            FileInfoRow(label = "Duration", value = formatDuration(track.durationMs), tabular = true)
            HorizontalDivider(color = SpotifyHairline, modifier = Modifier.padding(vertical = 8.dp))
            FileInfoRow(label = "Size", value = formatFileSize(track.fileSize), tabular = true)
        }
    }
}

@Composable
private fun FileInfoRow(label: String, value: String, tabular: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SpotifyMuted,
            modifier = Modifier.width(72.dp),
        )
        Text(
            text = value,
            style = if (tabular) {
                MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
            } else {
                MaterialTheme.typography.bodySmall
            },
            color = SpotifyWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Unknown"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> "%.2f GB".format(gb)
        mb >= 1.0 -> "%.2f MB".format(mb)
        kb >= 1.0 -> "%.1f KB".format(kb)
        else -> "$bytes B"
    }
}

private fun formatAudioFormat(fileName: String, mimeType: String): String {
    val ext = fileName.substringAfterLast('.', "").uppercase()
    return when {
        ext.isNotBlank() && mimeType.isNotBlank() -> "$ext ($mimeType)"
        ext.isNotBlank() -> ext
        mimeType.isNotBlank() -> mimeType
        else -> "Unknown"
    }
}
