package com.musiccc.player.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object SpotifyIcons {
    /** Outlined house matching Spotify's inactive Home tab icon. */
    val HomeOutlined: ImageVector by lazy {
        ImageVector.Builder(
            name = "SpotifyHomeOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.5f, 10.2f)
                lineTo(12f, 3.2f)
                lineTo(20.5f, 10.2f)
                verticalLineTo(19.8f)
                arcTo(1.2f, 1.2f, 0f, false, true, 19.3f, 21f)
                horizontalLineTo(14.5f)
                verticalLineTo(14.8f)
                arcTo(0.8f, 0.8f, 0f, false, false, 13.7f, 14f)
                horizontalLineTo(10.3f)
                arcTo(0.8f, 0.8f, 0f, false, false, 9.5f, 14.8f)
                verticalLineTo(21f)
                horizontalLineTo(4.7f)
                arcTo(1.2f, 1.2f, 0f, false, true, 3.5f, 19.8f)
                close()
            }
        }.build()
    }

    /** Filled solid house matching Spotify's active Home tab icon. */
    val HomeFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "SpotifyHomeFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.White),
                pathFillType = PathFillType.EvenOdd,
            ) {
                moveTo(12.6f, 2.7f)
                arcTo(1f, 1f, 0f, false, false, 11.4f, 2.7f)
                lineTo(3.3f, 9.4f)
                arcTo(1f, 1f, 0f, false, false, 3f, 10.15f)
                verticalLineTo(19.8f)
                arcTo(1.2f, 1.2f, 0f, false, false, 4.2f, 21f)
                horizontalLineTo(9.5f)
                verticalLineTo(14.8f)
                arcTo(0.8f, 0.8f, 0f, false, true, 10.3f, 14f)
                horizontalLineTo(13.7f)
                arcTo(0.8f, 0.8f, 0f, false, true, 14.5f, 14.8f)
                verticalLineTo(21f)
                horizontalLineTo(19.8f)
                arcTo(1.2f, 1.2f, 0f, false, false, 21f, 19.8f)
                verticalLineTo(10.15f)
                arcTo(1f, 1f, 0f, false, false, 20.7f, 9.4f)
                close()
            }
        }.build()
    }

    /** Outlined magnifying glass matching Spotify's inactive Search tab icon. */
    val SearchOutlined: ImageVector by lazy {
        ImageVector.Builder(
            name = "SpotifySearchOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(17.5f, 10.75f)
                arcTo(6.75f, 6.75f, 0f, true, true, 4f, 10.75f)
                arcTo(6.75f, 6.75f, 0f, true, true, 17.5f, 10.75f)
                close()
                moveTo(15.6f, 15.6f)
                lineTo(20.5f, 20.5f)
            }
        }.build()
    }

    /** Magnifying glass with solid filled center dot matching Spotify's active Search tab icon. */
    val SearchFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "SpotifySearchFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Outer thick ring
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(17.5f, 10.75f)
                arcTo(6.75f, 6.75f, 0f, true, true, 4f, 10.75f)
                arcTo(6.75f, 6.75f, 0f, true, true, 17.5f, 10.75f)
                close()
                moveTo(15.7f, 15.7f)
                lineTo(20.5f, 20.5f)
            }
            // Filled inner lens dot (Spotify active Search signature)
            path(fill = SolidColor(Color.White)) {
                moveTo(14.3f, 10.75f)
                arcTo(3.55f, 3.55f, 0f, true, true, 7.2f, 10.75f)
                arcTo(3.55f, 3.55f, 0f, true, true, 14.3f, 10.75f)
                close()
            }
        }.build()
    }

    /** Outlined 3-bar Library icon matching Spotify's inactive Your Library tab icon. */
    val LibraryOutlined: ImageVector by lazy {
        ImageVector.Builder(
            name = "SpotifyLibraryOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 4f)
                verticalLineTo(20f)
                moveTo(9f, 4f)
                verticalLineTo(20f)
                moveTo(13.5f, 4f)
                verticalLineTo(20f)
                horizontalLineTo(19.5f)
                verticalLineTo(8f)
                close()
            }
        }.build()
    }

    /** Filled 3-bar Library icon matching Spotify's active Your Library tab icon. */
    val LibraryFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "SpotifyLibraryFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 4f)
                verticalLineTo(20f)
                moveTo(9f, 4f)
                verticalLineTo(20f)
            }
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 0.8f,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(13f, 3.8f)
                lineTo(20f, 8.2f)
                verticalLineTo(20.2f)
                horizontalLineTo(13f)
                close()
            }
        }.build()
    }

    /** Spotify Connect speaker-with-bracket icon shown on the MiniPlayer and output controls. */
    val ConnectSpeaker: ImageVector by lazy {
        ImageVector.Builder(
            name = "SpotifyConnectSpeaker",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            // Left bracket representing phone / source
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(7.2f, 5.5f)
                horizontalLineTo(5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 3.5f, 7f)
                verticalLineTo(17f)
                arcTo(1.5f, 1.5f, 0f, false, false, 5f, 18.5f)
                horizontalLineTo(7.2f)
            }
            // Right rounded speaker cabinet
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12.2f, 4.5f)
                horizontalLineTo(18.8f)
                arcTo(1.7f, 1.7f, 0f, false, true, 20.5f, 6.2f)
                verticalLineTo(17.8f)
                arcTo(1.7f, 1.7f, 0f, false, true, 18.8f, 19.5f)
                horizontalLineTo(12.2f)
                arcTo(1.7f, 1.7f, 0f, false, true, 10.5f, 17.8f)
                verticalLineTo(6.2f)
                arcTo(1.7f, 1.7f, 0f, false, true, 12.2f, 4.5f)
                close()
            }
            // Small tweeter dot
            path(fill = SolidColor(Color.White)) {
                moveTo(16.7f, 8.8f)
                arcTo(1.2f, 1.2f, 0f, true, true, 14.3f, 8.8f)
                arcTo(1.2f, 1.2f, 0f, true, true, 16.7f, 8.8f)
                close()
            }
            // Larger woofer ring/dot
            path(fill = SolidColor(Color.White)) {
                moveTo(18f, 14.6f)
                arcTo(2.5f, 2.5f, 0f, true, true, 13f, 14.6f)
                arcTo(2.5f, 2.5f, 0f, true, true, 18f, 14.6f)
                close()
            }
        }.build()
    }
}
