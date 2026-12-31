package com.musiccc.player.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.PlaylistKind
import com.musiccc.player.data.model.PlaylistSummary
import com.musiccc.player.data.model.SleepTimerState
import com.musiccc.player.data.model.Track
import com.musiccc.player.data.model.TrackSortOption
import com.musiccc.player.ui.theme.SpotifyDivider
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyError
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifySurface
import com.musiccc.player.ui.theme.SpotifyTrueBlack
import com.musiccc.player.ui.theme.SpotifyWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsSheet(
    track: Track,
    inCustomPlaylist: Boolean = false,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onGoToArtist: () -> Unit,
    onGoToAlbum: () -> Unit,
    onEditTags: () -> Unit,
    onRenameFile: () -> Unit,
    onMoveFile: () -> Unit,
    onDeleteFile: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpotifySurface,
        contentColor = SpotifyWhite,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackArtwork(
                    artworkPath = track.artworkPath,
                    fallbackSeed = track.displayTitle,
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.displayTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${track.displayArtist} • ${track.displayAlbum}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (track.folderPath.isNotEmpty()) {
                        Text("Folder: ${track.folderPath}", style = MaterialTheme.typography.labelSmall, color = SpotifyGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 6.dp))

            SheetActionRow(
                icon = if (track.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                iconTint = if (track.isLiked) SpotifyGreen else SpotifyWhite,
                label = if (track.isLiked) "Remove from Liked Songs" else "Add to Liked Songs",
                onClick = { onToggleLike(); onDismiss() },
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = "Play next",
                onClick = { onPlayNext(); onDismiss() },
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = "Add to queue",
                onClick = { onAddToQueue(); onDismiss() },
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = "Add to playlist",
                onClick = { onDismiss(); onAddToPlaylist() },
            )
            if (inCustomPlaylist && onRemoveFromPlaylist != null) {
                SheetActionRow(
                    icon = Icons.Rounded.RemoveCircleOutline,
                    label = "Remove from this playlist",
                    onClick = { onRemoveFromPlaylist(); onDismiss() },
                )
            }
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 6.dp))
            SheetActionRow(
                icon = Icons.Rounded.Person,
                label = "Go to artist • ${track.displayArtist}",
                onClick = { onDismiss(); onGoToArtist() },
            )
            SheetActionRow(
                icon = Icons.Rounded.Album,
                label = "Go to album • ${track.displayAlbum}",
                onClick = { onDismiss(); onGoToAlbum() },
            )
            SheetActionRow(
                icon = Icons.Rounded.Edit,
                label = "Edit song tags & cover",
                onClick = { onDismiss(); onEditTags() },
            )
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 6.dp))
            SheetActionRow(
                icon = Icons.Rounded.DriveFileRenameOutline,
                label = "Rename file on device",
                onClick = { onDismiss(); onRenameFile() },
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                label = "Move to another folder",
                onClick = { onDismiss(); onMoveFile() },
            )
            SheetActionRow(
                icon = Icons.Rounded.Delete,
                iconTint = SpotifyError,
                textColor = SpotifyError,
                label = "Delete file from device",
                onClick = { onDismiss(); onDeleteFile() },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistOptionsSheet(
    playlist: PlaylistSummary,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onRename: () -> Unit,
    onChangeCover: () -> Unit,
    onDeleteCustom: (() -> Unit)? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SpotifySurface,
        contentColor = SpotifyWhite,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlaylistArtwork(playlist = playlist, modifier = Modifier.size(52.dp))
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(playlist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(playlist.subtitle, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 6.dp))

            if (playlist.kind == PlaylistKind.FOLDER || playlist.kind == PlaylistKind.CUSTOM) {
                SheetActionRow(
                    icon = Icons.Rounded.PushPin,
                    iconTint = if (playlist.isPinned) SpotifyGreen else SpotifyWhite,
                    label = if (playlist.isPinned) "Unpin playlist" else "Pin to top",
                    onClick = { onTogglePin(); onDismiss() },
                )
                SheetActionRow(
                    icon = Icons.Rounded.Edit,
                    label = if (playlist.kind == PlaylistKind.FOLDER) "Rename display name" else "Edit playlist name",
                    onClick = { onDismiss(); onRename() },
                )
                SheetActionRow(
                    icon = Icons.Rounded.Image,
                    label = "Choose custom cover art",
                    onClick = { onDismiss(); onChangeCover() },
                )
            }
            if (playlist.kind == PlaylistKind.CUSTOM && onDeleteCustom != null) {
                SheetActionRow(
                    icon = Icons.Rounded.Delete,
                    iconTint = SpotifyError,
                    textColor = SpotifyError,
                    label = "Delete playlist",
                    onClick = { onDismiss(); onDeleteCustom() },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    track: Track,
    customPlaylists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onCreateNew: () -> Unit,
    onSelectPlaylist: (PlaylistSummary) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SpotifySurface,
        contentColor = SpotifyWhite,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Text(
                text = "Add \"${track.displayTitle}\" to playlist",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                iconTint = SpotifyGreen,
                label = "Create new playlist",
                onClick = { onDismiss(); onCreateNew() },
            )
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 4.dp))
            if (customPlaylists.isEmpty()) {
                Text(
                    text = "No custom playlists yet. Create one to mix songs across folders without moving files.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(customPlaylists, key = { it.key }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectPlaylist(pl)
                                    onDismiss()
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlaylistArtwork(playlist = pl, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${pl.trackCount} songs", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    current: SleepTimerState,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
) {
    val options = listOf(5, 15, 30, 45, 60)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SpotifySurface,
        contentColor = SpotifyWhite,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = if (current.active) SpotifyGreen else SpotifyWhite)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (current.active) "Sleep timer • ${current.label}" else "Sleep timer",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 6.dp))
            options.forEach { mins ->
                SheetActionRow(
                    icon = Icons.Rounded.Timer,
                    label = if (mins == 60) "1 hour" else "$mins minutes",
                    onClick = { onSelectMinutes(mins); onDismiss() },
                )
            }
            SheetActionRow(
                icon = Icons.Rounded.Timer,
                label = "End of current song",
                onClick = { onSelectEndOfTrack(); onDismiss() },
            )
            if (current.active) {
                HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 6.dp))
                SheetActionRow(
                    icon = Icons.Rounded.Close,
                    iconTint = SpotifyError,
                    textColor = SpotifyError,
                    label = "Turn off timer",
                    onClick = { onCancelTimer(); onDismiss() },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortTracksSheet(
    selected: TrackSortOption,
    onDismiss: () -> Unit,
    onSelect: (TrackSortOption) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SpotifySurface,
        contentColor = SpotifyWhite,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Text(
                text = "Sort songs by",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            TrackSortOption.entries.forEach { opt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(opt); onDismiss() }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = opt.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (opt == selected) SpotifyGreen else SpotifyWhite,
                    )
                    if (opt == selected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = SpotifyGreen)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveToFolderSheet(
    track: Track,
    folders: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onSelectFolder: (String) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SpotifySurface,
        contentColor = SpotifyWhite,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Text(
                text = "Move \"${track.displayTitle}\" to folder",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            LazyColumn(modifier = Modifier.height(300.dp)) {
                items(folders.filter { it.kind == PlaylistKind.FOLDER && it.folderPath != track.folderPath }, key = { it.key }) { folder ->
                    SheetActionRow(
                        icon = Icons.Rounded.Folder,
                        iconTint = SpotifyGreen,
                        label = folder.name,
                        subtitle = folder.folderPath.orEmpty().ifEmpty { "Root folder" },
                        onClick = {
                            folder.folderPath?.let(onSelectFolder)
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun TextInputDialog(
    title: String,
    initialValue: String,
    label: String,
    confirmText: String = "Save",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpotifyElevated,
        titleContentColor = SpotifyWhite,
        textContentColor = SpotifyWhite,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SpotifyGreen,
                    focusedLabelColor = SpotifyGreen,
                    cursorColor = SpotifyGreen,
                    focusedTextColor = SpotifyWhite,
                    unfocusedTextColor = SpotifyWhite,
                    unfocusedBorderColor = SpotifyGray,
                    unfocusedLabelColor = SpotifyGray,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { if (value.isNotBlank()) onConfirm(value.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyGreen, contentColor = SpotifyTrueBlack),
                shape = CircleShape,
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SpotifyGray)
            }
        },
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmText: String = "Delete",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SpotifyElevated,
        titleContentColor = SpotifyWhite,
        textContentColor = SpotifyGray,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = SpotifyError, contentColor = SpotifyWhite),
                shape = CircleShape,
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SpotifyGray)
            }
        },
    )
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    iconTint: Color = SpotifyWhite,
    textColor: Color = SpotifyWhite,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(23.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = SpotifyGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
