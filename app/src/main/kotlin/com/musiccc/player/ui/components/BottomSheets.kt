package com.musiccc.player.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musiccc.player.data.model.PlaylistKind
import com.musiccc.player.data.model.PlaylistSummary
import com.musiccc.player.data.model.SleepTimerState
import com.musiccc.player.data.model.Track
import com.musiccc.player.data.model.TrackSortOption
import com.musiccc.player.ui.theme.SpotifyAccentInk
import com.musiccc.player.ui.theme.SpotifyDivider
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyError
import com.musiccc.player.ui.theme.SpotifyGray
import com.musiccc.player.ui.theme.SpotifyGreen
import com.musiccc.player.ui.theme.SpotifyMuted
import com.musiccc.player.ui.theme.SpotifySurface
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackArtwork(
                    artworkPath = track.artworkPath,
                    fallbackSeed = track.displayTitle,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        track.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = SpotifyWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${track.displayArtist} · ${track.displayAlbum}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SpotifyGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (track.folderPath.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            track.folderPath,
                            style = MaterialTheme.typography.labelSmall,
                            color = SpotifyMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 8.dp))

            SheetActionRow(
                icon = if (track.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                iconTint = if (track.isLiked) SpotifyGreen else SpotifyGray,
                label = if (track.isLiked) "Remove from liked songs" else "Add to liked songs",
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
                    label = "Remove from playlist",
                    onClick = { onRemoveFromPlaylist(); onDismiss() },
                )
            }
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 8.dp))
            SheetActionRow(
                icon = Icons.Rounded.Person,
                label = if (track.artistNames.size > 1) {
                    "Go to artist · ${track.artistNames.size} artists"
                } else {
                    "Go to artist · ${track.primaryArtist}"
                },
                onClick = { onDismiss(); onGoToArtist() },
            )
            SheetActionRow(
                icon = Icons.Rounded.Album,
                label = "Go to album · ${track.displayAlbum}",
                onClick = { onDismiss(); onGoToAlbum() },
            )
            SheetActionRow(
                icon = Icons.Rounded.Edit,
                label = "Edit tags & cover",
                onClick = { onDismiss(); onEditTags() },
            )
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 8.dp))
            SheetActionRow(
                icon = Icons.Rounded.DriveFileRenameOutline,
                label = "Rename file",
                onClick = { onDismiss(); onRenameFile() },
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                label = "Move to folder",
                onClick = { onDismiss(); onMoveFile() },
            )
            SheetActionRow(
                icon = Icons.Rounded.Delete,
                iconTint = SpotifyError,
                textColor = SpotifyError,
                label = "Delete file",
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlaylistArtwork(playlist = playlist, modifier = Modifier.size(48.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        playlist.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = SpotifyWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        playlist.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = SpotifyGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 8.dp))

            if (playlist.kind == PlaylistKind.FOLDER || playlist.kind == PlaylistKind.CUSTOM) {
                SheetActionRow(
                    icon = Icons.Rounded.Edit,
                    label = if (playlist.kind == PlaylistKind.FOLDER) "Rename display name" else "Rename playlist",
                    onClick = { onDismiss(); onRename() },
                )
                SheetActionRow(
                    icon = Icons.Rounded.Image,
                    label = "Change cover art",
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
                text = "Add to playlist",
                style = MaterialTheme.typography.titleLarge,
                color = SpotifyWhite,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 2.dp),
            )
            Text(
                text = track.displayTitle,
                style = MaterialTheme.typography.bodySmall,
                color = SpotifyGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                iconTint = SpotifyGreen,
                label = "Create playlist",
                onClick = { onDismiss(); onCreateNew() },
            )
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 8.dp))
            if (customPlaylists.isEmpty()) {
                Text(
                    text = "No custom playlists yet. Create one to group songs across folders without moving files.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpotifyGray,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.height(256.dp)) {
                    items(customPlaylists, key = { it.key }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .clickable {
                                    onSelectPlaylist(pl)
                                    onDismiss()
                                }
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PlaylistArtwork(playlist = pl, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    pl.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = SpotifyWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${pl.trackCount} ${if (pl.trackCount == 1) "song" else "songs"}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = SpotifyGray,
                                )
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
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = if (current.active) SpotifyGreen else SpotifyGray,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (current.active) "Sleep timer · ${current.label}" else "Sleep timer",
                    style = MaterialTheme.typography.titleLarge,
                    color = SpotifyWhite,
                )
            }
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 8.dp))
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
                HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(vertical = 8.dp))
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
                text = "Sort songs",
                style = MaterialTheme.typography.titleLarge,
                color = SpotifyWhite,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            TrackSortOption.entries.forEach { opt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { onSelect(opt); onDismiss() }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = opt.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (opt == selected) SpotifyGreen else SpotifyWhite,
                    )
                    if (opt == selected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = SpotifyGreen,
                            modifier = Modifier.size(18.dp),
                        )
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
                text = "Move to folder",
                style = MaterialTheme.typography.titleLarge,
                color = SpotifyWhite,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 2.dp),
            )
            Text(
                text = track.displayTitle,
                style = MaterialTheme.typography.bodySmall,
                color = SpotifyGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            )
            LazyColumn(modifier = Modifier.height(288.dp)) {
                items(folders.filter { it.kind == PlaylistKind.FOLDER && it.folderPath != track.folderPath }, key = { it.key }) { folder ->
                    SheetActionRow(
                        icon = Icons.Rounded.Folder,
                        iconTint = SpotifyGray,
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
        shape = RoundedCornerShape(16.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = SpotifyWhite) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SpotifyGreen,
                    focusedLabelColor = SpotifyGreen,
                    cursorColor = SpotifyGreen,
                    focusedTextColor = SpotifyWhite,
                    unfocusedTextColor = SpotifyWhite,
                    unfocusedBorderColor = SpotifyMuted,
                    unfocusedLabelColor = SpotifyGray,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { if (value.isNotBlank()) onConfirm(value.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SpotifyGreen,
                    contentColor = SpotifyAccentInk,
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 20.dp),
                modifier = Modifier.height(40.dp),
            ) {
                Text(
                    confirmText,
                    style = MaterialTheme.typography.labelLarge,
                    color = SpotifyAccentInk,
                    textAlign = TextAlign.Center,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(40.dp),
            ) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge, color = SpotifyGray)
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
        shape = RoundedCornerShape(16.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = SpotifyWhite) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = SpotifyGray) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SpotifyError,
                    contentColor = SpotifyWhite,
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 20.dp),
                modifier = Modifier.height(40.dp),
            ) {
                Text(
                    confirmText,
                    style = MaterialTheme.typography.labelLarge,
                    color = SpotifyWhite,
                    textAlign = TextAlign.Center,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(40.dp),
            ) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge, color = SpotifyGray)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseArtistSheet(
    artists: List<String>,
    onDismiss: () -> Unit,
    onSelectArtist: (String) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SpotifySurface,
        contentColor = SpotifyWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = "Artists on this song",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            HorizontalDivider(color = SpotifyDivider, modifier = Modifier.padding(bottom = 6.dp))
            artists.forEach { artistName ->
                SheetActionRow(
                    icon = Icons.Rounded.Person,
                    iconTint = SpotifyGreen,
                    label = artistName,
                    onClick = {
                        onDismiss()
                        onSelectArtist(artistName)
                    },
                )
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    iconTint: Color = SpotifyGray,
    textColor: Color = SpotifyWhite,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SpotifyGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
