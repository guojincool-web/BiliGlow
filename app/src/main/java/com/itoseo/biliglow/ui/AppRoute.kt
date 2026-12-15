package com.itoseo.biliglow.ui

import com.itoseo.biliglow.data.CommentItem

sealed interface AppRoute {
    data object Search : AppRoute
    data object Login : AppRoute
    data class Video(
        val bvid: String,
        val title: String = "",
        val cover: String = "",
    ) : AppRoute
    data class Replies(
        val aid: Long,
        val rootRpid: Long,
        val ownerMid: Long,
        val root: CommentItem,
    ) : AppRoute
    data class Player(
        val bvid: String,
        val cid: Long,
        val title: String,
        val cover: String,
        val ownerName: String = "",
        val aid: Long = 0L,
        val pageIndex: Int = 1,
        val totalPages: Int = 1,
        val startPositionMs: Long = 0L,
        val startFullscreen: Boolean = false,
    ) : AppRoute
    data class Bangumi(
        val seasonId: Long,
        val title: String = "",
        val cover: String = "",
    ) : AppRoute
    data class BangumiPlayer(
        val seasonId: Long,
        val epId: Long,
        val cid: Long,
        val title: String,
        val cover: String,
        val startPositionMs: Long = 0L,
    ) : AppRoute
    data class Space(
        val mid: Long,
        val name: String = "",
        val face: String = "",
    ) : AppRoute
    data object History : AppRoute
    data object Favorites : AppRoute
    data class FavoriteFolder(val mediaId: Long, val title: String) : AppRoute
    data object Following : AppRoute
    data object WatchLater : AppRoute
    data object Settings : AppRoute
    data object About : AppRoute
}
