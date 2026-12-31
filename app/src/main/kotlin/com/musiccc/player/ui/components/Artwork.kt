package com.musiccc.player.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import com.musiccc.player.data.model.PlaylistKind
import com.musiccc.player.data.model.PlaylistSummary
import com.musiccc.player.ui.theme.AllSongsGradientBottom
import com.musiccc.player.ui.theme.AllSongsGradientTop
import com.musiccc.player.ui.theme.BrowseCardColors
import com.musiccc.player.ui.theme.LikedGradientBottom
import com.musiccc.player.ui.theme.LikedGradientTop
import com.musiccc.player.ui.theme.SpotifyElevated
import com.musiccc.player.ui.theme.SpotifyWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

@Composable
fun TrackArtwork(
    artworkPath: String?,
    fallbackSeed: String = "",
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(4.dp),
    icon: ImageVector = Icons.Rounded.MusicNote,
    iconSize: Dp = 24.dp,
) {
    val file = remember(artworkPath) {
        artworkPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (file != null) {
                    Brush.linearGradient(listOf(SpotifyElevated, SpotifyElevated))
                } else {
                    val base = BrowseCardColors[abs(fallbackSeed.hashCode()) % BrowseCardColors.size]
                    Brush.linearGradient(listOf(base.copy(alpha = 0.72f), SpotifyElevated))
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (file != null) {
            AsyncImage(
                model = file,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SpotifyWhite.copy(alpha = 0.75f),
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
fun ArtistArtwork(
    artworkPath: String?,
    artistName: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp,
) {
    TrackArtwork(
        artworkPath = artworkPath,
        fallbackSeed = artistName,
        modifier = modifier,
        shape = CircleShape,
        icon = Icons.Rounded.Person,
        iconSize = iconSize,
    )
}

@Composable
fun AlbumArtwork(
    artworkPath: String?,
    albumName: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(6.dp),
    iconSize: Dp = 28.dp,
) {
    TrackArtwork(
        artworkPath = artworkPath,
        fallbackSeed = albumName,
        modifier = modifier,
        shape = shape,
        icon = Icons.Rounded.Album,
        iconSize = iconSize,
    )
}

@Composable
fun PlaylistArtwork(
    playlist: PlaylistSummary,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(6.dp),
    iconSize: Dp = 28.dp,
) {
    when {
        playlist.kind == PlaylistKind.LIKED && playlist.coverArtPath == null -> {
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(LikedGradientTop, LikedGradientBottom))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Liked Songs",
                    tint = SpotifyWhite,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
        playlist.kind == PlaylistKind.ALL_SONGS && playlist.coverArtPath == null -> {
            Box(
                modifier = modifier
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(AllSongsGradientTop, AllSongsGradientBottom))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = "All Songs",
                    tint = SpotifyWhite,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
        playlist.coverArtPath != null -> {
            TrackArtwork(
                artworkPath = playlist.coverArtPath,
                fallbackSeed = playlist.name,
                modifier = modifier,
                shape = shape,
                icon = Icons.Rounded.Folder,
                iconSize = iconSize,
            )
        }
        playlist.fallbackArtPaths.size >= 4 -> {
            Column(modifier = modifier.clip(shape)) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    TrackArtwork(playlist.fallbackArtPaths[0], playlist.name, Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(0.dp), iconSize = iconSize * 0.5f)
                    TrackArtwork(playlist.fallbackArtPaths[1], playlist.name, Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(0.dp), iconSize = iconSize * 0.5f)
                }
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    TrackArtwork(playlist.fallbackArtPaths[2], playlist.name, Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(0.dp), iconSize = iconSize * 0.5f)
                    TrackArtwork(playlist.fallbackArtPaths[3], playlist.name, Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(0.dp), iconSize = iconSize * 0.5f)
                }
            }
        }
        playlist.fallbackArtPaths.isNotEmpty() -> {
            TrackArtwork(
                artworkPath = playlist.fallbackArtPaths.first(),
                fallbackSeed = playlist.name,
                modifier = modifier,
                shape = shape,
                icon = if (playlist.kind == PlaylistKind.FOLDER) Icons.Rounded.Folder else Icons.Rounded.MusicNote,
                iconSize = iconSize,
            )
        }
        else -> {
            TrackArtwork(
                artworkPath = null,
                fallbackSeed = playlist.name,
                modifier = modifier,
                shape = shape,
                icon = if (playlist.kind == PlaylistKind.FOLDER) Icons.Rounded.Folder else Icons.Rounded.LibraryMusic,
                iconSize = iconSize,
            )
        }
    }
}

private val paletteCache = mutableMapOf<String, Color>()

/**
 * Extracts a subtle dominant/muted color from an artwork file for Spotify-style background tinting.
 * Always muted & blended delicately over dark surface per user request ("subtle not too much").
 */
@Composable
fun rememberSubtleArtTint(
    artworkPath: String?,
    enabled: Boolean,
    defaultColor: Color = Color(0xFF282828),
): Color {
    var tint by remember(artworkPath, enabled) {
        mutableStateOf(
            if (!enabled || artworkPath == null) defaultColor else paletteCache[artworkPath] ?: defaultColor
        )
    }

    LaunchedEffect(artworkPath, enabled) {
        if (!enabled || artworkPath.isNullOrBlank()) {
            tint = defaultColor
            return@LaunchedEffect
        }
        paletteCache[artworkPath]?.let {
            tint = it
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            try {
                val file = File(artworkPath)
                if (!file.exists()) return@withContext defaultColor
                val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@withContext defaultColor
                val palette = Palette.from(bmp).maximumColorCount(8).generate()
                bmp.recycle()
                val rawInt = palette.darkVibrantSwatch?.rgb
                    ?: palette.dominantSwatch?.rgb
                    ?: palette.mutedSwatch?.rgb
                    ?: return@withContext defaultColor
                Color(rawInt)
            } catch (_: Exception) {
                defaultColor
            }
        }
        paletteCache[artworkPath] = extracted
        tint = extracted
    }
    return tint
}
