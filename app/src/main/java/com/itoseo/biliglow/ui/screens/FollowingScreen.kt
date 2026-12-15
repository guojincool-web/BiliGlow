package com.itoseo.biliglow.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.itoseo.biliglow.data.FollowingUser
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcon
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.Avatar
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.ErrorCard
import com.itoseo.biliglow.ui.components.LoginRequired
import com.itoseo.biliglow.ui.components.SkeletonBox
import com.itoseo.biliglow.ui.components.TopBarIconButton
import com.itoseo.biliglow.ui.components.pressScaleClickable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun FollowingScreen(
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
    var users by remember { mutableStateOf(emptyList<FollowingUser>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var loadingMore by remember { mutableStateOf(false) }
    var moreError by remember { mutableStateOf<String?>(null) }
    var hasMore by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(1) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(session?.mid, refreshNonce) {
        val mid = session?.mid ?: return@LaunchedEffect
        loading = true
        error = null
        moreError = null
        page = 1
        try {
            val (firstPage, end) = repository.following(mid, 1)
            users = firstPage
            hasMore = !end && firstPage.isNotEmpty()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            error = throwable.message ?: "关注列表加载失败"
        } finally {
            loading = false
        }
    }

    fun loadMore() {
        val mid = session?.mid ?: return
        if (loading || loadingMore || !hasMore || moreError != null) return
        val next = page + 1
        loadingMore = true
        moreError = null
        scope.launch {
            try {
                val (newUsers, end) = repository.following(mid, next)
                val existing = users.map { it.mid }.toMutableSet()
                users = users + newUsers.filter { existing.add(it.mid) }
                page = next
                hasMore = !end && newUsers.isNotEmpty()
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
                title = "我的关注",
                onBack = onBack,
                actions = {
                    if (session != null) {
                        TopBarIconButton(
                            icon = AppIcons.Refresh,
                            contentDescription = "刷新关注列表",
                            onClick = { refreshNonce += 1 },
                        )
                    }
                },
            )
        },
    ) { padding ->
        when {
            session == null -> LoginRequired(
                title = "登录后查看关注",
                description = "关注列表属于你的哔哩哔哩账号，请先扫码登录。",
                onLogin = { onOpen(AppRoute.Login) },
                modifier = Modifier.padding(padding),
            )
            loading && users.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    repeat(5) { FollowingSkeleton() }
                }
            }
            error != null && users.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorCard(message = error ?: "关注列表加载失败", onRetry = { refreshNonce += 1 })
                }
            }
            users.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = AppIcons.PersonOutline,
                        title = "还没有关注任何 UP 主",
                        description = "在哔哩哔哩关注喜欢的 UP 主后，会显示在这里。",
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
                item(key = "following_note") {
                    CouiText(
                        text = buildString {
                            append("已加载 ${users.size} 位")
                            session?.following?.let { append(" · 共关注 $it 位") }
                        },
                        kind = CouiTextKind.GroupFooter,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                        maxLines = 1,
                        textAlign = TextAlign.Start,
                    )
                }
                if (error != null) {
                    item(key = "following_refresh_error") {
                        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            ErrorCard(message = error ?: "刷新失败", onRetry = { refreshNonce += 1 })
                        }
                    }
                }
                items(users, key = { it.mid }) { user ->
                    FollowingRow(
                        user = user,
                        onClick = { onOpen(AppRoute.Space(user.mid, user.name, user.face)) },
                    )
                }
                item(key = "following_footer") {
                    FollowingFooter(
                        loadingMore = loadingMore,
                        hasMore = hasMore,
                        moreError = moreError,
                        itemCount = users.size,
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
private fun FollowingRow(
    user: FollowingUser,
    onClick: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleClickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(url = user.face, name = user.name, size = 50.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CouiText(
                    text = user.name.ifBlank { "未知 UP 主" },
                    kind = CouiTextKind.ItemTitle,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (user.official.isNotBlank()) {
                    CouiText(
                        text = user.official,
                        kind = CouiTextKind.GroupFooter,
                        color = colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            CouiText(
                text = user.sign.ifBlank { "这个人很神秘，什么都没有写。" },
                kind = CouiTextKind.ItemSummary,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
        }
        AppIcon(
            icon = AppIcons.Next,
            contentDescription = null,
            tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
            size = 18.dp,
        )
    }
}

@Composable
private fun FollowingFooter(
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
                    text = "正在加载更多 UP 主…",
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
private fun FollowingSkeleton() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBox(modifier = Modifier.size(50.dp), shape = CircleShape)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            SkeletonBox(Modifier.width(120.dp).height(14.dp))
            SkeletonBox(Modifier.fillMaxWidth().height(12.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.6f).height(12.dp))
        }
    }
}
