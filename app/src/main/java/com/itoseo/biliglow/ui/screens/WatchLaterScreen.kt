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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.itoseo.biliglow.ui.components.IconBubble
import com.itoseo.biliglow.ui.components.LoginRequired
import com.itoseo.biliglow.ui.components.SkeletonBox
import com.itoseo.biliglow.ui.components.TopBarIconButton
import com.itoseo.biliglow.ui.components.VideoRowCard
import com.itoseo.biliglow.ui.components.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun WatchLaterScreen(
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as BiliGlowApplication).graph.repository
    }
    val session by vm.session.collectAsStateWithLifecycle()
    var items by remember { mutableStateOf(emptyList<VideoItem>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var removing by remember { mutableStateOf(emptySet<Long>()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(session?.mid, refreshNonce) {
        if (session == null) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        error = null
        try {
            items = repository.watchLater(1)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            error = throwable.message ?: "稍后再看加载失败"
        } finally {
            loading = false
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "稍后再看",
                onBack = onBack,
                actions = {
                    if (session != null) {
                        TopBarIconButton(
                            icon = AppIcons.Refresh,
                            contentDescription = "刷新稍后再看",
                            onClick = { refreshNonce += 1 },
                        )
                    }
                },
            )
        },
    ) { padding ->
        when {
            session == null -> LoginRequired(
                title = "登录后查看稍后再看",
                description = "稍后再看与你的哔哩哔哩账号同步，请先扫码登录。",
                onLogin = { onOpen(AppRoute.Login) },
                modifier = Modifier.padding(padding),
            )
            loading && items.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    repeat(5) { WatchLaterSkeleton() }
                }
            }
            error != null && items.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorCard(message = error ?: "稍后再看加载失败", onRetry = { refreshNonce += 1 })
                }
            }
            items.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = AppIcons.Clock,
                        title = "稍后再看是空的",
                        description = "在哔哩哔哩中把视频加入稍后再看后，会显示在这里。",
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
                item(key = "watchlater_note") {
                    CouiText(
                        text = "来自哔哩哔哩账号的稍后再看 · 共 ${items.size} 个视频",
                        kind = CouiTextKind.GroupFooter,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                        maxLines = 2,
                        textAlign = TextAlign.Start,
                    )
                }
                if (error != null) {
                    item(key = "watchlater_error") {
                        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            ErrorCard(message = error ?: "刷新失败", onRetry = { refreshNonce += 1 })
                        }
                    }
                }
                items(items, key = { it.bvid }) { video ->
                    VideoRowCard(
                        video = video,
                        onClick = { onOpen(AppRoute.Video(video.bvid, video.title, video.cover)) },
                        trailing = {
                            IconBubble(
                                icon = AppIcons.Delete,
                                contentDescription = "从稍后再看移除",
                                onClick = {
                                    if (video.aid !in removing) {
                                        removing = removing + video.aid
                                        scope.launch {
                                            try {
                                                repository.removeWatchLater(video.aid)
                                                items = items.filterNot { it.bvid == video.bvid }
                                                toast(context, "已从稍后再看移除")
                                            } catch (cancel: CancellationException) {
                                                throw cancel
                                            } catch (throwable: Throwable) {
                                                toast(context, throwable.message ?: "移除稍后再看失败")
                                            } finally {
                                                removing = removing - video.aid
                                            }
                                        }
                                    }
                                },
                                enabled = video.aid !in removing,
                                size = 32.dp,
                                iconSize = 16.dp,
                                tint = CouiTheme.colorScheme.onSurfaceVariant,
                                background = Color.Transparent,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchLaterSkeleton() {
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
