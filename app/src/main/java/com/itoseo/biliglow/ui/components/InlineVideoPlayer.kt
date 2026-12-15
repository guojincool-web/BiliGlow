package com.itoseo.biliglow.ui.components

import android.os.Build
import android.view.LayoutInflater
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.progressbar.ProgressBar as CouiProgressBar
import com.itos.coui.slider.Slider as CouiSlider
import com.itoseo.biliglow.BiliGlowApplication
import com.itoseo.biliglow.R
import com.itoseo.biliglow.data.HistoryEntry
import com.itoseo.biliglow.data.PlaybackMedia
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * 视频详情页内的轻量播放器。
 *
 * 复用与全屏播放器相同的 DASH -> MPD 播放链路，但不包含手势、弹幕与选集面板：
 * 这些功能由全屏播放器提供，本组件只负责详情页内的播放/暂停、进度和全屏衔接。
 */
@Composable
fun InlineVideoPlayer(
    bvid: String,
    cid: Long,
    startPositionMs: Long,
    historyBase: HistoryEntry,
    onPersistHistory: (HistoryEntry) -> Unit,
    onFullscreen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val graph = remember(context) {
        (context.applicationContext as BiliGlowApplication).graph
    }
    val repository = graph.repository
    val api = graph.api
    val currentHistory by rememberUpdatedState(historyBase)
    val currentPersist by rememberUpdatedState(onPersistHistory)

    val exoPlayer = remember {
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

    var loading by remember { mutableStateOf(true) }
    var playError by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackState by remember { mutableIntStateOf(Player.STATE_IDLE) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedMs by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsTick by remember { mutableIntStateOf(0) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    val tapInteraction = remember { MutableInteractionSource() }

    fun bumpControls() {
        controlsVisible = true
        controlsTick += 1
    }

    val saveProgress: () -> Unit = {
        val duration = exoPlayer.duration.takeIf { it > 0L } ?: 0L
        val position = exoPlayer.currentPosition.coerceAtLeast(0L)
        if (duration > 0L && position >= 500L) {
            currentPersist(
                currentHistory.copy(
                    positionMs = position.coerceAtMost(duration),
                    durationMs = duration,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }
    val latestSaveProgress by rememberUpdatedState(saveProgress)

    fun togglePlay() {
        when {
            playbackState == Player.STATE_ENDED -> {
                exoPlayer.seekTo(0L)
                exoPlayer.play()
            }
            isPlaying -> exoPlayer.pause()
            else -> exoPlayer.play()
        }
        bumpControls()
    }

    fun seekToFraction(fraction: Float) {
        val duration = durationMs.takeIf { it > 0L } ?: return
        exoPlayer.seekTo((duration * fraction.coerceIn(0f, 1f)).toLong())
        bumpControls()
    }

    fun openFullscreen() {
        val position = exoPlayer.currentPosition.coerceAtLeast(0L)
        if (isPlaying) exoPlayer.pause()
        onFullscreen(position)
    }

    LaunchedEffect(cid, reloadNonce) {
        loading = true
        playError = null
        controlsVisible = true
        controlsTick += 1
        exoPlayer.stop()
        try {
            val source = repository.ugcPlaySource(bvid, cid)
            val qualityId = source.availableQualities.firstOrNull()?.id ?: 0
            val mediaSource = PlaybackMedia.createMediaSource(
                context = context,
                api = api,
                source = source,
                qualityId = qualityId,
                referer = "https://www.bilibili.com/",
            )
            if (mediaSource == null) {
                playError = "这个清晰度暂时无法直接播放"
                loading = false
                return@LaunchedEffect
            }
            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.seekTo(startPositionMs.coerceAtLeast(0L))
            exoPlayer.playWhenReady = true
            loading = false
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            playError = throwable.message ?: "播放地址加载失败"
            loading = false
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
                if (state == Player.STATE_ENDED) {
                    controlsVisible = true
                    controlsTick += 1
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                playError = error.message ?: "播放失败"
                loading = false
                controlsVisible = true
                controlsTick += 1
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            latestSaveProgress()
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
                controlsVisible = true
                controlsTick += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(exoPlayer) {
        while (isActive) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            delay(200L)
        }
    }

    LaunchedEffect(exoPlayer, cid) {
        while (isActive) {
            delay(5_000L)
            latestSaveProgress()
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, loading, playError, controlsTick) {
        if (controlsVisible && isPlaying && !loading && playError == null) {
            delay(3_000L)
            controlsVisible = false
        }
    }

    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val bufferedProgress = if (durationMs > 0L) {
        (bufferedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.inline_player_view, null) as PlayerView).apply {
                    keepScreenOn = true
                    player = exoPlayer
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) view.player = exoPlayer
            },
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = tapInteraction,
                    indication = null,
                ) {
                    if (!loading && playError == null) {
                        controlsVisible = !controlsVisible
                        controlsTick += 1
                    } else {
                        bumpControls()
                    }
                },
        )

        if (loading) {
            InlineMessage("正在加载播放地址…", modifier = Modifier.fillMaxSize())
        } else if (playError != null) {
            InlineErrorOverlay(
                message = playError ?: "播放失败",
                onRetry = { reloadNonce += 1 },
                onFullscreen = { openFullscreen() },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            if (playbackState == Player.STATE_BUFFERING) {
                InlineMessage("缓冲中…", modifier = Modifier.fillMaxSize())
            }
            if (controlsVisible) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.25f to Color.Black.copy(alpha = 0.18f),
                                1f to Color.Black.copy(alpha = 0.84f),
                            ),
                        )
                        .padding(start = 6.dp, end = 6.dp, top = 26.dp, bottom = 4.dp),
                ) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        CouiProgressBar(
                            modifier = Modifier.fillMaxWidth().height(40.dp),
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
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBubble(
                            icon = if (isPlaying) AppIcons.Pause else AppIcons.Play,
                            contentDescription = if (isPlaying) "暂停" else "播放",
                            onClick = { togglePlay() },
                            size = 30.dp,
                            iconSize = 18.dp,
                            tint = Color.White,
                            background = Color.Black.copy(alpha = 0.42f),
                        )
                        Spacer(Modifier.weight(1f))
                        IconBubble(
                            icon = AppIcons.Fullscreen,
                            contentDescription = "全屏播放",
                            onClick = { openFullscreen() },
                            size = 30.dp,
                            iconSize = 18.dp,
                            tint = Color.White,
                            background = Color.Black.copy(alpha = 0.42f),
                        )
                    }
                }

                if (!isPlaying && playbackState != Player.STATE_BUFFERING) {
                    IconBubble(
                        icon = AppIcons.Play,
                        contentDescription = "播放",
                        onClick = { togglePlay() },
                        modifier = Modifier.align(Alignment.Center).size(48.dp),
                        size = 48.dp,
                        iconSize = 24.dp,
                        tint = Color.White,
                        background = Color.Black.copy(alpha = 0.48f),
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineMessage(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .background(
                    color = Color.Black.copy(alpha = 0.64f),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            BasicText(
                text = text,
                style = TextStyle(color = Color.White, fontSize = 12.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun InlineErrorOverlay(
    message: String,
    onRetry: () -> Unit,
    onFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(Color.Black.copy(alpha = 0.58f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            BasicText(
                text = "播放失败",
                style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
            BasicText(
                text = message,
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CouiButton(
                    onClick = onRetry,
                    style = CouiButtonStyle.Primary,
                ) {
                    BasicText(
                        text = "重试",
                        style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                }
                CouiButton(
                    onClick = onFullscreen,
                    style = CouiButtonStyle.Secondary,
                    colors = CouiButtonDefaults.secondaryColors(dark = true),
                ) {
                    BasicText(
                        text = "全屏播放",
                        style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
