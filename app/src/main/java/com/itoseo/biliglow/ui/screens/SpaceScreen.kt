package com.itoseo.biliglow.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Scaffold
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowApplication
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.data.CardInfo
import com.itoseo.biliglow.data.VideoItem
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.Avatar
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.ErrorCard
import com.itoseo.biliglow.ui.components.SkeletonBox
import com.itoseo.biliglow.ui.components.TopBarIconButton
import com.itoseo.biliglow.ui.components.VideoRowCard
import com.itoseo.biliglow.ui.components.formatCount
import com.itoseo.biliglow.ui.components.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun SpaceScreen(
    mid: Long,
    initialName: String,
    initialFace: String,
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as BiliGlowApplication).graph.repository
    }
    val scope = rememberCoroutineScope()
    val session by vm.session.collectAsStateWithLifecycle()
    var card by remember { mutableStateOf<CardInfo?>(null) }
    var videos by remember { mutableStateOf(emptyList<VideoItem>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var loadingMore by remember { mutableStateOf(false) }
    var moreError by remember { mutableStateOf<String?>(null) }
    var hasMore by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(1) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var followed by remember { mutableStateOf(false) }
    var followBusy by remember { mutableStateOf(false) }

    val isSelf = session?.mid == mid
    val showFollow = !isSelf

    LaunchedEffect(mid, refreshNonce) {
        loading = true
        error = null
        moreError = null
        page = 1
        card = runCatching { repository.cardInfo(mid) }.getOrNull()
        try {
            val list = repository.spaceVideos(mid, 1)
            videos = list
            hasMore = list.size >= 30
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            error = throwable.message ?: "空间投稿加载失败"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(mid, session?.mid, refreshNonce) {
        followed = if (session == null || isSelf) {
            false
        } else {
            runCatching { repository.isFollowing(mid) }.getOrDefault(false)
        }
    }

    fun toggleFollow() {
        if (session == null) {
            onOpen(AppRoute.Login)
            return
        }
        if (isSelf || followBusy) return
        val target = !followed
        followed = target
        followBusy = true
        scope.launch {
            try {
                repository.follow(mid, target)
                toast(context, if (target) "已关注" else "已取消关注")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                followed = !target
                toast(context, throwable.message ?: "关注操作失败")
            } finally {
                followBusy = false
            }
        }
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore || moreError != null) return
        val next = page + 1
        loadingMore = true
        moreError = null
        scope.launch {
            try {
                val list = repository.spaceVideos(mid, next)
                val existing = videos.map { it.bvid }.toMutableSet()
                videos = videos + list.filter { existing.add(it.bvid) }
                page = next
                hasMore = list.size >= 30
                loadingMore = false
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                loadingMore = false
                moreError = throwable.message ?: "加载更多失败"
            }
        }
    }

    val displayName = card?.name?.takeIf { it.isNotBlank() } ?: initialName.takeIf { it.isNotBlank() } ?: "个人空间"
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = displayName,
                onBack = onBack,
                actions = {
                    TopBarIconButton(
                        icon = AppIcons.Refresh,
                        contentDescription = "刷新个人空间",
                        onClick = { refreshNonce += 1 },
                    )
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 6.dp,
                bottom = padding.calculateBottomPadding() + 28.dp,
            ),
        ) {
            item(key = "space_header") {
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    SpaceHeader(
                        card = card,
                        fallbackName = initialName,
                        fallbackFace = initialFace,
                        showFollow = showFollow,
                        followed = followed,
                        followBusy = followBusy,
                        onFollow = { toggleFollow() },
                    )
                }
            }
            item(key = "space_title") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CouiText(
                        text = "TA 的投稿",
                        kind = CouiTextKind.ItemTitle,
                        color = CouiTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Start,
                    )
                    if (videos.isNotEmpty()) {
                        CouiText(
                            text = "已加载 ${videos.size} 个",
                            kind = CouiTextKind.GroupFooter,
                            color = CouiTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
            when {
                loading && videos.isEmpty() -> {
                    items(5) { index -> SpaceSkeleton(key = "space_skeleton_$index") }
                }
                error != null && videos.isEmpty() -> {
                    item(key = "space_error") {
                        Box(Modifier.padding(16.dp)) {
                            ErrorCard(message = error ?: "投稿加载失败", onRetry = { refreshNonce += 1 })
                        }
                    }
                }
                videos.isEmpty() -> {
                    item(key = "space_empty") {
                        EmptyState(
                            icon = AppIcons.TvOutline,
                            title = "还没有投稿",
                            description = "这位 UP 主暂时没有公开的视频投稿。",
                        )
                    }
                }
                else -> {
                    if (error != null) {
                        item(key = "space_refresh_error") {
                            Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                ErrorCard(message = error ?: "刷新失败", onRetry = { refreshNonce += 1 })
                            }
                        }
                    }
                    items(videos, key = { it.bvid }) { video ->
                        VideoRowCard(
                            video = video,
                            onClick = { onOpen(AppRoute.Video(video.bvid, video.title, video.cover)) },
                        )
                    }
                    item(key = "space_footer") {
                        SpaceFooter(
                            loadingMore = loadingMore,
                            hasMore = hasMore,
                            moreError = moreError,
                            itemCount = videos.size,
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
}

@Composable
private fun SpaceHeader(
    card: CardInfo?,
    fallbackName: String,
    fallbackFace: String,
    showFollow: Boolean,
    followed: Boolean,
    followBusy: Boolean,
    onFollow: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val cardColor = CouiPageDefaults.themeColors().card
    val name = card?.name?.takeIf { it.isNotBlank() } ?: fallbackName.ifBlank { "未知 UP 主" }
    val face = card?.face?.takeIf { it.isNotBlank() } ?: fallbackFace
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CouiShape(26.dp, 3f))
            .background(
                Brush.linearGradient(
                    listOf(colors.accent.copy(alpha = 0.24f), colors.accent.copy(alpha = 0.07f), cardColor),
                ),
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(url = face, name = name, size = 60.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                CouiText(
                    text = name,
                    kind = CouiTextKind.ItemTitle,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                )
                CouiText(
                    text = card?.sign?.takeIf { it.isNotBlank() } ?: "暂无个性签名",
                    kind = CouiTextKind.ItemSummary,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                )
            }
            if (showFollow) {
                CouiButton(
                    onClick = onFollow,
                    enabled = !followBusy,
                    style = if (followed) CouiButtonStyle.Secondary else CouiButtonStyle.Primary,
                ) {
                    CouiText(
                        text = if (followed) "已关注" else "关注",
                        kind = CouiTextKind.Button,
                        maxLines = 1,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SpaceStat("投稿", card?.archiveCount?.let { formatCount(it) } ?: "—", Modifier.weight(1f))
            SpaceStat("粉丝", card?.fans?.let { formatCount(it) } ?: "—", Modifier.weight(1f))
            SpaceStat("关注", card?.following?.let { formatCount(it) } ?: "—", Modifier.weight(1f))
        }
    }
}

@Composable
private fun SpaceStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(CouiShape(16.dp, 2f))
            .background(CouiTheme.colorScheme.background.copy(alpha = 0.55f))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        CouiText(
            text = value,
            kind = CouiTextKind.ItemTitle,
            color = CouiTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        CouiText(
            text = label,
            kind = CouiTextKind.GroupFooter,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun SpaceFooter(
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
                    modifier = Modifier.fillMaxWidth(),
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
                    text = "正在加载更多投稿…",
                    kind = CouiTextKind.GroupFooter,
                    color = CouiTheme.colorScheme.accent,
                    maxLines = 1,
                )
            }
            !hasMore && itemCount >= 30 -> {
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
private fun SpaceSkeleton(key: String) {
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
            SkeletonBox(Modifier.fillMaxWidth(0.7f).height(14.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.42f).height(10.dp))
        }
    }
}
