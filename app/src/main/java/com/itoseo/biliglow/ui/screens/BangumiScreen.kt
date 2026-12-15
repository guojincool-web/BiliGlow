package com.itoseo.biliglow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import com.itoseo.biliglow.BangumiViewModel
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcon
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.BangumiPosterCard
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.ErrorCard
import com.itoseo.biliglow.ui.components.SkeletonBox

private data class SeasonTypeOption(val id: Int, val name: String)

private val seasonTypes = listOf(
    SeasonTypeOption(1, "番剧"),
    SeasonTypeOption(4, "国创"),
    SeasonTypeOption(2, "电影"),
    SeasonTypeOption(5, "电视剧"),
    SeasonTypeOption(3, "纪录片"),
    SeasonTypeOption(7, "综艺"),
)

private val sortOptions = listOf(
    2 to "最热",
    3 to "评分",
    1 to "最新",
)

@Composable
fun BangumiScreen(
    bangumiVm: BangumiViewModel,
    contentPadding: PaddingValues,
    onOpen: (AppRoute) -> Unit,
) {
    val state by bangumiVm.state.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 12 && lastVisible >= info.totalItemsCount - 4
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && state.error == null) bangumiVm.loadMore()
    }

    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize(),
        columns = GridCells.Fixed(3),
        state = gridState,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 4.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
            BangumiFilters(
                seasonType = state.seasonType,
                sort = state.sort,
                total = state.total,
                onSeasonType = { bangumiVm.selectSeasonType(it) },
                onSort = { bangumiVm.selectSort(it) },
            )
        }

        when {
            state.loading -> {
                items(9) { SkeletonPoster() }
            }
            state.error != null && state.items.isEmpty() -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ErrorCard(message = state.error ?: "番剧加载失败", onRetry = { bangumiVm.retry() })
                }
            }
            state.items.isEmpty() -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        icon = AppIcons.TvOutline,
                        title = "暂无番剧",
                        description = "换一个分类或排序，或稍后再来看。",
                    )
                }
            }
            else -> {
                itemsIndexed(
                    items = state.items,
                    key = { _, item -> "bangumi_" + item.seasonId },
                ) { index, item ->
                    BangumiPosterCard(
                        item = item,
                        rank = index + 1,
                        onClick = { onOpen(AppRoute.Bangumi(item.seasonId, item.title, item.cover)) },
                    )
                }
                if (state.loading || state.loadingMore) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CouiText(
                                text = "正在加载更多番剧…",
                                kind = CouiTextKind.GroupFooter,
                                color = CouiTheme.colorScheme.accent,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (state.error != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        BangumiErrorFooter(
                            message = state.error ?: "加载失败",
                            onRetry = { bangumiVm.retry() },
                        )
                    }
                }
                if (state.end) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CouiText(
                                text = "已经到底了",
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
private fun BangumiFilters(
    seasonType: Int,
    sort: Int,
    total: Int,
    onSeasonType: (Int) -> Unit,
    onSort: (Int) -> Unit,
) {
    val currentType = seasonTypes.firstOrNull { it.id == seasonType } ?: seasonTypes.first()
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CouiText(
                text = "番剧索引",
                kind = CouiTextKind.ItemTitle,
                color = CouiTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Box {
                CouiButton(onClick = { expanded = true }, style = CouiButtonStyle.Secondary) {
                    CouiText(text = currentType.name, kind = CouiTextKind.Button, maxLines = 1)
                    AppIcon(icon = AppIcons.Next, contentDescription = null, size = 16.dp)
                }
                Menu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    items = seasonTypes.map { type ->
                        CouiMenuItem(
                            value = type.id,
                            text = type.name,
                            selected = type.id == seasonType,
                        )
                    },
                    onItemClick = { item ->
                        expanded = false
                        onSeasonType(item.value)
                    },
                    offset = DpOffset(0.dp, 4.dp),
                )
            }
            Box(Modifier.weight(1f))
            if (total > 0) {
                CouiText(
                    text = "共 $total 部",
                    kind = CouiTextKind.GroupFooter,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        SegmentedControl(
            modifier = Modifier.fillMaxWidth(),
            labels = sortOptions.map { it.second },
            selectedIndex = sortOptions.indexOfFirst { it.first == sort }.coerceAtLeast(0),
            onSelected = { index ->
                sortOptions.getOrNull(index)?.let { onSort(it.first) }
            },
        )
    }
}

@Composable
private fun SkeletonPoster() {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SkeletonBox(
            modifier = Modifier.fillMaxWidth().aspectRatio(0.74f),
            shape = CouiShape(18.dp, 2f),
        )
        SkeletonBox(Modifier.fillMaxWidth().height(12.dp))
        SkeletonBox(Modifier.fillMaxWidth(0.66f).height(10.dp))
    }
}

@Composable
private fun BangumiErrorFooter(message: String, onRetry: () -> Unit) {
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
            modifier = Modifier.weight(1f),
        )
        CouiButton(onClick = onRetry) {
            CouiText(text = "重试", kind = CouiTextKind.Button)
        }
    }
}
