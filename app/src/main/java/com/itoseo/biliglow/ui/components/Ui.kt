package com.itoseo.biliglow.ui.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonColors
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiDialogPlacement
import com.itos.coui.dialog.Dialog
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.data.BangumiItem
import com.itoseo.biliglow.data.VideoItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun glassSurface(alpha: Float = 1f): Color =
    if (CouiTheme.isDark) Color.White.copy(alpha = 0.085f * alpha) else Color.White.copy(alpha = 0.72f * alpha)

@Composable
fun subtleFill(): Color =
    if (CouiTheme.isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.045f)

@Composable
fun hairline(): Color =
    if (CouiTheme.isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.07f)

@Composable
fun AmbientBackground(modifier: Modifier = Modifier) {
    Box(modifier = modifier.background(CouiTheme.colorScheme.background))
}

@Composable
fun Modifier.pressScaleClickable(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        label = "pressScale",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
}

@Composable
fun IconBubble(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    tint: Color = CouiTheme.colorScheme.onSurface,
    background: Color = Color.Unspecified,
    enabled: Boolean = true,
) {
    val dark = CouiTheme.isDark
    val surface = if (background == Color.Unspecified) {
        CouiButtonDefaults.secondaryColors(dark).surface
    } else {
        background
    }
    Button(
        modifier = modifier.size(size),
        onClick = onClick,
        enabled = enabled,
        style = if (surface.alpha < 0.01f) CouiButtonStyle.Transparent else CouiButtonStyle.Secondary,
        colors = CouiButtonColors(
            surface = surface,
            content = tint,
            disabledSurface = surface.copy(alpha = surface.alpha * 0.45f),
            disabledContent = tint.copy(alpha = 0.38f),
        ),
        contentPadding = PaddingValues(0.dp),
    ) {
        Icon(
            modifier = Modifier.size(iconSize),
            imageVector = icon,
            contentDescription = contentDescription,
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = CouiShape(22.dp, 2f),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    val cardColor = CouiPageDefaults.themeColors().card
    Box(
        modifier = modifier
            .clip(shape)
            .background(cardColor)
            .padding(contentPadding),
    ) {
        content()
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = CouiTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    kind = CouiTextKind.GroupFooter,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                )
            }
        }
        action?.invoke()
    }
}

@Composable
fun BiliImage(
    url: String,
    modifier: Modifier = Modifier,
    shape: Shape = CouiShape(18.dp, 2f),
    contentScale: ContentScale = ContentScale.Crop,
    resizeSpec: String = "@640w.webp",
) {
    val context = LocalContext.current
    val colors = CouiTheme.colorScheme
    val imageUrl = remember(url, resizeSpec) { biliImageUrl(url, resizeSpec) }
    val request = remember(imageUrl, context) {
        ImageRequest.Builder(context)
            .data(imageUrl)
            .crossfade(false)
            .build()
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.container),
    ) {
        if (url.isNotBlank()) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun Avatar(url: String, name: String, size: Dp, modifier: Modifier = Modifier) {
    val colors = CouiTheme.colorScheme
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.accent.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNotBlank()) {
            val context = LocalContext.current
            val avatarUrl = remember(url) { biliImageUrl(url, "@96w_96h_1c.webp") }
            val request = remember(avatarUrl, context) {
                ImageRequest.Builder(context).data(avatarUrl).crossfade(false).build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            BasicText(
                text = name.firstOrNull()?.toString() ?: "B",
                style = androidx.compose.ui.text.TextStyle(
                    color = colors.accent,
                    fontSize = androidx.compose.ui.unit.TextUnit(size.value * 0.4f, androidx.compose.ui.unit.TextUnitType.Sp),
                ),
                maxLines = 1,
            )
        }
    }
}

/**
 * 哔哩哔哩图片 CDN 支持在地址后追加处理参数（宽度、裁剪和 WebP）。
 * 缩略图使用小尺寸 WebP，可避免番剧海报等 1MB+ 原图在移动网络下超时。
 */
fun biliImageUrl(url: String, spec: String?): String {
    if (spec.isNullOrBlank() || url.isBlank()) return url
    if (!url.startsWith("http://") && !url.startsWith("https://")) return url
    if (url.contains('@')) return url
    val queryIndex = url.indexOf('?')
    val base = if (queryIndex >= 0) url.substring(0, queryIndex) else url
    val query = if (queryIndex >= 0) url.substring(queryIndex) else ""
    return "$base$spec$query"
}

@Composable
fun DurationBadge(text: String, modifier: Modifier = Modifier) {
    if (text.isBlank()) return
    Box(
        modifier = modifier
            .clip(CouiCapsuleShape)
            .background(Color.Black.copy(alpha = 0.62f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        BasicText(
            text = text,
            style = androidx.compose.ui.text.TextStyle(
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun VideoGridCard(
    video: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showOwner: Boolean = true,
) {
    val colors = CouiTheme.colorScheme
    val cardColor = CouiPageDefaults.themeColors().card
    val shape = CouiShape(20.dp, 2f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScaleClickable(onClick = onClick)
            .clip(shape)
            .background(cardColor),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            BiliImage(
                url = video.cover,
                modifier = Modifier.fillMaxSize(),
                shape = CouiShape(20.dp, 2f),
            )
            DurationBadge(
                text = formatDurationSeconds(video.durationSec),
                modifier = Modifier.align(Alignment.BottomEnd).padding(7.dp),
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = video.title,
                kind = CouiTextKind.ItemTitle,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (showOwner) {
                    Text(
                        text = video.owner.name.ifBlank { "哔哩哔哩" },
                        kind = CouiTextKind.GroupFooter,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = "·",
                        kind = CouiTextKind.GroupFooter,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    text = "${formatCount(video.stats.view)}播放",
                    kind = CouiTextKind.GroupFooter,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun VideoRowCard(
    video: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rank: Int? = null,
    summary: String? = null,
    showCover: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = CouiTheme.colorScheme
    val shape = CouiShape(20.dp, 2f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScaleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (rank != null) {
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .padding(top = 2.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = rank.toString(),
                    kind = CouiTextKind.HomeTitle,
                    color = if (rank <= 3) colors.accent else colors.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (showCover) {
            Box(
                modifier = Modifier
                    .width(148.dp)
                    .aspectRatio(16f / 9f),
            ) {
                BiliImage(
                    url = video.cover,
                    modifier = Modifier.fillMaxSize(),
                    shape = shape,
                )
                DurationBadge(
                    text = formatDurationSeconds(video.durationSec),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = video.title,
                kind = CouiTextKind.ItemTitle,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
            val meta = summary ?: buildString {
                if (video.owner.name.isNotBlank()) {
                    append(video.owner.name)
                    append(" · ")
                }
                append(formatCount(video.stats.view))
                append("播放")
                if (video.stats.danmaku > 0) {
                    append(" · ")
                    append(formatCount(video.stats.danmaku))
                    append("弹幕")
                }
            }
            Text(
                text = meta,
                kind = CouiTextKind.GroupFooter,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
        }
        trailing?.invoke()
    }
}

@Composable
fun BangumiPosterCard(
    item: BangumiItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rank: Int? = null,
) {
    val colors = CouiTheme.colorScheme
    Column(
        modifier = modifier
            .pressScaleClickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.74f),
        ) {
            BiliImage(
                url = item.cover,
                modifier = Modifier.fillMaxSize(),
                shape = CouiShape(18.dp, 2f),
            )
            if (item.score.isNotBlank() && item.score != "0.0") {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(CouiCapsuleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    BasicText(
                        text = item.score,
                        style = androidx.compose.ui.text.TextStyle(
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        ),
                        maxLines = 1,
                    )
                }
            }
            if (item.indexShow.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(CouiCapsuleShape)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    BasicText(
                        text = item.indexShow,
                        style = androidx.compose.ui.text.TextStyle(
                            color = Color.White,
                            fontSize = 10.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }
            if (rank != null && rank <= 3) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(CouiCapsuleShape)
                        .background(colors.accent)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    BasicText(
                        text = "TOP $rank",
                        style = androidx.compose.ui.text.TextStyle(
                            color = colors.onAccent,
                            fontSize = 9.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
        Text(
            text = item.title,
            kind = CouiTextKind.ItemTitle,
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Text(
            text = item.subTitle.ifBlank { item.badge }.ifBlank { "　" },
            kind = CouiTextKind.GroupFooter,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 34.dp, vertical = 52.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(subtleFill()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(28.dp),
                imageVector = icon,
                contentDescription = null,
                tint = CouiTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = title,
            kind = CouiTextKind.ItemTitle,
            color = CouiTheme.colorScheme.onSurface,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
        Text(
            text = description,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 4,
        )
        if (action != null) {
            Box(Modifier.padding(top = 4.dp)) { action() }
        }
    }
}

@Composable
fun ErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "加载失败",
                kind = CouiTextKind.ItemTitle,
                color = CouiTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = message,
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 4,
            )
            Button(onClick = onRetry) {
                Text(text = "重试", kind = CouiTextKind.Button)
            }
        }
    }
}

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = CouiShape(16.dp, 2f),
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeletonAlpha",
    )
    Box(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .clip(shape)
            .background(subtleFill()),
    )
}

@Composable
fun SkeletonVideoCard(modifier: Modifier = Modifier) {
    val cardColor = CouiPageDefaults.themeColors().card
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CouiShape(20.dp, 2f))
            .background(cardColor),
    ) {
        SkeletonBox(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f), shape = CouiShape(20.dp, 2f))
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SkeletonBox(Modifier.fillMaxWidth().height(14.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.62f).height(14.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.4f).height(10.dp))
        }
    }
}

@Composable
fun LoginRequired(
    title: String,
    description: String,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        EmptyState(
            icon = AppIcons.PersonOutline,
            title = title,
            description = description,
            action = {
                PrimaryButton(
                    text = "扫码登录",
                    onClick = onLogin,
                    icon = AppIcons.Person,
                )
            },
        )
    }
}

@Composable
fun ConfirmDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmText: String = "确定",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dark = CouiTheme.isDark
    val backdrop = rememberCouiWindowBackdrop()
    val material = if (CouiDialogDefaults.isMaterialSupported() && backdrop != null) {
        CouiDialogDefaults.material(dark)
    } else {
        null
    }
    Dialog(
        visible = visible,
        onDismissRequest = onDismiss,
        dark = dark,
        title = title,
        message = message,
        confirmAction = CouiDialogAction(confirmText, onClick = { onConfirm() }),
        dismissAction = CouiDialogAction("取消", onClick = { onDismiss() }),
        placement = CouiDialogPlacement.Center,
        material = material,
        backdrop = backdrop,
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Button(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        style = CouiButtonStyle.Primary,
    ) {
        if (icon != null) {
            Icon(modifier = Modifier.size(18.dp), imageVector = icon, contentDescription = null)
        }
        Text(text = text, kind = CouiTextKind.Button, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Button(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        style = CouiButtonStyle.Secondary,
    ) {
        if (icon != null) {
            Icon(modifier = Modifier.size(18.dp), imageVector = icon, contentDescription = null)
        }
        Text(text = text, kind = CouiTextKind.Button, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

fun formatCount(value: Long): String {
    return when {
        value >= 100_000_000L -> trimDecimal(value / 100_000_000.0) + "亿"
        value >= 10_000L -> trimDecimal(value / 10_000.0) + "万"
        else -> value.toString()
    }
}

private fun trimDecimal(value: Double): String {
    val rounded = Math.round(value * 10.0) / 10.0
    return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else String.format(Locale.US, "%.1f", rounded)
}

fun formatDurationSeconds(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val secs = safe % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, secs)
    }
}

fun formatDurationMs(ms: Long): String = formatDurationSeconds((ms / 1000L).coerceAtLeast(0))

fun formatDate(seconds: Long): String {
    if (seconds <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(seconds * 1000L))
}

fun formatDateTime(ms: Long): String {
    if (ms <= 0L) return ""
    return SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(ms))
}

fun formatRelativeTime(seconds: Long): String {
    if (seconds <= 0L) return ""
    val diff = (System.currentTimeMillis() / 1000L - seconds).coerceAtLeast(0)
    return when {
        diff < 60 -> "刚刚"
        diff < 3600 -> "${diff / 60}分钟前"
        diff < 86400 -> "${diff / 3600}小时前"
        diff < 86400 * 30 -> "${diff / 86400}天前"
        else -> formatDate(seconds)
    }
}

fun Context.openUrl(url: String) {
    runCatching {
        startActivity(
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.onFailure {
        Toast.makeText(this, "无法打开链接", Toast.LENGTH_SHORT).show()
    }
}

fun Context.findActivity(): android.app.Activity? {
    var current: Context? = this
    while (current is android.content.ContextWrapper) {
        if (current is android.app.Activity) return current
        current = current.baseContext
    }
    return current as? android.app.Activity
}

fun Context.shareText(text: String, title: String = "分享") {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, title)
        }
        startActivity(Intent.createChooser(intent, title))
    }.onFailure {
        Toast.makeText(this, "无法分享", Toast.LENGTH_SHORT).show()
    }
}

fun toast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}
