package com.itoseo.biliglow.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonColors
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.icon.Icon
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.progressbar.ProgressBar as CouiProgressBar
import com.itos.coui.slider.Slider as CouiSlider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowApplication
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.data.BangumiDetail
import com.itoseo.biliglow.data.BangumiEpisode
import com.itoseo.biliglow.data.DanmakuItem
import com.itoseo.biliglow.data.HistoryEntry
import com.itoseo.biliglow.data.PageInfo
import com.itoseo.biliglow.data.PlaySource
import com.itoseo.biliglow.data.PlaybackMedia
import com.itoseo.biliglow.data.VideoDetail
import com.itoseo.biliglow.data.qualityLabel
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.IconBubble
import com.itoseo.biliglow.ui.components.findActivity
import com.itoseo.biliglow.ui.components.formatDurationMs
import com.itoseo.biliglow.ui.components.openUrl
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.roundToInt

private val playerSpeeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

private enum class PlayerGestureMode { BRIGHTNESS, VOLUME, SEEK }

private enum class PlayerHudKind { SEEK, BRIGHTNESS, VOLUME }

private data class PlayerHud(
    val kind: PlayerHudKind,
    val title: String,
    val detail: String? = null,
    val progress: Float? = null,
)

private class PlayerGestureSession {
    var startPositionMs: Long = 0L
    var seekTargetMs: Long = 0L
    var startBrightness: Float = 0.5f
    var startVolume: Float = 0.5f
}

@Composable
fun PlayerScreen(
    vm: BiliGlowViewModel,
    bvid: String?,
    epId: Long?,
    seasonId: Long?,
    cid: Long,
    title: String,
    cover: String,
    ownerName: String,
    startPositionMs: Long,
    onBack: () -> Unit,
    startFullscreen: Boolean = false,
) {
    val context = LocalContext.current
    val graph = remember(context) { (context.applicationContext as BiliGlowApplication).graph }
    val repository = graph.repository
    val api = graph.api
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isBangumi = epId != null && seasonId != null
    val darkTheme = CouiTheme.isDark
    val darkThemeState = rememberUpdatedState(darkTheme)
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(AudioManager::class.java) }
    val originalBrightness = remember { activity?.window?.attributes?.screenBrightness ?: -1f }

    var currentCid by remember { mutableLongStateOf(cid) }
    var currentEpId by remember { mutableStateOf(epId) }
    var pendingSeekMs by remember { mutableLongStateOf(startPositionMs.coerceAtLeast(0L)) }
    var pendingPlayWhenReady by remember { mutableStateOf<Boolean?>(null) }
    var playbackSpeed by rememberSaveable { mutableFloatStateOf(graph.prefs.playbackSpeed) }

    var videoDetail by remember { mutableStateOf<VideoDetail?>(null) }
    var bangumiDetail by remember { mutableStateOf<BangumiDetail?>(null) }
    var playSource by remember { mutableStateOf<PlaySource?>(null) }
    var playLoading by remember { mutableStateOf(true) }
    var playError by remember { mutableStateOf<String?>(null) }
    var selectedQualityId by remember { mutableIntStateOf(0) }
    var loadNonce by remember { mutableIntStateOf(0) }

    var isPlaying by remember { mutableStateOf(false) }
    var playbackState by remember { mutableIntStateOf(Player.STATE_IDLE) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedMs by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsTick by remember { mutableIntStateOf(0) }
    var qualityMenuOpen by remember { mutableStateOf(false) }
    var speedMenuOpen by remember { mutableStateOf(false) }
    var playlistOpen by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf(startFullscreen) }
    var danmakuOn by remember { mutableStateOf(settings.danmakuEnabled) }
    var danmakuItems by remember { mutableStateOf(emptyList<DanmakuItem>()) }
    var hud by remember { mutableStateOf<PlayerHud?>(null) }
    var hudSerial by remember { mutableIntStateOf(0) }
    val gestureSession = remember { PlayerGestureSession() }

    val player = remember {
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .build()
            .apply {
                setHandleAudioBecomingNoisy(true)
            }
    }

    LaunchedEffect(bvid) {
        if (bvid != null) {
            videoDetail = runCatching { repository.videoDetail(bvid) }.getOrNull()
        }
    }
    LaunchedEffect(seasonId) {
        if (seasonId != null) {
            bangumiDetail = runCatching { repository.bangumiDetail(seasonId) }.getOrNull()
        }
    }

    val pages = videoDetail?.pages.orEmpty()
    val episodes = bangumiDetail?.episodes.orEmpty()
    val currentPage: PageInfo? = pages.firstOrNull { it.cid == currentCid }
    val currentEpisode: BangumiEpisode? = episodes.firstOrNull { it.epId == currentEpId }
    val currentEpisodeIndex = episodes.indexOfFirst { it.epId == currentEpId }
    val hasPlaylist = if (isBangumi) episodes.size > 1 else pages.size > 1

    val nextPage: PageInfo? = if (!isBangumi) {
        val index = pages.indexOfFirst { it.cid == currentCid }
        if (index >= 0 && index + 1 < pages.size) pages[index + 1] else null
    } else {
        null
    }
    val nextEpisode: BangumiEpisode? = if (isBangumi) {
        if (currentEpisodeIndex >= 0 && currentEpisodeIndex + 1 < episodes.size) episodes[currentEpisodeIndex + 1] else null
    } else {
        null
    }

    val seasonTitle = bangumiDetail?.title ?: title
    val episodeLabel = currentEpisode?.let { bangumiEpisodeLabel(it) }.orEmpty()
    val displayTitle = when {
        isBangumi -> listOfNotNull(
            seasonTitle.takeIf { it.isNotBlank() },
            episodeLabel.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { title.ifBlank { "正在播放" } }
        else -> listOfNotNull(
            (videoDetail?.title ?: title).takeIf { it.isNotBlank() },
            currentPage?.let { if (pages.size > 1) "P${it.page}" else null },
        ).joinToString(" · ").ifBlank { title.ifBlank { "正在播放" } }
    }
    val subtitle = when {
        isBangumi -> currentEpisode?.longTitle?.takeIf { it.isNotBlank() } ?: "哔哩哔哩番剧"
        else -> listOfNotNull(
            currentPage?.part?.takeIf { it.isNotBlank() && pages.size > 1 },
            (videoDetail?.owner?.name ?: ownerName).takeIf { it.isNotBlank() },
        ).joinToString(" · ")
    }
    val referer = if (isBangumi && currentEpId != null) {
        "https://www.bilibili.com/bangumi/play/ep$currentEpId"
    } else {
        "https://www.bilibili.com/"
    }

    val historyEntry: HistoryEntry? = when {
        isBangumi && seasonId != null && currentEpId != null -> HistoryEntry(
            bvid = currentEpisode?.bvid.orEmpty(),
            aid = currentEpisode?.aid ?: 0L,
            cid = currentCid,
            epId = currentEpId ?: 0L,
            seasonId = seasonId,
            title = listOfNotNull(
                seasonTitle.takeIf { it.isNotBlank() },
                episodeLabel.takeIf { it.isNotBlank() },
            ).joinToString(" · ").ifBlank { title },
            cover = currentEpisode?.cover?.takeIf { it.isNotBlank() } ?: (bangumiDetail?.cover ?: cover),
            pageIndex = if (currentEpisodeIndex >= 0) currentEpisodeIndex + 1 else 1,
            pagePart = currentEpisode?.longTitle?.takeIf { it.isNotBlank() } ?: episodeLabel,
            totalPages = episodes.size.coerceAtLeast(1),
            updatedAt = System.currentTimeMillis(),
        )
        bvid != null -> HistoryEntry(
            bvid = bvid,
            aid = videoDetail?.aid ?: 0L,
            cid = currentCid,
            title = videoDetail?.title ?: title,
            cover = videoDetail?.cover ?: cover,
            ownerName = videoDetail?.owner?.name ?: ownerName,
            pageIndex = currentPage?.page ?: 1,
            pagePart = currentPage?.part.orEmpty(),
            totalPages = pages.size.coerceAtLeast(1),
            updatedAt = System.currentTimeMillis(),
        )
        else -> null
    }
    val historyEntryState = rememberUpdatedState(historyEntry)

    val saveProgress: () -> Unit = {
        val position = player.currentPosition.coerceAtLeast(0L)
        val duration = player.duration.takeIf { it > 0L } ?: playSource?.durationMs ?: 0L
        val base = historyEntryState.value
        if (base != null && duration > 0L && position >= 500L) {
            vm.persistHistory(
                base.copy(
                    positionMs = position.coerceAtMost(duration),
                    durationMs = duration,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }
    val saverState = rememberUpdatedState(saveProgress)

    fun switchToPage(page: PageInfo) {
        saverState.value()
        player.stop()
        playSource = null
        playError = null
        playLoading = true
        pendingSeekMs = 0L
        pendingPlayWhenReady = null
        currentCid = page.cid
        loadNonce += 1
        controlsVisible = true
        controlsTick += 1
    }

    fun switchToEpisode(episode: BangumiEpisode) {
        saverState.value()
        player.stop()
        playSource = null
        playError = null
        playLoading = true
        pendingSeekMs = 0L
        pendingPlayWhenReady = null
        currentCid = episode.cid
        currentEpId = episode.epId
        loadNonce += 1
        controlsVisible = true
        controlsTick += 1
    }

    val endedHandler = rememberUpdatedState<() -> Unit>({
        if (settings.autoNext) {
            when {
                nextPage != null -> switchToPage(nextPage)
                nextEpisode != null -> switchToEpisode(nextEpisode)
                else -> {
                    controlsVisible = true
                    controlsTick += 1
                }
            }
        } else {
            controlsVisible = true
            controlsTick += 1
        }
    })

    fun setFullscreen(enabled: Boolean) {
        fullscreen = enabled
        val act = activity ?: return
        val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
        if (enabled) {
            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        controlsVisible = true
        controlsTick += 1
    }

    BackHandler(enabled = fullscreen) { setFullscreen(false) }
    BackHandler(enabled = playlistOpen) { playlistOpen = false }

    LaunchedEffect(Unit) {
        if (startFullscreen) setFullscreen(true)
    }

    LaunchedEffect(currentCid, currentEpId, loadNonce) {
        if (currentCid <= 0L) return@LaunchedEffect
        playLoading = true
        playError = null
        playSource = null
        try {
            val activeEpId = currentEpId
            val source = if (isBangumi && activeEpId != null) {
                repository.bangumiPlaySource(activeEpId, currentCid)
            } else if (bvid != null) {
                repository.ugcPlaySource(bvid, currentCid)
            } else {
                null
            } ?: throw IllegalStateException("缺少播放参数")
            playSource = source
            selectedQualityId = source.availableQualities.firstOrNull()?.id ?: 0
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            playError = throwable.message ?: "播放地址加载失败"
            playLoading = false
        }
    }

    LaunchedEffect(playSource, selectedQualityId) {
        val source = playSource ?: return@LaunchedEffect
        try {
            val mediaSource = PlaybackMedia.createMediaSource(
                context = context,
                api = api,
                source = source,
                qualityId = selectedQualityId,
                referer = referer,
            )
            if (mediaSource == null) {
                playError = "这个清晰度暂时无法直接播放，请尝试其他清晰度"
                playLoading = false
                return@LaunchedEffect
            }
            val seekTo = pendingSeekMs
            val playWhenReady = pendingPlayWhenReady ?: true
            player.stop()
            player.setMediaSource(mediaSource)
            player.prepare()
            player.setPlaybackSpeed(playbackSpeed)
            if (seekTo > 0L) player.seekTo(seekTo)
            player.playWhenReady = playWhenReady
            pendingSeekMs = 0L
            pendingPlayWhenReady = null
            playError = null
            playLoading = false
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            playError = throwable.message ?: "播放器初始化失败"
            playLoading = false
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlayingNow: Boolean) {
                isPlaying = isPlayingNow
                if (!isPlayingNow) saverState.value()
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
                if (state == Player.STATE_ENDED) {
                    endedHandler.value()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playError = error.message ?: "播放出错"
                playLoading = false
                controlsVisible = true
            }
        }
        player.addListener(listener)
        onDispose {
            saverState.value()
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player) {
        while (isActive) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            val playerDuration = player.duration
            durationMs = if (playerDuration > 0L) playerDuration else playSource?.durationMs ?: 0L
            bufferedMs = player.bufferedPosition.coerceAtLeast(0L)
            delay(200L)
        }
    }

    LaunchedEffect(player, currentCid, currentEpId) {
        while (isActive) {
            delay(5_000L)
            saverState.value()
        }
    }

    LaunchedEffect(currentCid) {
        danmakuItems = emptyList()
        if (currentCid > 0L) {
            danmakuItems = runCatching { repository.danmaku(currentCid) }.getOrDefault(emptyList())
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, qualityMenuOpen, speedMenuOpen, playlistOpen, controlsTick, playError) {
        if (controlsVisible && isPlaying && !qualityMenuOpen && !speedMenuOpen && !playlistOpen && playError == null) {
            delay(3_500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(hudSerial) {
        if (hud != null) {
            delay(1_300L)
            hud = null
        }
    }

    LaunchedEffect(playError) {
        if (playError != null) {
            controlsVisible = true
            controlsTick += 1
            qualityMenuOpen = false
            speedMenuOpen = false
            playlistOpen = false
            hud = null
        }
    }

    DisposableEffect(Unit) {
        val act = activity
        val controller = act?.let { WindowCompat.getInsetsController(it.window, it.window.decorView) }
        act?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            val currentActivity = act
            if (currentActivity != null) {
                currentActivity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                currentActivity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val params = currentActivity.window.attributes
                params.screenBrightness = originalBrightness
                currentActivity.window.attributes = params
                val c = WindowCompat.getInsetsController(currentActivity.window, currentActivity.window.decorView)
                c.show(WindowInsetsCompat.Type.systemBars())
                c.isAppearanceLightStatusBars = !darkThemeState.value
                c.isAppearanceLightNavigationBars = !darkThemeState.value
            }
        }
    }

    val source = playSource
    val qualities = source?.availableQualities.orEmpty()
    val currentVideo = source?.videoFor(selectedQualityId)
    val videoAspect = currentVideo?.let { if (it.width > 0 && it.height > 0) it.width.toFloat() / it.height.toFloat() else null } ?: (16f / 9f)
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val bufferedProgress = if (durationMs > 0L) (bufferedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val hasNext = nextPage != null || nextEpisode != null

    fun bumpControls() {
        controlsVisible = true
        controlsTick += 1
    }

    fun togglePlay() {
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0L)
            player.play()
        } else if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
        bumpControls()
    }

    fun seekToFraction(fraction: Float) {
        if (durationMs <= 0L) return
        val target = (fraction.coerceIn(0f, 1f) * durationMs).toLong().coerceIn(0L, durationMs)
        player.seekTo(target)
        positionMs = target
        bumpControls()
    }

    fun changeQuality(id: Int) {
        if (id == selectedQualityId) return
        val wasPlaying = player.playWhenReady
        pendingSeekMs = player.currentPosition.coerceAtLeast(0L)
        pendingPlayWhenReady = wasPlaying
        selectedQualityId = id
        bumpControls()
    }

    fun retryPlayback() {
        playError = null
        playLoading = true
        if (player.currentPosition > 0L) {
            pendingSeekMs = player.currentPosition
        }
        loadNonce += 1
        bumpControls()
    }

    fun goNext() {
        nextPage?.let { switchToPage(it) }
        nextEpisode?.let { switchToEpisode(it) }
    }

    fun browserUrl(): String = if (isBangumi && currentEpId != null) {
        "https://www.bilibili.com/bangumi/play/ep$currentEpId"
    } else {
        "https://www.bilibili.com/video/${bvid.orEmpty()}"
    }

    fun readWindowBrightness(): Float {
        val window = activity?.window ?: return 0.5f
        val windowValue = window.attributes.screenBrightness
        if (windowValue >= 0f) return windowValue.coerceIn(0f, 1f)
        val systemValue = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrNull() ?: 128
        return (systemValue / 255f).coerceIn(0f, 1f)
    }

    fun applyWindowBrightness(value: Float) {
        val window = activity?.window ?: return
        val params = window.attributes
        params.screenBrightness = value.coerceIn(0f, 1f)
        window.attributes = params
    }

    fun readVolumeFraction(): Float {
        val manager = audioManager ?: return 0f
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return manager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }

    fun applyVolumeFraction(value: Float): Float {
        val manager = audioManager ?: return value
        val max = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val step = (value.coerceIn(0f, 1f) * max).roundToInt().coerceIn(0, max)
        manager.setStreamVolume(AudioManager.STREAM_MUSIC, step, 0)
        return step.toFloat() / max
    }

    fun showHud(next: PlayerHud) {
        hud = next
        hudSerial += 1
    }

    fun playbackDuration(): Long = player.duration.takeIf { it > 0L } ?: playSource?.durationMs ?: durationMs

    fun seekBy(deltaMs: Long, label: String) {
        val total = playbackDuration()
        if (total <= 0L) return
        val target = (player.currentPosition + deltaMs).coerceIn(0L, total)
        player.seekTo(target)
        positionMs = target
        showHud(
            PlayerHud(
                kind = PlayerHudKind.SEEK,
                title = label,
                detail = "${formatDurationMs(target)} / ${formatDurationMs(total)}",
                progress = (target.toFloat() / total).coerceIn(0f, 1f),
            ),
        )
    }

    fun onSurfaceTap() {
        if (playError == null) {
            controlsVisible = !controlsVisible
            controlsTick += 1
            if (!controlsVisible) {
                qualityMenuOpen = false
                speedMenuOpen = false
            }
        } else {
            bumpControls()
        }
    }

    fun onDoubleTapSeek(forward: Boolean) {
        if (playError != null) return
        seekBy(
            deltaMs = if (forward) 10_000L else -10_000L,
            label = if (forward) "快进 10 秒" else "快退 10 秒",
        )
    }

    fun onGestureStart(mode: PlayerGestureMode) {
        if (playError != null) return
        when (mode) {
            PlayerGestureMode.BRIGHTNESS -> {
                val value = readWindowBrightness()
                gestureSession.startBrightness = value
                showHud(
                    PlayerHud(
                        kind = PlayerHudKind.BRIGHTNESS,
                        title = "亮度 ${(value * 100f).roundToInt()}%",
                        progress = value,
                    ),
                )
            }
            PlayerGestureMode.VOLUME -> {
                val value = readVolumeFraction()
                gestureSession.startVolume = value
                showHud(
                    PlayerHud(
                        kind = PlayerHudKind.VOLUME,
                        title = "音量 ${(value * 100f).roundToInt()}%",
                        progress = value,
                    ),
                )
            }
            PlayerGestureMode.SEEK -> {
                val total = playbackDuration()
                if (total <= 0L) return
                val current = player.currentPosition.coerceAtLeast(0L)
                gestureSession.startPositionMs = current
                gestureSession.seekTargetMs = current
                showHud(
                    PlayerHud(
                        kind = PlayerHudKind.SEEK,
                        title = formatDurationMs(current),
                        detail = "左右滑动调节进度",
                        progress = (current.toFloat() / total).coerceIn(0f, 1f),
                    ),
                )
            }
        }
    }

    fun onGestureMove(mode: PlayerGestureMode, dx: Float, dy: Float) {
        if (playError != null) return
        when (mode) {
            PlayerGestureMode.BRIGHTNESS -> {
                val value = (gestureSession.startBrightness - dy * 1.3f).coerceIn(0f, 1f)
                applyWindowBrightness(value)
                showHud(
                    PlayerHud(
                        kind = PlayerHudKind.BRIGHTNESS,
                        title = "亮度 ${(value * 100f).roundToInt()}%",
                        progress = value,
                    ),
                )
            }
            PlayerGestureMode.VOLUME -> {
                val raw = (gestureSession.startVolume - dy * 1.3f).coerceIn(0f, 1f)
                val value = applyVolumeFraction(raw)
                showHud(
                    PlayerHud(
                        kind = PlayerHudKind.VOLUME,
                        title = "音量 ${(value * 100f).roundToInt()}%",
                        progress = value,
                    ),
                )
            }
            PlayerGestureMode.SEEK -> {
                val total = playbackDuration()
                if (total <= 0L) return
                val delta = (dx * total * 0.8f).toLong()
                val target = (gestureSession.startPositionMs + delta).coerceIn(0L, total)
                gestureSession.seekTargetMs = target
                val diff = target - gestureSession.startPositionMs
                showHud(
                    PlayerHud(
                        kind = PlayerHudKind.SEEK,
                        title = "${if (diff >= 0L) "快进" else "快退"} ${formatDurationMs(abs(diff))}",
                        detail = "${formatDurationMs(target)} / ${formatDurationMs(total)}",
                        progress = (target.toFloat() / total).coerceIn(0f, 1f),
                    ),
                )
            }
        }
    }

    fun onGestureEnd(mode: PlayerGestureMode) {
        if (playError != null) return
        when (mode) {
            PlayerGestureMode.BRIGHTNESS -> {
                val value = readWindowBrightness()
                showHud(
                    PlayerHud(
                        kind = PlayerHudKind.BRIGHTNESS,
                        title = "亮度 ${(value * 100f).roundToInt()}%",
                        progress = value,
                    ),
                )
            }
            PlayerGestureMode.VOLUME -> {
                val value = readVolumeFraction()
                showHud(
                    PlayerHud(
                        kind = PlayerHudKind.VOLUME,
                        title = "音量 ${(value * 100f).roundToInt()}%",
                        progress = value,
                    ),
                )
            }
            PlayerGestureMode.SEEK -> {
                val target = gestureSession.seekTargetMs
                player.seekTo(target)
                positionMs = target
                val total = playbackDuration()
                showHud(
                    PlayerHud(
                        kind = PlayerHudKind.SEEK,
                        title = formatDurationMs(target),
                        detail = "已跳转",
                        progress = if (total > 0L) (target.toFloat() / total).coerceIn(0f, 1f) else null,
                    ),
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        AndroidView(
            factory = { ctx ->
                val exo = player
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    setKeepContentOnPlayerReset(true)
                    setPlayer(exo)
                }
            },
            update = { view ->
                if (view.player !== player) view.player = player
            },
            modifier = Modifier.fillMaxSize(),
        )

        DanmakuCanvas(
            player = player,
            items = danmakuItems,
            enabled = danmakuOn && playError == null,
            videoAspect = videoAspect,
            modifier = Modifier.fillMaxSize(),
        )

        PlayerGestureLayer(
            modifier = Modifier.fillMaxSize(),
            onTap = { onSurfaceTap() },
            onDoubleTap = { forward -> onDoubleTapSeek(forward) },
            onDragStart = { mode -> onGestureStart(mode) },
            onDragMove = { mode, dx, dy -> onGestureMove(mode, dx, dy) },
            onDragEnd = { mode -> onGestureEnd(mode) },
        )

        if (playLoading || (source == null && playError == null)) {
            CenterHint("正在加载播放地址…")
        } else if (playError == null && playbackState == Player.STATE_BUFFERING) {
            CenterHint("缓冲中…")
        }

        if (playError != null) {
            PlaybackError(
                message = playError ?: "播放失败",
                onRetry = { retryPlayback() },
                onOpenBrowser = { context.openUrl(browserUrl()) },
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (controlsVisible && playError == null && source != null && !isPlaying &&
            playbackState != Player.STATE_BUFFERING && playbackState != Player.STATE_ENDED
        ) {
            IconBubble(
                icon = AppIcons.Play,
                contentDescription = "播放",
                onClick = { togglePlay() },
                modifier = Modifier.align(Alignment.Center).size(64.dp),
                size = 64.dp,
                iconSize = 32.dp,
                tint = Color.White,
                background = Color.Black.copy(alpha = 0.48f),
            )
        }

        if (controlsVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.62f),
                            0.22f to Color.Black.copy(alpha = 0.12f),
                            0.68f to Color.Black.copy(alpha = 0.12f),
                            1f to Color.Black.copy(alpha = 0.82f),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (fullscreen) Modifier else Modifier.systemBarsPadding()),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconBubble(
                        icon = AppIcons.Back,
                        contentDescription = if (fullscreen) "退出全屏" else "返回",
                        onClick = {
                            if (fullscreen) setFullscreen(false) else onBack()
                        },
                        size = 40.dp,
                        iconSize = 22.dp,
                        tint = Color.White,
                        background = Color.Black.copy(alpha = 0.42f),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        BasicText(
                            text = displayTitle,
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (subtitle.isNotBlank()) {
                            BasicText(
                                text = subtitle,
                                style = TextStyle(
                                    color = Color.White.copy(alpha = 0.74f),
                                    fontSize = 12.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (source?.preview == true) {
                        Box(
                            modifier = Modifier
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                                .background(CouiTheme.colorScheme.accent)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            BasicText(
                                text = "试看",
                                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                        }
                    }
                    if (hasPlaylist) {
                        Spacer(Modifier.width(6.dp))
                        PlayerChip(
                            text = if (isBangumi) "选集" else "分P",
                            active = false,
                            onClick = {
                                qualityMenuOpen = false
                                speedMenuOpen = false
                                playlistOpen = true
                                bumpControls()
                            },
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        CouiProgressBar(
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            progress = progress,
                            playing = isPlaying,
                            bufferedProgress = bufferedProgress,
                            onSeek = { fraction -> seekToFraction(fraction) },
                            dark = true,
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.26f),
                            bufferedColor = Color.White.copy(alpha = 0.42f),
                            elapsedText = { fraction -> formatDurationMs((fraction * durationMs).toLong()) },
                            durationText = formatDurationMs(durationMs),
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CouiSlider(
                                modifier = Modifier.weight(1f),
                                value = progress,
                                onValueChange = { fraction -> seekToFraction(fraction) },
                                valueRange = 0f..1f,
                            )
                            BasicText(
                                text = "${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}",
                                style = TextStyle(color = Color.White, fontSize = 11.sp),
                                maxLines = 1,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconBubble(
                            icon = if (isPlaying) AppIcons.Pause else AppIcons.Play,
                            contentDescription = if (isPlaying) "暂停" else "播放",
                            onClick = { togglePlay() },
                            size = 40.dp,
                            iconSize = 23.dp,
                            tint = Color.White,
                            background = Color.Black.copy(alpha = 0.42f),
                        )
                        Spacer(Modifier.weight(1f))
                        PlayerChip(
                            text = if (danmakuOn) "弹幕 开" else "弹幕 关",
                            active = danmakuOn,
                            onClick = {
                                danmakuOn = !danmakuOn
                                bumpControls()
                            },
                        )
                        if (qualities.size > 1) {
                            Box {
                                PlayerChip(
                                    text = qualityShortLabel(selectedQualityId),
                                    active = false,
                                    onClick = {
                                        qualityMenuOpen = true
                                        bumpControls()
                                    },
                                )
                                Menu(
                                    expanded = qualityMenuOpen,
                                    onDismissRequest = { qualityMenuOpen = false },
                                    items = qualities.map { quality ->
                                        CouiMenuItem(
                                            value = quality.id,
                                            text = quality.label,
                                            selected = quality.id == selectedQualityId,
                                        )
                                    },
                                    onItemClick = { item ->
                                        qualityMenuOpen = false
                                        changeQuality(item.value)
                                    },
                                    offset = DpOffset(0.dp, (-6).dp),
                                )
                            }
                        }
                        Box {
                            PlayerChip(
                                text = formatSpeed(playbackSpeed),
                                active = false,
                                onClick = {
                                    speedMenuOpen = true
                                    bumpControls()
                                },
                            )
                            Menu(
                                expanded = speedMenuOpen,
                                onDismissRequest = { speedMenuOpen = false },
                                items = playerSpeeds.map { speed ->
                                    CouiMenuItem(
                                        value = speed,
                                        text = formatSpeed(speed),
                                        selected = kotlin.math.abs(speed - playbackSpeed) < 0.001f,
                                    )
                                },
                                onItemClick = { item ->
                                    playbackSpeed = item.value
                                    graph.prefs.playbackSpeed = item.value
                                    player.setPlaybackSpeed(item.value)
                                    speedMenuOpen = false
                                    bumpControls()
                                },
                                offset = DpOffset(0.dp, (-6).dp),
                            )
                        }
                        if (hasNext) {
                            IconBubble(
                                icon = AppIcons.SkipNext,
                                contentDescription = if (isBangumi) "下一集" else "下一P",
                                onClick = { goNext() },
                                size = 40.dp,
                                iconSize = 22.dp,
                                tint = Color.White,
                                background = Color.Black.copy(alpha = 0.42f),
                            )
                        }
                        IconBubble(
                            icon = if (fullscreen) AppIcons.FullscreenExit else AppIcons.Fullscreen,
                            contentDescription = if (fullscreen) "退出全屏" else "全屏",
                            onClick = { setFullscreen(!fullscreen) },
                            size = 40.dp,
                            iconSize = 22.dp,
                            tint = Color.White,
                            background = Color.Black.copy(alpha = 0.42f),
                        )
                    }
                }
            }
        }
        hud?.let { currentHud ->
            PlayerHudOverlay(
                hud = currentHud,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        if (playlistOpen) {
            PlayerPlaylistPanel(
                isBangumi = isBangumi,
                pages = pages,
                episodes = episodes,
                currentCid = currentCid,
                currentEpId = currentEpId,
                onSelectPage = { page ->
                    playlistOpen = false
                    switchToPage(page)
                },
                onSelectEpisode = { episode ->
                    playlistOpen = false
                    switchToEpisode(episode)
                },
                onDismiss = { playlistOpen = false },
            )
        }
    }
}

@Composable
private fun CenterHint(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 16.dp, vertical = 9.dp),
        ) {
            BasicText(
                text = text,
                style = TextStyle(color = Color.White, fontSize = 13.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlaybackError(
    message: String,
    onRetry: () -> Unit,
    onOpenBrowser: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BasicText(
            text = "播放失败",
            style = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
        BasicText(
            text = message,
            style = TextStyle(color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, textAlign = TextAlign.Center),
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CouiButton(onClick = onRetry, style = CouiButtonStyle.Primary) {
                CouiText(text = "重试", kind = CouiTextKind.Button, maxLines = 1)
            }
            CouiButton(
                onClick = onOpenBrowser,
                style = CouiButtonStyle.Secondary,
                colors = CouiButtonDefaults.secondaryColors(dark = true),
            ) {
                CouiText(text = "用浏览器打开", kind = CouiTextKind.Button, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PlayerChip(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val accent = CouiTheme.colorScheme.accent
    val colors = if (active) {
        CouiButtonColors(
            surface = accent,
            content = CouiTheme.colorScheme.onAccent,
            disabledSurface = accent,
            disabledContent = CouiTheme.colorScheme.onAccent.copy(alpha = 0.5f),
        )
    } else {
        CouiButtonDefaults.secondaryColors(dark = true)
    }
    CouiButton(
        onClick = onClick,
        style = CouiButtonStyle.Secondary,
        colors = colors,
    ) {
        CouiText(
            text = text,
            kind = CouiTextKind.GroupFooter,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PlayerGestureLayer(
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    onDoubleTap: (Boolean) -> Unit,
    onDragStart: (PlayerGestureMode) -> Unit,
    onDragMove: (PlayerGestureMode, Float, Float) -> Unit,
    onDragEnd: (PlayerGestureMode) -> Unit,
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    Box(
        modifier = modifier.pointerInput(Unit) {
            var lastTapTime = 0L
            var lastTapX = 0f
            var lastTapY = 0f
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val startX = down.position.x
                val startY = down.position.y
                val pointerId = down.id
                var totalX = 0f
                var totalY = 0f
                var mode: PlayerGestureMode? = null
                val slop = viewConfiguration.touchSlop
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                    if (!change.pressed) break
                    totalX = change.position.x - down.position.x
                    totalY = change.position.y - down.position.y
                    if (mode == null && (abs(totalX) > slop || abs(totalY) > slop)) {
                        mode = if (abs(totalX) > abs(totalY)) {
                            PlayerGestureMode.SEEK
                        } else if (startX < size.width / 2f) {
                            PlayerGestureMode.BRIGHTNESS
                        } else {
                            PlayerGestureMode.VOLUME
                        }
                        currentOnDragStart(mode)
                    }
                    val activeMode = mode
                    if (activeMode != null) {
                        currentOnDragMove(
                            activeMode,
                            totalX / size.width.coerceAtLeast(1),
                            totalY / size.height.coerceAtLeast(1),
                        )
                        change.consume()
                    }
                }
                val activeMode = mode
                if (activeMode != null) {
                    currentOnDragEnd(activeMode)
                } else {
                    val now = System.currentTimeMillis()
                    val isDouble = now - lastTapTime in 0L..300L &&
                        abs(startX - lastTapX) < 100f &&
                        abs(startY - lastTapY) < 150f
                    if (isDouble) {
                        lastTapTime = 0L
                        currentOnDoubleTap(startX > size.width / 2f)
                    } else {
                        lastTapTime = now
                        lastTapX = startX
                        lastTapY = startY
                        currentOnTap()
                    }
                }
            }
        },
    )
}

@Composable
private fun PlayerHudOverlay(
    hud: PlayerHud,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                .background(Color.Black.copy(alpha = 0.76f))
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                modifier = Modifier.size(28.dp),
                imageVector = when (hud.kind) {
                    PlayerHudKind.BRIGHTNESS -> AppIcons.Sun
                    PlayerHudKind.VOLUME -> AppIcons.Volume
                    PlayerHudKind.SEEK -> AppIcons.Play
                },
                contentDescription = null,
                tint = Color.White,
            )
            BasicText(
                text = hud.title,
                style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
            if (!hud.detail.isNullOrBlank()) {
                BasicText(
                    text = hud.detail.orEmpty(),
                    style = TextStyle(color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp),
                    maxLines = 1,
                )
            }
            val level = hud.progress
            if (level != null) {
                Box(
                    modifier = Modifier
                        .width(144.dp)
                        .height(4.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.26f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(level.coerceIn(0f, 1f))
                            .height(4.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp))
                            .background(Color.White),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerPlaylistPanel(
    isBangumi: Boolean,
    pages: List<PageInfo>,
    episodes: List<BangumiEpisode>,
    currentCid: Long,
    currentEpId: Long?,
    onSelectPage: (PageInfo) -> Unit,
    onSelectEpisode: (BangumiEpisode) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.78f)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(Color(0xFF121212))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    BasicText(
                        text = if (isBangumi) "选集" else "分P",
                        style = TextStyle(color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                    )
                    BasicText(
                        text = if (isBangumi) "共 ${episodes.size} 集" else "共 ${pages.size} P",
                        style = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp),
                        maxLines = 1,
                    )
                }
                IconBubble(
                    icon = AppIcons.Close,
                    contentDescription = "关闭播放列表",
                    onClick = onDismiss,
                    size = 36.dp,
                    iconSize = 20.dp,
                    tint = Color.White,
                    background = Color.White.copy(alpha = 0.10f),
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 16.dp),
            ) {
                if (isBangumi) {
                    items(episodes, key = { it.epId }) { episode ->
                        PlaylistRow(
                            label = bangumiEpisodeLabel(episode),
                            title = episode.longTitle.ifBlank { episode.title }.ifBlank { "正片" },
                            badge = episode.badge,
                            selected = episode.epId == currentEpId,
                            onClick = {
                                if (episode.epId == currentEpId) onDismiss() else onSelectEpisode(episode)
                            },
                        )
                    }
                } else {
                    items(pages, key = { it.cid }) { page ->
                        PlaylistRow(
                            label = "P${page.page}",
                            title = page.part.ifBlank { "第 ${page.page} P" },
                            selected = page.cid == currentCid,
                            onClick = {
                                if (page.cid == currentCid) onDismiss() else onSelectPage(page)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistRow(
    label: String,
    title: String,
    selected: Boolean,
    badge: String = "",
    onClick: () -> Unit,
) {
    val accent = CouiTheme.colorScheme.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 3.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                .background(if (selected) accent else Color.White.copy(alpha = 0.10f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            BasicText(
                text = label,
                style = TextStyle(
                    color = if (selected) CouiTheme.colorScheme.onAccent else Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText(
                text = title,
                style = TextStyle(color = Color.White, fontSize = 13.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (badge.isNotBlank()) {
                BasicText(
                    text = badge,
                    style = TextStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp),
                    maxLines = 1,
                )
            }
        }
        if (selected) {
            BasicText(
                text = "播放中",
                style = TextStyle(color = accent, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DanmakuCanvas(
    player: ExoPlayer,
    items: List<DanmakuItem>,
    enabled: Boolean,
    videoAspect: Float,
    modifier: Modifier = Modifier,
) {
    if (!enabled || items.isEmpty()) return
    var nowMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(player, enabled) {
        while (isActive) {
            nowMs = player.currentPosition.coerceAtLeast(0L)
            delay(33L)
        }
    }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val fontSizePx = with(density) { 15.sp.toPx() }
    val lineHeightPx = fontSizePx * 1.32f
    val cache = remember { HashMap<String, TextLayoutResult>() }
    val baseStyle = remember(fontSizePx) {
        TextStyle(
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
        )
    }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas
        val ratio = if (videoAspect.isFinite() && videoAspect > 0f) videoAspect else 16f / 9f
        val videoWidth: Float
        val videoHeight: Float
        if (width / height > ratio) {
            videoHeight = height
            videoWidth = height * ratio
        } else {
            videoWidth = width
            videoHeight = width / ratio
        }
        val left = (width - videoWidth) / 2f
        val top = (height - videoHeight) / 2f
        val now = nowMs
        val scrollDuration = 8_500f
        val lanes = ((videoHeight - fontSizePx * 1.4f) / lineHeightPx).toInt().coerceAtLeast(1)
        val minTime = now - 9_500L

        var low = 0
        var high = items.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (items[mid].timeMs < minTime) low = mid + 1 else high = mid
        }

        clipRect(left, top, left + videoWidth, top + videoHeight) {
            var index = low
            while (index < items.size && items[index].timeMs <= now) {
                val item = items[index]
                val elapsed = now - item.timeMs
                val layout = cache.getOrPut(item.text) {
                    textMeasurer.measure(AnnotatedString(item.text), style = baseStyle)
                }
                val textColor = Color(0xFF000000.toInt() or (item.color and 0xFFFFFF))
                if (item.mode == 4 || item.mode == 5) {
                    if (elapsed <= 4_000L) {
                        val x = left + (videoWidth - layout.size.width) / 2f
                        val y = if (item.mode == 5) {
                            top + 8f
                        } else {
                            top + videoHeight - layout.size.height - 8f
                        }
                        drawText(layout, color = Color.Black.copy(alpha = 0.55f), topLeft = Offset(x + 1.5f, y + 1.5f))
                        drawText(layout, color = textColor, topLeft = Offset(x, y))
                    }
                } else if (elapsed in 0L..scrollDuration.toLong()) {
                    val fraction = elapsed / scrollDuration
                    val x = left + videoWidth - fraction * (videoWidth + layout.size.width)
                    val lane = item.lane.coerceIn(0, lanes - 1)
                    val y = top + lane * lineHeightPx + 2f
                    drawText(layout, color = Color.Black.copy(alpha = 0.55f), topLeft = Offset(x + 1.5f, y + 1.5f))
                    drawText(layout, color = textColor, topLeft = Offset(x, y))
                }
                index += 1
            }
        }
    }
}

private fun qualityShortLabel(id: Int): String = qualityLabel(id).substringBefore(' ')

private fun formatSpeed(speed: Float): String {
    val value = (Math.round(speed * 100f) / 100f)
    return if (value == value.toInt().toFloat()) "${value.toInt()}.0x" else "${value}x"
}

private fun bangumiEpisodeLabel(episode: BangumiEpisode): String {
    val title = episode.title.trim()
    return when {
        title.toIntOrNull() != null -> "第${title}话"
        title.startsWith("SP", ignoreCase = true) -> title
        else -> title.ifBlank { "正片" }
    }
}
