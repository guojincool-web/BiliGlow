package com.itoseo.biliglow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.layout.Scaffold
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.data.HistoryEntry
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.BiliImage
import com.itoseo.biliglow.ui.components.ConfirmDialog
import com.itoseo.biliglow.ui.components.DurationBadge
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.IconBubble
import com.itoseo.biliglow.ui.components.TopBarIconButton
import com.itoseo.biliglow.ui.components.formatDurationMs
import com.itoseo.biliglow.ui.components.formatRelativeTime
import com.itoseo.biliglow.ui.components.pressScaleClickable
import com.itoseo.biliglow.ui.openHistoryEntry

@Composable
fun HistoryScreen(
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    val history by vm.history.collectAsStateWithLifecycle()
    var showClear by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "观看历史",
                onBack = onBack,
                actions = {
                    if (history.isNotEmpty()) {
                        TopBarIconButton(
                            icon = AppIcons.Delete,
                            contentDescription = "清空观看历史",
                            onClick = { showClear = true },
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (history.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    icon = AppIcons.History,
                    title = "还没有观看记录",
                    description = "播放视频后会自动保存进度，下一次可以从上次的位置继续。所有记录只保存在本机。",
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + 4.dp,
                    bottom = padding.calculateBottomPadding() + 28.dp,
                ),
            ) {
                item(key = "history_note") {
                    CouiText(
                        text = "按最近观看排序 · 进度只保存在本机 · 点击条目继续播放",
                        kind = CouiTextKind.GroupFooter,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                        maxLines = 2,
                        textAlign = TextAlign.Start,
                    )
                }
                items(history, key = { it.key }) { entry ->
                    HistoryRow(
                        entry = entry,
                        onResume = { openHistoryEntry(entry, onOpen) },
                        onRemove = { vm.removeHistory(entry.key) },
                    )
                }
            }
        }
    }

    ConfirmDialog(
        visible = showClear,
        title = "清空观看历史",
        message = "将移除本机保存的全部观看记录和播放进度，此操作不可撤销。",
        confirmText = "清空",
        onConfirm = {
            showClear = false
            vm.clearHistory()
        },
        onDismiss = { showClear = false },
    )
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    onResume: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val progress = entry.progressFraction()
    val finished = entry.durationMs > 0L && progress >= 0.97f
    val subtitle = when {
        entry.seasonId > 0L -> buildString {
            if (entry.pageIndex > 0) append("第 ${entry.pageIndex} 话")
            if (entry.pagePart.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(entry.pagePart)
            }
        }
        entry.totalPages > 1 && entry.pagePart.isNotBlank() -> "P${entry.pageIndex} · ${entry.pagePart}"
        else -> entry.ownerName
    }
    val progressText = if (finished) {
        "已看完 · 点击重播"
    } else if (entry.durationMs > 0L) {
        "看到 ${formatDurationMs(entry.positionMs)} / ${formatDurationMs(entry.durationMs)}"
    } else {
        "点击继续播放"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .pressScaleClickable(onClick = onResume)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .width(148.dp)
                .aspectRatio(16f / 9f),
        ) {
            BiliImage(
                url = entry.cover,
                modifier = Modifier.fillMaxSize(),
                shape = CouiShape(18.dp, 2f),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.Black.copy(alpha = 0.35f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceAtLeast(0.02f))
                        .height(3.dp)
                        .background(colors.accent),
                )
            }
            if (entry.durationMs > 0L) {
                DurationBadge(
                    text = formatDurationMs(entry.durationMs),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 8.dp, end = 6.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CouiText(
                text = entry.title.ifBlank { "未命名视频" },
                kind = CouiTextKind.ItemTitle,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
            if (subtitle.isNotBlank()) {
                CouiText(
                    text = subtitle,
                    kind = CouiTextKind.GroupFooter,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                )
            }
            CouiText(
                text = progressText,
                kind = CouiTextKind.GroupFooter,
                color = if (finished) colors.onSurfaceVariant else colors.accent,
                maxLines = 1,
                textAlign = TextAlign.Start,
            )
            CouiText(
                text = formatRelativeTime(entry.updatedAt / 1000L),
                kind = CouiTextKind.GroupFooter,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.Start,
            )
        }
        IconBubble(
            icon = AppIcons.Delete,
            contentDescription = "移除这条记录",
            onClick = onRemove,
            modifier = Modifier.padding(top = 2.dp),
            size = 34.dp,
            iconSize = 18.dp,
            tint = colors.onSurfaceVariant,
            background = Color.Transparent,
        )
    }
}
