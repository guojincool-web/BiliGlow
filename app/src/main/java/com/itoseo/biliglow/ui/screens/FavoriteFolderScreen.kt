package com.itoseo.biliglow.ui.screens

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.layout.Scaffold
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowApplication
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.data.VideoItem
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.ErrorCard
import com.itoseo.biliglow.ui.components.LoginRequired
import com.itoseo.biliglow.ui.components.SkeletonBox
import com.itoseo.biliglow.ui.components.TopBarIconButton
import com.itoseo.biliglow.ui.components.VideoRowCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun FavoriteFolderScreen(
    mediaId: Long,
    title: String,
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as BiliGlowApplication).graph.repository
    }
    val session by vm.session.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf(emptyList<VideoItem>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var loadingMore by remember { mutableStateOf(false) }
    var moreError by remember { mutableStateOf<String?>(null) }
    var hasMore by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(1) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(mediaId, refreshNonce) {
        loading = true
        error = null
        moreError = null
        page = 1
        try {
            val (firstPage, more) = repository.favoriteMedia(mediaId, 1)
            items = firstPage
            hasMore = more
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            error = throwable.message ?: "收藏夹加载失败"
        } finally {
            loading = false
        }
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore || moreError != null) return
        val next = page + 1
        loadingMore = true
        moreError = null
        scope.launch {
            try {
                val (newItems, more) = repository.favoriteMedia(mediaId, next)
                val existing = items.map { it.bvid }.toMutableSet()
                items = items + newItems.filter { existing.add(it.bvid) }
                page = next
                hasMore = more && newItems.isNotEmpty()
                loadingMore = false
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                loadingMore = false
                moreError = throwable.message ?: "加载更多失败"
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = title.ifBlank { "收藏夹" },
                onBack = onBack,
                actions = {
                    if (session != null) {
                        TopBarIconButton(
                            icon = AppIcons.Refresh,
                            contentDescription = "刷新收藏夹",
                            onClick = { refreshNonce += 1 },
                        )
                    }
                },
            )
        },
    ) { padding ->
        when {
            session == null -> LoginRequired(
                title = "登录后查看收藏夹",
                description = "收藏夹中的视频属于你的哔哩哔哩账号，请先扫码登录。",
                onLogin = { onOpen(AppRoute.Login) },
                modifier = Modifier.padding(padding),
            )
            loading && items.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    repeat(5) { FolderMediaSkeleton() }
                }
            }
            error != null && items.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorCard(message = error ?: "收藏夹加载失败", onRetry = { refreshNonce += 1 })
                }
            }
            items.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = AppIcons.Favorite,
                        title = "收藏夹是空的",
                        description = "这个收藏夹里还没有视频。",
                    )
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding() + 6.dp,
                    bottom = padding.calculateBottomPadding() + 28.dp,
                ),
            ) {
                item(key = "folder_note") {
                    CouiText(
                        text = "已加载 ${items.size} 个视频" + if (hasMore) " · 继续下滑加载更多" else " · 已全部加载",
                        kind = CouiTextKind.GroupFooter,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                        maxLines = 2,
                        textAlign = TextAlign.Start,
                    )
                }
                if (error != null) {
                    item(key = "folder_refresh_error") {
                        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            ErrorCard(message = error ?: "刷新失败", onRetry = { refreshNonce += 1 })
                        }
                    }
                }
                items(items, key = { it.bvid }) { video ->
                    VideoRowCard(
                        video = video,
                        onClick = { onOpen(AppRoute.Video(video.bvid, video.title, video.cover)) },
                    )
                }
                item(key = "folder_footer") {
                    FavoriteFooter(
                        loadingMore = loadingMore,
                        hasMore = hasMore,
                        moreError = moreError,
                        itemCount = items.size,
                        page = page,
                        onLoadMore = { loadMore() },
                        onRetry = {
                            moreError = null
                            loadMore()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteFooter(
    loadingMore: Boolean,
    hasMore: Boolean,
    moreError: String?,
    itemCount: Int,
    page: Int,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    LaunchedEffect(itemCount, page, hasMore, moreError) {
        if (hasMore && !loadingMore && moreError == null) onLoadMore()
    }
    Box(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            moreError != null -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CouiText(
                        text = moreError,
                        kind = CouiTextKind.GroupFooter,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Start,
                    )
                    CouiButton(onClick = onRetry) {
                        CouiText(text = "重试", kind = CouiTextKind.Button)
                    }
                }
            }
            loadingMore -> {
                CouiText(
                    text = "正在加载更多视频…",
                    kind = CouiTextKind.GroupFooter,
                    color = CouiTheme.colorScheme.accent,
                    maxLines = 1,
                )
            }
            !hasMore -> {
                CouiText(
                    text = "没有更多了",
                    kind = CouiTextKind.GroupFooter,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun FolderMediaSkeleton() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBox(
            modifier = Modifier.width(148.dp).aspectRatio(16f / 9f),
            shape = CouiShape(18.dp, 2f),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            SkeletonBox(Modifier.fillMaxWidth().height(14.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.72f).height(14.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.42f).height(10.dp))
        }
    }
}
