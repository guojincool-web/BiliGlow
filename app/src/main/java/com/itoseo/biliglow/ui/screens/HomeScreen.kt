package com.itoseo.biliglow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.HomeViewModel
import com.itoseo.biliglow.data.HistoryEntry
import com.itoseo.biliglow.data.VideoItem
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.openHistoryEntry
import com.itoseo.biliglow.ui.components.BiliImage
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.ErrorCard
import com.itoseo.biliglow.ui.components.SectionHeader
import com.itoseo.biliglow.ui.components.SkeletonBox
import com.itoseo.biliglow.ui.components.SkeletonVideoCard
import com.itoseo.biliglow.ui.components.VideoGridCard
import com.itoseo.biliglow.ui.components.formatCount
import com.itoseo.biliglow.ui.components.formatDurationMs
import com.itoseo.biliglow.ui.components.pressScaleClickable
import com.itoseo.biliglow.ui.components.subtleFill
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    vm: BiliGlowViewModel,
    homeVm: HomeViewModel,
    contentPadding: PaddingValues,
    onOpen: (AppRoute) -> Unit,
) {
    val state by homeVm.state.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 8 && lastVisible >= info.totalItemsCount - 4
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) homeVm.loadMore()
    }

    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize(),
        columns = GridCells.Fixed(2),
        state = gridState,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 轮播、继续观看与推荐标题始终作为同一个首项存在：
        // 数据异步到达时不会在列表顶部插入新项，避免 LazyGrid 为保持锚点把轮播滚出视口。
        item(key = "home_header", span = { GridItemSpan(maxLineSpan) }) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (state.banners.isNotEmpty()) {
                    BannerCarousel(
                        banners = state.banners,
                        onClick = { banner -> onOpen(AppRoute.Video(banner.bvid, banner.title, banner.cover)) },
                    )
                } else if (state.loading) {
                    SkeletonBox(
                        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                        shape = CouiShape(26.dp, 3f),
                    )
                }
                if (history.isNotEmpty()) {
                    ContinueWatching(entries = history.take(8), onOpen = onOpen)
                }
                SectionHeader(
                    title = "为你推荐",
                    subtitle = "来自哔哩哔哩首页推荐流",
                    modifier = Modifier.padding(horizontal = 0.dp),
                    action = {
                        if (state.refreshing) {
                            CouiText(
                                text = "更新中…",
                                kind = CouiTextKind.GroupFooter,
                                color = CouiTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    },
                )
            }
        }

        when {
            state.loading -> {
                items(6) { SkeletonVideoCard() }
            }
            state.error != null && state.videos.isEmpty() -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ErrorCard(message = state.error ?: "推荐加载失败", onRetry = { homeVm.refresh() })
                }
            }
            state.videos.isEmpty() -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        icon = com.itoseo.biliglow.ui.components.AppIcons.HomeOutline,
                        title = "暂时没有推荐内容",
                        description = "稍后再试，或点击刷新重新获取推荐。",
                        action = { CouiButton(onClick = { homeVm.refresh() }) { CouiText(text = "重新加载", kind = CouiTextKind.Button) } },
                    )
                }
            }
            else -> {
                if (state.error != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        InlineRetry(message = state.error ?: "更新失败", onRetry = { homeVm.refresh() })
                    }
                }
                itemsIndexed(
                    items = state.videos,
                    key = { _, item -> item.bvid },
                ) { _, video ->
                    VideoGridCard(
                        video = video,
                        onClick = { onOpen(AppRoute.Video(video.bvid, video.title, video.cover)) },
                    )
                }
                if (state.loadingMore) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                            CouiText(
                                text = "正在加载更多推荐…",
                                kind = CouiTextKind.GroupFooter,
                                color = CouiTheme.colorScheme.accent,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (state.loadMoreError != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        InlineRetry(
                            message = state.loadMoreError ?: "加载更多失败",
                            onRetry = { homeVm.retryLoadMore() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineRetry(message: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CouiShape(18.dp, 2f))
            .background(CouiTheme.colorScheme.accent.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CouiText(
            text = message,
            kind = CouiTextKind.GroupFooter,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Start,
            modifier = Modifier.weight(1f),
        )
        CouiButton(onClick = onRetry, style = CouiButtonStyle.Secondary) {
            CouiText(text = "重试", kind = CouiTextKind.Button)
        }
    }
}

@Composable
private fun BannerCarousel(
    banners: List<VideoItem>,
    onClick: (VideoItem) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { banners.size })
    LaunchedEffect(banners.size) {
        if (banners.size <= 1) return@LaunchedEffect
        while (true) {
            delay(5200)
            if (!pagerState.isScrollInProgress) {
                runCatching { pagerState.animateScrollToPage((pagerState.currentPage + 1) % banners.size) }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            pageSpacing = 12.dp,
        ) { page ->
            val video = banners[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CouiShape(26.dp, 3f))
                    .pressScaleClickable { onClick(video) }
                    .background(CouiTheme.colorScheme.container),
            ) {
                BiliImage(
                    url = video.cover,
                    modifier = Modifier.fillMaxSize(),
                    shape = CouiShape(26.dp, 3f),
                    resizeSpec = "@960w.webp",
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.06f),
                                0.55f to Color.Black.copy(alpha = 0.08f),
                                1f to Color.Black.copy(alpha = 0.78f),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(CouiCapsuleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CouiText(
                        text = "热门推荐",
                        kind = CouiTextKind.GroupFooter,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    BasicText(
                        text = video.title,
                        style = androidx.compose.ui.text.TextStyle(
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        text = "${video.owner.name.ifBlank { "哔哩哔哩" }} · ${formatCount(video.stats.view)}播放",
                        style = androidx.compose.ui.text.TextStyle(
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = 12.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (banners.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                banners.indices.forEach { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (selected) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) CouiTheme.colorScheme.accent else CouiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueWatching(
    entries: List<HistoryEntry>,
    onOpen: (AppRoute) -> Unit,
) {
    Column {
        SectionHeader(
            title = "继续观看",
            subtitle = "接着上次的进度播放",
            modifier = Modifier.padding(horizontal = 0.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 0.dp),
        ) {
            items(entries, key = { it.key }) { entry ->
                HistoryMiniCard(
                    entry = entry,
                    onClick = { openHistoryEntry(entry, onOpen) },
                )
            }
        }
    }
}

@Composable
private fun HistoryMiniCard(
    entry: HistoryEntry,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(152.dp)
            .pressScaleClickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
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
                        .fillMaxWidth(entry.progressFraction().coerceAtLeast(0.02f))
                        .height(3.dp)
                        .background(CouiTheme.colorScheme.accent),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 8.dp, end = 6.dp)
                    .clip(CouiCapsuleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                BasicText(
                    text = formatDurationMs(entry.positionMs),
                    style = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 10.sp),
                    maxLines = 1,
                )
            }
        }
        CouiText(
            text = entry.title,
            kind = CouiTextKind.ItemTitle,
            color = CouiTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Start,
        )
    }
}
