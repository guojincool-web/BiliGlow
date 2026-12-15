package com.itoseo.biliglow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.PopularViewModel
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcon
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.ErrorCard
import com.itoseo.biliglow.ui.components.SkeletonBox
import com.itoseo.biliglow.ui.components.VideoRowCard

private data class RankingCategory(val id: Int, val name: String)

private val rankingCategories = listOf(
    RankingCategory(0, "全站"),
    RankingCategory(1, "动画"),
    RankingCategory(3, "音乐"),
    RankingCategory(129, "舞蹈"),
    RankingCategory(4, "游戏"),
    RankingCategory(36, "知识"),
    RankingCategory(188, "科技"),
    RankingCategory(234, "运动"),
    RankingCategory(223, "汽车"),
    RankingCategory(160, "生活"),
    RankingCategory(211, "美食"),
    RankingCategory(217, "动物圈"),
    RankingCategory(119, "鬼畜"),
    RankingCategory(155, "时尚"),
    RankingCategory(5, "娱乐"),
    RankingCategory(181, "影视"),
    RankingCategory(23, "电影"),
    RankingCategory(11, "电视剧"),
    RankingCategory(177, "纪录片"),
)

@Composable
fun PopularScreen(
    popularVm: PopularViewModel,
    contentPadding: PaddingValues,
    onOpen: (AppRoute) -> Unit,
) {
    val state by popularVm.state.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 6.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "segment") {
            SegmentedControl(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                labels = listOf("热门榜", "排行榜"),
                selectedIndex = state.segment,
                onSelected = { popularVm.selectSegment(it) },
            )
        }

        if (state.segment == 0) {
            when {
                state.popularLoading -> {
                    items(5) { PopularSkeletonRow() }
                }
                state.popularError != null && state.popular.isEmpty() -> {
                    item(key = "popular_error") {
                        Box(Modifier.padding(16.dp)) {
                            ErrorCard(
                                message = state.popularError ?: "热门加载失败",
                                onRetry = { popularVm.retryPopular() },
                            )
                        }
                    }
                }
                state.popular.isEmpty() -> {
                    item(key = "popular_empty") {
                        EmptyState(
                            icon = AppIcons.Hot,
                            title = "暂无热门视频",
                            description = "稍后再试，或点击右上角刷新。",
                        )
                    }
                }
                else -> {
                    itemsIndexed(
                        items = state.popular,
                        key = { _, item -> "popular_" + item.bvid },
                    ) { index, video ->
                        VideoRowCard(
                            video = video,
                            rank = index + 1,
                            onClick = { onOpen(AppRoute.Video(video.bvid, video.title, video.cover)) },
                        )
                    }
                    item(key = "popular_footer") {
                        PopularFooter(
                            loadingMore = state.popularLoadingMore,
                            end = state.popularEnd,
                            error = state.popularError,
                            count = state.popular.size,
                            onLoadMore = {
                                if (state.popularError != null) popularVm.retryPopular()
                                else popularVm.loadMorePopular()
                            },
                            onRetry = { popularVm.retryPopular() },
                        )
                    }
                }
            }
        } else {
            item(key = "rank_category") {
                RankingCategoryBar(
                    selectedId = state.categoryId,
                    count = state.ranking.size,
                    onSelect = { popularVm.selectRankingCategory(it) },
                )
            }
            when {
                state.rankingLoading -> {
                    items(5) { PopularSkeletonRow() }
                }
                state.rankingError != null -> {
                    item(key = "ranking_error") {
                        Box(Modifier.padding(16.dp)) {
                            ErrorCard(
                                message = state.rankingError ?: "排行榜加载失败",
                                onRetry = { popularVm.refresh() },
                            )
                        }
                    }
                }
                state.ranking.isEmpty() -> {
                    item(key = "ranking_empty") {
                        EmptyState(
                            icon = AppIcons.Hot,
                            title = "该分类暂无排行",
                            description = "换一个分类，或稍后再来看。",
                        )
                    }
                }
                else -> {
                    itemsIndexed(
                        items = state.ranking,
                        key = { _, item -> "rank_" + item.bvid },
                    ) { index, video ->
                        VideoRowCard(
                            video = video,
                            rank = index + 1,
                            onClick = { onOpen(AppRoute.Video(video.bvid, video.title, video.cover)) },
                        )
                    }
                    item(key = "ranking_tail") {
                        Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                            CouiText(
                                text = "排行榜共 ${state.ranking.size} 条",
                                kind = CouiTextKind.GroupFooter,
                                color = CouiTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingCategoryBar(
    selectedId: Int,
    count: Int,
    onSelect: (Int) -> Unit,
) {
    val selected = rankingCategories.firstOrNull { it.id == selectedId } ?: rankingCategories.first()
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CouiText(
            text = "分区",
            kind = CouiTextKind.ItemTitle,
            color = CouiTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Box {
            CouiButton(
                onClick = { expanded = true },
                style = CouiButtonStyle.Secondary,
            ) {
                CouiText(text = selected.name, kind = CouiTextKind.Button, maxLines = 1)
                AppIcon(
                    icon = AppIcons.Next,
                    contentDescription = null,
                    size = 16.dp,
                )
            }
            Menu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                items = rankingCategories.map { category ->
                    CouiMenuItem(
                        value = category.id,
                        text = category.name,
                        selected = category.id == selectedId,
                    )
                },
                onItemClick = { item ->
                    expanded = false
                    onSelect(item.value)
                },
                offset = DpOffset(0.dp, 4.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        if (count > 0) {
            CouiText(
                text = "$count 条",
                kind = CouiTextKind.GroupFooter,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PopularFooter(
    loadingMore: Boolean,
    end: Boolean,
    error: String?,
    count: Int,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    LaunchedEffect(count, end, error) {
        if (!loadingMore && !end && error == null) onLoadMore()
    }
    Box(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            error != null -> {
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
                        text = error,
                        kind = CouiTextKind.GroupFooter,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        modifier = Modifier.weight(1f),
                    )
                    CouiButton(onClick = onRetry) {
                        CouiText(text = "重试", kind = CouiTextKind.Button)
                    }
                }
            }
            end -> {
                CouiText(
                    text = "没有更多了",
                    kind = CouiTextKind.GroupFooter,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            else -> {
                CouiText(
                    text = if (loadingMore) "正在加载更多热门…" else "继续上滑加载更多",
                    kind = CouiTextKind.GroupFooter,
                    color = if (loadingMore) CouiTheme.colorScheme.accent else CouiTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PopularSkeletonRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBox(
            modifier = Modifier.width(148.dp).aspectRatio(16f / 9f),
            shape = CouiShape(18.dp, 2f),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            SkeletonBox(Modifier.fillMaxWidth().height(14.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.72f).height(14.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.45f).height(10.dp))
        }
    }
}
