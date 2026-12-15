package com.itoseo.biliglow.data

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 哔哩哔哩播放接口返回的是 DASH 清单数据而不是标准 MPD。
 * 这里把选中的视频/音频 Representation 拼成最小可用的静态 MPD，再交给 Media3 播放。
 */
object PlaybackMedia {
    suspend fun createMediaSource(
        context: Context,
        api: BiliApi,
        source: PlaySource,
        qualityId: Int,
        referer: String = "https://www.bilibili.com/",
    ): MediaSource? {
        val video = source.videoFor(qualityId)
        val audio = source.audio()
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(BILI_USER_AGENT)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(
                buildMap {
                    put("Referer", referer)
                    put("Origin", "https://www.bilibili.com")
                    val cookie = api.cookies.header()
                    if (cookie.isNotBlank()) put("Cookie", cookie)
                },
            )
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)

        if (video != null) {
            val mpd = buildMpd(source, video, audio)
            if (mpd != null) {
                val dir = File(context.cacheDir, "biliglow_mpd")
                val name = "bili_${video.id}_${video.codecid}_${video.baseUrl.hashCode()}.mpd"
                val file = File(dir, name)
                withContext(Dispatchers.IO) {
                    dir.mkdirs()
                    file.writeText(mpd, Charsets.UTF_8)
                }
                val item = MediaItem.Builder()
                    .setUri(Uri.fromFile(file))
                    .setMimeType(MimeTypes.APPLICATION_MPD)
                    .build()
                return DashMediaSource.Factory(dataSourceFactory).createMediaSource(item)
            }
        }

        val segment = source.durl.firstOrNull() ?: return null
        val item = MediaItem.fromUri(segment.url)
        return ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(item)
    }

    fun buildMpd(source: PlaySource, video: VideoStream, audio: AudioStream?): String? {
        val videoInit = video.initRange
        val videoIndex = video.indexRange
        if (videoInit.isBlank() || videoIndex.isBlank()) return null
        if (audio != null && (audio.initRange.isBlank() || audio.indexRange.isBlank())) {
            // 音频段缺少索引时退回 durl；单视频轨不完整时也退回。
            return null
        }
        val durationSec = ((source.durationMs + 999L) / 1000L).coerceAtLeast(1L)
        return buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
            append("<MPD xmlns=\"urn:mpeg:dash:schema:mpd:2011\" ")
            append("profiles=\"urn:mpeg:dash:profile:isoff-on-demand:2011\" ")
            append("type=\"static\" mediaPresentationDuration=\"PT${durationSec}S\" minBufferTime=\"PT1.5S\">\n")
            append("  <Period id=\"0\" start=\"PT0S\">\n")
            append("    <AdaptationSet id=\"0\" contentType=\"video\" mimeType=\"")
            append(xml(video.mimeType.ifBlank { "video/mp4" }))
            append("\" segmentAlignment=\"true\" startWithSAP=\"1\" subsegmentAlignment=\"true\">\n")
            append("      <Representation id=\"video\" bandwidth=\"${video.bandwidth.coerceAtLeast(1)}\"")
            if (video.width > 0) append(" width=\"${video.width}\"")
            if (video.height > 0) append(" height=\"${video.height}\"")
            val frameRate = video.frameRate.toDoubleOrNull()
            if (frameRate != null && frameRate > 0.0 && frameRate.isFinite()) {
                append(" frameRate=\"${formatFrameRate(frameRate)}\"")
            }
            append(" codecs=\"${xml(video.codecs.ifBlank { "avc1.640033" })}\">\n")
            append("        <BaseURL>${xml(video.baseUrl)}</BaseURL>\n")
            append("        <SegmentBase indexRange=\"${xml(videoIndex)}\" indexRangeExact=\"true\">\n")
            append("          <Initialization range=\"${xml(videoInit)}\"/>\n")
            append("        </SegmentBase>\n")
            append("      </Representation>\n")
            append("    </AdaptationSet>\n")
            if (audio != null) {
                append("    <AdaptationSet id=\"1\" contentType=\"audio\" mimeType=\"")
                append(xml(audio.mimeType.ifBlank { "audio/mp4" }))
                append("\" segmentAlignment=\"true\" startWithSAP=\"1\" subsegmentAlignment=\"true\">\n")
                append("      <Representation id=\"audio\" bandwidth=\"${audio.bandwidth.coerceAtLeast(1)}\" ")
                append("codecs=\"${xml(audio.codecs.ifBlank { "mp4a.40.2" })}\">\n")
                append("        <BaseURL>${xml(audio.baseUrl)}</BaseURL>\n")
                append("        <SegmentBase indexRange=\"${xml(audio.indexRange)}\" indexRangeExact=\"true\">\n")
                append("          <Initialization range=\"${xml(audio.initRange)}\"/>\n")
                append("        </SegmentBase>\n")
                append("      </Representation>\n")
                append("    </AdaptationSet>\n")
            }
            append("  </Period>\n")
            append("</MPD>\n")
        }
    }

    private fun formatFrameRate(value: Double): String {
        val rounded = Math.round(value).toDouble()
        return if (kotlin.math.abs(rounded - value) < 0.001) rounded.toLong().toString() else value.toString()
    }

    private fun xml(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
