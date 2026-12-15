package com.itoseo.biliglow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.layout.Scaffold
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowApplication
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.data.BangumiDetail
import com.itoseo.biliglow.data.BangumiEpisode
import com.itoseo.biliglow.data.HistoryEntry
import com.itoseo.biliglow.data.htmlText
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcon
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.BiliImage
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.ErrorCard
import com.itoseo.biliglow.ui.components.GlassCard
import com.itoseo.biliglow.ui.components.LocalReduceVisualEffects
import com.itoseo.biliglow.ui.components.PrimaryButton
import com.itoseo.biliglow.ui.components.SkeletonBox
import com.itoseo.biliglow.ui.components.TopBarIconButton
import com.itoseo.biliglow.ui.components.formatCount
import com.itoseo.biliglow.ui.components.formatDurationMs
import com.itoseo.biliglow.ui.components.shareText
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BangumiDetailScreen(
    seasonId: Long,
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as BiliGlowApplication).graph.repository
    }
    val history by vm.history.collectAsStateWithLifecycle()
    val reduceEffects = LocalReduceVisualEffects.current
    var detail by remember { mutableStateOf<BangumiDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var descExpanded by rememberSaveable { mutableStateOf(false) }
    var episodesExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(seasonId, reloadNonce) {
        loading = true
        error = null
        try {
            detail = repository.bangumiDetail(seasonId)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            if (detail == null) error = throwable.message ?: "番剧加载失败"
        } finally {
            loading = false
        }
    }

    val resume: HistoryEntry? = history.firstOrNull { entry ->
        entry.seasonId == seasonId &&
            entry.epId > 0L &&
            entry.positionMs > 5_000L &&
            entry.durationMs > 10_000L &&
            entry.positionMs < entry.durationMs - 3_000L
    }

    fun shareCurrent() {
        val d = detail ?: return
        context.shareText(
            text = "【${d.title}】 https://www.bilibili.com/bangumi/play/ss${d.seasonId}",
            title = "分享番剧",
        )
    }

    fun playEpisode(episode: BangumiEpisode, positionMs: Long = 0L) {
        val d = detail ?: return
        onOpen(
            AppRoute.BangumiPlayer(
                seasonId = d.seasonId,
                epId = episode.epId,
                cid = episode.cid,
                title = d.title,
                cover = d.cover,
                startPositionMs = positionMs,
            ),
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "番剧详情",
                onBack = onBack,
                actions = {
                    if (detail != null) {
                        TopBarIconButton(
                            icon = AppIcons.Share,
                            contentDescription = "分享番剧",
                            onClick = { shareCurrent() },
                        )
                    }
                },
            )
        },
    ) { padding ->
        when {
            loading && detail == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SkeletonBox(
                        modifier = Modifier.fillMaxWidth().height(220.dp),
                        shape = CouiShape(24.dp, 3f),
                    )
                    SkeletonBox(Modifier.fillMaxWidth().height(20.dp))
                    SkeletonBox(Modifier.fillMaxWidth(0.7f).height(16.dp))
                    SkeletonBox(Modifier.fillMaxWidth().height(44.dp), shape = CouiCapsuleShape)
                    SkeletonBox(Modifier.fillMaxWidth().height(120.dp), shape = CouiShape(20.dp, 2f))
                }
            }
            error != null && detail == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorCard(message = error ?: "番剧加载失败", onRetry = { reloadNonce += 1 })
                }
            }
            detail == null -> Unit
            else -> {
                val d = detail!!
                val episodes = d.episodes
                val resumeEpisode = resume?.let { entry -> episodes.firstOrNull { it.epId == entry.epId } }
                val ctaTarget = resumeEpisode ?: episodes.firstOrNull()
                val ctaText = when {
                    ctaTarget == null -> "暂无可播放剧集"
                    resumeEpisode != null -> "继续播放 · ${episodeLabel(resumeEpisode)} · ${formatDurationMs(resume?.positionMs ?: 0L)}"
                    else -> "开始播放 · ${episodeLabel(ctaTarget)}"
                }
                val visibleEpisodes = if (episodesExpanded) episodes else episodes.take(24)

                LazyColumn(
                    modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding() + 6.dp,
                        bottom = padding.calculateBottomPadding() + 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    item(key = "bangumi_hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(224.dp)
                                .clip(CouiShape(24.dp, 3f)),
                        ) {
                            BiliImage(
                                url = d.cover,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (reduceEffects) Modifier else Modifier.blur(22.dp)),
                                shape = CouiShape(24.dp, 3f),
                                resizeSpec = "@480w.webp",
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                                            listOf(Color.Black.copy(alpha = 0.58f), Color.Black.copy(alpha = 0.32f)),
                                        ),
                                    ),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                BiliImage(
                                    url = d.cover,
                                    modifier = Modifier.width(118.dp).aspectRatio(0.72f),
                                    shape = CouiShape(16.dp, 2f),
                                    resizeSpec = "@400w.webp",
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    CouiText(
                                        text = d.title,
                                        kind = CouiTextKind.TopBar,
                                        color = Color.White,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Start,
                                    )
                                    if (d.ratingScore > 0.0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            AppIcon(
                                                icon = AppIcons.Star,
                                                contentDescription = null,
                                                tint = Color(0xFFFFD166),
                                                size = 17.dp,
                                            )
                                            CouiText(
                                                text = String.format(java.util.Locale.US, "%.1f", d.ratingScore),
                                                kind = CouiTextKind.ItemTitle,
                                                color = Color(0xFFFFD166),
                                                maxLines = 1,
                                            )
                                            if (d.ratingCount > 0) {
                                                CouiText(
                                                    text = "· ${formatCount(d.ratingCount.toLong())}人评分",
                                                    kind = CouiTextKind.GroupFooter,
                                                    color = Color.White.copy(alpha = 0.78f),
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                    CouiText(
                                        text = d.subtitle.ifBlank {
                                            if (d.statView > 0) "${formatCount(d.statView)}播放" else "哔哩哔哩番剧"
                                        },
                                        kind = CouiTextKind.GroupFooter,
                                        color = Color.White.copy(alpha = 0.82f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Start,
                                    )
                                    if (d.seasonTitle.isNotBlank() && d.seasonTitle != d.title) {
                                        CouiText(
                                            text = d.seasonTitle,
                                            kind = CouiTextKind.GroupFooter,
                                            color = Color.White.copy(alpha = 0.7f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Start,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bangumi_cta") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PrimaryButton(
                                text = ctaText,
                                onClick = {
                                    if (ctaTarget != null) {
                                        playEpisode(
                                            ctaTarget,
                                            if (resumeEpisode != null) resume?.positionMs ?: 0L else 0L,
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = ctaTarget != null,
                                icon = AppIcons.Play,
                            )
                            if (resumeEpisode != null) {
                                CouiText(
                                    text = "上次看到 ${episodeLabel(resumeEpisode)} ${formatDurationMs(resume?.positionMs ?: 0L)}，点击下方选集可从任意一话重新开始。",
                                    kind = CouiTextKind.GroupFooter,
                                    color = CouiTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    textAlign = TextAlign.Start,
                                )
                            }
                        }
                    }

                    item(key = "bangumi_intro") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            CouiText(
                                text = "剧情简介",
                                kind = CouiTextKind.ItemTitle,
                                color = CouiTheme.colorScheme.onSurface,
                                maxLines = 1,
                                textAlign = TextAlign.Start,
                            )
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = CouiShape(20.dp, 2f),
                                contentPadding = PaddingValues(14.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val desc = htmlText(d.evaluate).ifBlank { "这部番剧还没有简介。" }
                                    val shouldCollapse = desc.length > 150
                                    CouiText(
                                        text = desc,
                                        kind = CouiTextKind.ItemSummary,
                                        color = CouiTheme.colorScheme.onSurface,
                                        maxLines = if (descExpanded || !shouldCollapse) Int.MAX_VALUE else 5,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Start,
                                    )
                                    if (shouldCollapse) {
                                        Row(
                                            modifier = Modifier
                                                .clip(CouiCapsuleShape)
                                                .clickable { descExpanded = !descExpanded }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                        ) {
                                            CouiText(
                                                text = if (descExpanded) "收起" else "展开全部",
                                                kind = CouiTextKind.GroupFooter,
                                                color = CouiTheme.colorScheme.accent,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bangumi_episodes") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CouiText(
                                    text = "选集",
                                    kind = CouiTextKind.ItemTitle,
                                    color = CouiTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f),
                                )
                                if (episodes.isNotEmpty()) {
                                    CouiText(
                                        text = "共 ${episodes.size} 话",
                                        kind = CouiTextKind.GroupFooter,
                                        color = CouiTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (episodes.isEmpty()) {
                                EmptyState(
                                    icon = AppIcons.TvOutline,
                                    title = "暂无可播放剧集",
                                    description = "这部番剧可能尚未开播，或播放列表暂时不可用。",
                                )
                            } else {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    visibleEpisodes.forEach { episode ->
                                        val isResume = resumeEpisode?.epId == episode.epId
                                        CouiButton(
                                            onClick = { playEpisode(episode) },
                                            style = if (isResume) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
                                        ) {
                                            CouiText(
                                                text = episodeLabel(episode),
                                                kind = CouiTextKind.Button,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                if (episodes.size > 24) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CouiCapsuleShape)
                                            .clickable { episodesExpanded = !episodesExpanded }
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        CouiText(
                                            text = if (episodesExpanded) "收起剧集" else "展开全部 ${episodes.size} 话",
                                            kind = CouiTextKind.GroupFooter,
                                            color = CouiTheme.colorScheme.accent,
                                            maxLines = 1,
                                        )
                                        AppIcon(
                                            icon = AppIcons.Next,
                                            contentDescription = null,
                                            tint = CouiTheme.colorScheme.accent,
                                            size = 14.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bangumi_spacer") {
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

private fun episodeLabel(episode: BangumiEpisode): String {
    val title = episode.title.trim()
    return when {
        title.toIntOrNull() != null -> "第${title}话"
        title.startsWith("SP", ignoreCase = true) -> title
        else -> title.ifBlank { "正片" }
    }
}
