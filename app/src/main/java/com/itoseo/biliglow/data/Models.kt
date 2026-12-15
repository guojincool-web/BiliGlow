package com.itoseo.biliglow.data

enum class ThemeMode(val title: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色"),
}

data class Owner(
    val mid: Long = 0L,
    val name: String = "",
    val face: String = "",
)

data class VideoStats(
    val view: Long = 0L,
    val danmaku: Long = 0L,
    val reply: Long = 0L,
    val favorite: Long = 0L,
    val coin: Long = 0L,
    val share: Long = 0L,
    val like: Long = 0L,
)

data class VideoItem(
    val bvid: String,
    val aid: Long = 0L,
    val cid: Long = 0L,
    val title: String,
    val cover: String,
    val durationSec: Long = 0L,
    val owner: Owner = Owner(),
    val stats: VideoStats = VideoStats(),
    val pubdate: Long = 0L,
    val desc: String = "",
    val tname: String = "",
)

data class PageInfo(
    val cid: Long,
    val page: Int,
    val part: String,
    val durationSec: Long,
)

data class VideoDetail(
    val bvid: String,
    val aid: Long,
    val title: String,
    val cover: String,
    val desc: String,
    val durationSec: Long,
    val pubdate: Long,
    val owner: Owner,
    val stats: VideoStats,
    val pages: List<PageInfo>,
    val tname: String = "",
)

data class VideoRelation(
    val liked: Boolean = false,
    val coined: Boolean = false,
    val favorite: Boolean = false,
)

data class CommentItem(
    val rpid: Long,
    val author: String,
    val avatar: String,
    val message: String,
    val like: Int,
    val ctime: Long,
    val isUp: Boolean,
    val replyCount: Int,
    val mid: Long = 0L,
    val liked: Boolean = false,
    val emotes: Map<String, CommentEmote> = emptyMap(),
    val pictures: List<CommentPicture> = emptyList(),
    val mentions: List<CommentMention> = emptyList(),
    val links: List<CommentLink> = emptyList(),
    val previewReplies: List<CommentItem> = emptyList(),
)

data class CommentEmote(
    val text: String,
    val url: String,
    val size: Int = 1,
)

data class CommentPicture(
    val url: String,
    val width: Int = 0,
    val height: Int = 0,
    val size: Int = 0,
)

data class CommentMention(
    val mid: Long,
    val name: String,
    val avatar: String = "",
)

data class CommentLink(
    val key: String,
    val title: String,
    val url: String,
)

data class EmotePackage(
    val id: Long,
    val name: String,
    val iconUrl: String = "",
    val emotes: List<CommentEmote> = emptyList(),
)

data class CommentAddResult(
    val rpid: Long,
    val comment: CommentItem? = null,
)

data class CommentPage(
    val items: List<CommentItem>,
    val total: Int,
    val nextCursor: Long = 0L,
    val ended: Boolean = true,
)

data class SearchPage(
    val items: List<VideoItem>,
    val page: Int,
    val totalPages: Int,
    val total: Int,
)

data class UserSearchItem(
    val mid: Long,
    val name: String,
    val face: String,
    val sign: String,
    val official: String,
    val fans: Long,
    val videos: Int,
)

data class UserSearchPage(
    val items: List<UserSearchItem>,
    val page: Int,
    val totalPages: Int,
    val total: Int,
)

data class BangumiSearchItem(
    val seasonId: Long,
    val title: String,
    val cover: String,
    val typeName: String,
    val indexShow: String,
    val desc: String,
)

data class BangumiSearchPage(
    val items: List<BangumiSearchItem>,
    val page: Int,
    val totalPages: Int,
    val total: Int,
)

data class BangumiItem(
    val seasonId: Long,
    val title: String,
    val cover: String,
    val subTitle: String,
    val indexShow: String,
    val score: String,
    val badge: String,
    val seasonType: Int,
)

data class BangumiEpisode(
    val epId: Long,
    val cid: Long,
    val aid: Long,
    val bvid: String,
    val title: String,
    val longTitle: String,
    val cover: String,
    val durationMs: Long,
    val badge: String = "",
)

data class BangumiDetail(
    val seasonId: Long,
    val title: String,
    val cover: String,
    val evaluate: String,
    val ratingScore: Double,
    val ratingCount: Int,
    val episodes: List<BangumiEpisode>,
    val statView: Long = 0L,
    val statFavorite: Long = 0L,
    val statDanmaku: Long = 0L,
    val subtitle: String = "",
    val seasonTitle: String = "",
)

data class BangumiPage(
    val items: List<BangumiItem>,
    val page: Int,
    val hasNext: Boolean,
    val total: Int,
)

data class UserInfo(
    val mid: Long,
    val name: String,
    val face: String,
    val level: Int = 0,
    val coins: Double = 0.0,
    val following: Int? = null,
    val follower: Int? = null,
    val vipLabel: String = "",
    val sign: String = "",
)

data class QrCodeInfo(
    val url: String,
    val key: String,
)

data class QrPollResult(
    val code: Int,
    val message: String,
    val success: Boolean,
)

data class FavoriteFolder(
    val mediaId: Long,
    val title: String,
    val mediaCount: Int,
    val cover: String,
    val favState: Boolean = false,
)

data class FollowingUser(
    val mid: Long,
    val name: String,
    val face: String,
    val sign: String,
    val official: String = "",
)

data class CardInfo(
    val mid: Long,
    val name: String,
    val face: String,
    val sign: String,
    val fans: Long = 0L,
    val following: Long = 0L,
    val archiveCount: Long = 0L,
)

data class HistoryEntry(
    val bvid: String,
    val aid: Long = 0L,
    val cid: Long,
    val epId: Long = 0L,
    val seasonId: Long = 0L,
    val title: String,
    val cover: String,
    val ownerName: String = "",
    val pageIndex: Int = 0,
    val pagePart: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val totalPages: Int = 1,
    val updatedAt: Long = 0L,
) {
    val key: String get() = if (epId > 0L) "ep:$epId" else "$bvid:$cid"

    fun progressFraction(): Float {
        if (durationMs <= 0L) return 0f
        return (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }
}

// ---------- 播放 ----------

data class VideoStream(
    val id: Int,
    val codecid: Int,
    val codecs: String,
    val mimeType: String,
    val baseUrl: String,
    val backupUrls: List<String>,
    val bandwidth: Int,
    val width: Int,
    val height: Int,
    val frameRate: String,
    val initRange: String,
    val indexRange: String,
)

data class AudioStream(
    val id: Int,
    val codecs: String,
    val mimeType: String,
    val baseUrl: String,
    val backupUrls: List<String>,
    val bandwidth: Int,
    val initRange: String,
    val indexRange: String,
)

data class DurlSegment(
    val url: String,
    val lengthMs: Long,
    val size: Long,
)

data class PlaySource(
    val qualityId: Int,
    val videoStreams: List<VideoStream>,
    val audioStreams: List<AudioStream>,
    val durationMs: Long,
    val durl: List<DurlSegment>,
    val preview: Boolean = false,
) {
    val availableQualities: List<PlayQuality>
        get() = videoStreams.map { it.id }.distinct().sortedDescending()
            .map { PlayQuality(it, qualityLabel(it)) }

    fun videoFor(qualityId: Int): VideoStream? {
        val candidates = videoStreams.filter { it.id == qualityId }.ifEmpty {
            videoStreams.filter { it.id == videoStreams.maxOfOrNull { v -> v.id } }
        }
        return candidates.sortedWith(
            compareBy<VideoStream> { codecRank(it.codecid) }.thenByDescending { it.bandwidth },
        ).firstOrNull()
    }

    fun audio(): AudioStream? = audioStreams
        .sortedWith(
            compareBy<AudioStream> { if (it.codecs.contains("mp4a", ignoreCase = true)) 0 else 1 }
                .thenByDescending { it.bandwidth },
        )
        .firstOrNull()

    val hasDash: Boolean get() = videoStreams.isNotEmpty() && audioStreams.isNotEmpty()

    private fun codecRank(codecid: Int): Int = when (codecid) {
        7 -> 0
        12 -> 1
        13 -> 2
        else -> 3
    }
}

data class PlayQuality(val id: Int, val label: String)

fun qualityLabel(id: Int): String = when (id) {
    127 -> "8K 超高清"
    126 -> "杜比视界"
    125 -> "HDR 真彩"
    120 -> "4K 超清"
    116 -> "1080P 60帧"
    112 -> "1080P+ 高码率"
    80 -> "1080P 高清"
    74 -> "720P 60帧"
    64 -> "720P 高清"
    32 -> "480P 清晰"
    16 -> "360P 流畅"
    6 -> "240P 极速"
    else -> "清晰度 $id"
}

// ---------- 弹幕 ----------

data class DanmakuItem(
    val timeMs: Long,
    val mode: Int,
    val color: Int,
    val text: String,
    val lane: Int = 0,
)

data class PlaybackHistory(
    val title: String,
    val pageTitle: String,
    val seasonTitle: String = "",
    val episodeTitle: String = "",
)

// ---------- 设置 ----------

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val danmakuEnabled: Boolean = true,
    val autoNext: Boolean = true,
    val reduceVisualEffects: Boolean = false,
)
