package com.itoseo.biliglow.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons

/**
 * 媒体场景专用、COUI 图标集未覆盖的图形。路径来自 Material Icons（Apache-2.0），
 * 其余通用操作图标直接使用 coui-icons。
 */
object AppIcons {
    val Home: ImageVector = icon(
        "Home",
        "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z",
    )
    val HomeOutline: ImageVector = icon(
        "HomeOutline",
        "M12 5.69l5 4.5V18h-2v-6H9v6H7v-7.81l5-4.5M12 3L2 12h3v8h6v-6h2v6h6v-8h3L12 3z",
    )
    val Hot: ImageVector = icon(
        "Hot",
        "M13.5.67s.74 2.65.74 4.8c0 2.06-1.35 3.73-3.41 3.73-2.07 0-3.63-1.67-3.63-3.73l.03-.36C5.21 7.51 4 10.62 4 14c0 4.42 3.58 8 8 8s8-3.58 8-8C20 8.61 17.41 3.8 13.5.67zM11.71 19c-1.78 0-3.22-1.4-3.22-3.14 0-1.62 1.05-2.76 2.81-3.12 1.77-.36 3.6-1.21 4.62-2.58.39 1.29.59 2.65.59 4.04 0 2.65-2.15 4.8-4.8 4.8z",
    )
    val TvOutline: ImageVector = icon(
        "TvOutline",
        "M21 3H3c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h5v2h8v-2h5c1.1 0 1.99-.9 1.99-2L23 5c0-1.1-.9-2-2-2zm0 14H3V5h18v12z",
    )
    val LiveTv: ImageVector = icon(
        "LiveTv",
        "M21 6h-7.59l3.29-3.29L16 2l-4 4-4-4-.71.71L10.59 6H3c-1.1 0-2 .89-2 2v12c0 1.1.9 2 2 2h18c1.1 0 2-.9 2-2V8c0-1.11-.9-2-2-2zm0 14H3V8h18v12zM9 10v6l5-3z",
    )
    val Person: ImageVector = icon(
        "Person",
        "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z",
    )
    val PersonOutline: ImageVector = icon(
        "PersonOutline",
        "M12 6c1.1 0 2 .9 2 2s-.9 2-2 2-2-.9-2-2 .9-2 2-2m0 10c2.7 0 5.8 1.29 6 2H6c.23-.72 3.31-2 6-2m0-12c-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4-1.79-4-4-4zm0 10c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z",
    )
    val Refresh: ImageVector = icon(
        "Refresh",
        "M17.65 6.35C16.2 4.9 14.21 4 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08c-.82 2.33-3.04 4-5.65 4-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z",
    )
    val Clock: ImageVector = icon(
        "Clock",
        "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z",
    )
    val History: ImageVector = icon(
        "History",
        "M13 3c-4.97 0-9 4.03-9 9H1l3.89 3.89.07.14L9 12H6c0-3.87 3.13-7 7-7s7 3.13 7 7-3.13 7-7 7c-1.93 0-3.68-.79-4.94-2.06l-1.42 1.42C8.27 19.99 10.51 21 13 21c4.97 0 9-4.03 9-9s-4.03-9-9-9zm-1 5v5l4.28 2.54.72-1.21-3.5-2.08V8H12z",
    )
    val Play: ImageVector = icon("Play", "M8 5v14l11-7z")
    val Pause: ImageVector = icon("Pause", "M6 19h4V5H6v14zm8-14v14h4V5h-4z")
    val SkipNext: ImageVector = icon("SkipNext", "M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z")
    val Fullscreen: ImageVector = icon(
        "Fullscreen",
        "M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z",
    )
    val FullscreenExit: ImageVector = icon(
        "FullscreenExit",
        "M5 16h3v3h2v-5H5v2zm3-8H5v2h5V5H8v3zm6 11h2v-3h3v-2h-5v5zm2-11V5h-2v5h5V8h-3z",
    )
    val Star: ImageVector = icon(
        "Star",
        "M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z",
    )
    val ThumbUp: ImageVector = icon(
        "ThumbUp",
        "M1 21h4V9H1v12zm22-11c0-1.1-.9-2-2-2h-6.31l.95-4.57.03-.32c0-.41-.17-.79-.44-1.06L14.17 1 7.58 7.59C7.22 7.95 7 8.45 7 9v10c0 1.1.9 2 2 2h9c.83 0 1.54-.5 1.84-1.22l3.02-7.05c.09-.23.14-.47.14-.73v-2zM16 19H9V9l5.34-5.34L15.5 9H21l-3 7h-2v3z",
    )
    val ThumbUpFilled: ImageVector = icon(
        "ThumbUpFilled",
        "M1 21h4V9H1v12zm22-11c0-1.1-.9-2-2-2h-6.31l.95-4.57.03-.32c0-.41-.17-.79-.44-1.06L14.17 1 7.58 7.59C7.22 7.95 7 8.45 7 9v10c0 1.1.9 2 2 2h9c.83 0 1.54-.5 1.84-1.22l3.02-7.05c.09-.23.14-.47.14-.73v-2z",
    )
    val Send: ImageVector = icon(
        "Send",
        "M2.01 21L23 12 2.01 3 2 10l15 2-15 2z",
    )
    val Coin: ImageVector = icon(
        "Coin",
        "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm.31-8.86c-1.77-.45-2.34-.94-2.34-1.67 0-.84.79-1.43 2.1-1.43 1.38 0 1.89.66 1.93 1.67h1.71c-.04-1.37-.89-2.64-2.58-3.02V4h-2.17v1.65c-1.56.32-2.81 1.29-2.81 2.86 0 1.51 1.24 2.26 3.36 2.71 1.95.41 2.34 1.01 2.34 1.69 0 .86-.73 1.48-2.13 1.48-1.61 0-2.2-.75-2.27-1.78h-1.7c.05 1.51 1.05 2.75 2.88 3.1V18h2.17v-1.63c1.94-.34 3.02-1.46 3.02-2.98 0-1.74-1.5-2.49-3.61-2.94z",
    )
    val OpenInNew: ImageVector = icon(
        "OpenInNew",
        "M19 19H5V5h7V3H5c-1.11 0-2 .9-2 2v14c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2v-7h-2v7zM14 3v2h3.59l-9.83 9.83 1.41 1.41L19 6.41V10h2V3h-7z",
    )
    val Sparkle: ImageVector = icon(
        "Sparkle",
        "M19 9l1.25-2.75L23 5l-2.75-1.25L19 1l-1.25 2.75L15 5l2.75 1.25L19 9zm-7.5.5L9 4 6.5 9.5 1 12l5.5 2.5L9 20l2.5-5.5L17 12l-5.5-2.5zM19 15l-1.25 2.75L15 19l2.75 1.25L19 23l1.25-2.75L23 19l-2.75-1.25L19 15z",
    )
    val Danmaku: ImageVector = icon(
        "Danmaku",
        "M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zM8 14H6v-2h2v2zm0-3H6V9h2v2zm0-3H6V6h2v2zm7 6h-5v-2h5v2zm3-3h-8V9h8v2zm0-3h-8V6h8v2z",
    )
    val Emoji: ImageVector = icon(
        "Emoji",
        "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm3.5-9c.83 0 1.5-.67 1.5-1.5S16.33 8 15.5 8 14 8.67 14 9.5s.67 1.5 1.5 1.5zm-7 0c.83 0 1.5-.67 1.5-1.5S9.33 8 8.5 8 7 8.67 7 9.5 7.67 11 8.5 11zm3.5 6.5c2.33 0 4.31-1.46 5.11-3.5H6.89c.8 2.04 2.78 3.5 5.11 3.5z",
    )
    val Image: ImageVector = icon(
        "Image",
        "M21 19V5c0-1.1-.9-2-2-2H5c-1.1 0-2 .9-2 2v14c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2zM8.5 13.5l2.5 3.01L14.5 12l4.5 6H5l3.5-4.5z",
    )
    val Search: ImageVector
        @Composable get() = CouiIcons.Outlined.Search
    val Close: ImageVector
        @Composable get() = CouiIcons.Outlined.Close
    val Back: ImageVector
        @Composable get() = CouiIcons.Outlined.Back
    val Next: ImageVector
        @Composable get() = CouiIcons.Outlined.Next
    val Setting: ImageVector
        @Composable get() = CouiIcons.Outlined.Setting
    val Info: ImageVector
        @Composable get() = CouiIcons.Outlined.Info
    val Share: ImageVector
        @Composable get() = CouiIcons.Outlined.Share
    val Favorite: ImageVector
        @Composable get() = CouiIcons.Outlined.Favorite
    val FavoriteFilled: ImageVector
        @Composable get() = CouiIcons.Filled.Favorite
    val Delete: ImageVector
        @Composable get() = CouiIcons.Outlined.Delete
    val More: ImageVector
        @Composable get() = CouiIcons.Outlined.More
    val Popup: ImageVector
        @Composable get() = CouiIcons.Outlined.Popup
    val BookOpen: ImageVector
        @Composable get() = CouiIcons.Filled.BookOpen
    val Sun: ImageVector
        @Composable get() = CouiIcons.Filled.Sun
    val Volume: ImageVector
        @Composable get() = CouiIcons.Filled.Volume
    val Scan: ImageVector
        @Composable get() = CouiIcons.Outlined.Scan

    private fun icon(name: String, pathData: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(pathData),
            fill = SolidColor(Color.Black),
        ).build()
}

@Composable
fun AppIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
    size: Dp = 24.dp,
) {
    if (tint == Color.Unspecified) {
        Icon(
            modifier = modifier.then(Modifier.size(size)),
            imageVector = icon,
            contentDescription = contentDescription,
        )
    } else {
        Icon(
            modifier = modifier.then(Modifier.size(size)),
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
        )
    }
}
