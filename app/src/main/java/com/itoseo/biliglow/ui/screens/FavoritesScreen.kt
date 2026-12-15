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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Scaffold
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowApplication
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.data.FavoriteFolder
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcon
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.BiliImage
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.ErrorCard
import com.itoseo.biliglow.ui.components.LoginRequired
import com.itoseo.biliglow.ui.components.SkeletonBox
import com.itoseo.biliglow.ui.components.TopBarIconButton
import com.itoseo.biliglow.ui.components.pressScaleClickable
import kotlinx.coroutines.CancellationException

@Composable
fun FavoritesScreen(
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as BiliGlowApplication).graph.repository
    }
    val session by vm.session.collectAsStateWithLifecycle()
    var folders by remember { mutableStateOf(emptyList<FavoriteFolder>()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(session?.mid, refreshNonce) {
        val mid = session?.mid ?: return@LaunchedEffect
        loading = true
        error = null
        try {
            folders = repository.favoriteFolders(mid)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            error = throwable.message ?: "收藏夹加载失败"
        } finally {
            loading = false
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "我的收藏",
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
                title = "登录后查看收藏",
                description = "收藏夹属于你的哔哩哔哩账号。扫码登录后即可浏览收藏夹中的视频。",
                onLogin = { onOpen(AppRoute.Login) },
                modifier = Modifier.padding(padding),
            )
            loading && folders.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FolderSkeleton()
                    FolderSkeleton()
                    FolderSkeleton()
                    FolderSkeleton()
                }
            }
            error != null && folders.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorCard(
                        message = error ?: "收藏夹加载失败",
                        onRetry = { refreshNonce += 1 },
                    )
                }
            }
            folders.isEmpty() -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = AppIcons.Favorite,
                        title = "还没有收藏夹",
                        description = "在哔哩哔哩中收藏视频后，收藏夹会显示在这里。",
                    )
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (error != null) {
                    item(key = "folder_error") {
                        ErrorCard(message = error ?: "刷新失败", onRetry = { refreshNonce += 1 })
                    }
                }
                items(folders, key = { it.mediaId }) { folder ->
                    FolderRow(
                        folder = folder,
                        onClick = { onOpen(AppRoute.FavoriteFolder(folder.mediaId, folder.title)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderRow(
    folder: FavoriteFolder,
    onClick: () -> Unit,
) {
    val colors = CouiPageDefaults.themeColors()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleClickable(onClick = onClick)
            .clip(CouiShape(20.dp, 2f))
            .background(colors.card)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.width(124.dp).aspectRatio(16f / 9f)) {
            BiliImage(
                url = folder.cover,
                modifier = Modifier.fillMaxSize(),
                shape = CouiShape(16.dp, 2f),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CouiText(
                text = folder.title.ifBlank { "未命名收藏夹" },
                kind = CouiTextKind.ItemTitle,
                color = colors.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Start,
            )
            CouiText(
                text = "${folder.mediaCount} 个视频",
                kind = CouiTextKind.GroupFooter,
                color = colors.summary,
                maxLines = 1,
                textAlign = androidx.compose.ui.text.style.TextAlign.Start,
            )
        }
        AppIcon(
            icon = AppIcons.Next,
            contentDescription = null,
            tint = colors.summary.copy(alpha = 0.65f),
            size = 18.dp,
        )
    }
}

@Composable
private fun FolderSkeleton() {
    val card = CouiPageDefaults.themeColors().card
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CouiShape(20.dp, 2f))
            .background(card)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBox(
            modifier = Modifier.width(124.dp).aspectRatio(16f / 9f),
            shape = CouiShape(16.dp, 2f),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonBox(Modifier.width(130.dp).height(14.dp))
            SkeletonBox(Modifier.width(80.dp).height(10.dp))
        }
    }
}
