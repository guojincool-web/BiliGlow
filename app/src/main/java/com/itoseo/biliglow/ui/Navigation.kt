package com.itoseo.biliglow.ui

import com.itoseo.biliglow.data.HistoryEntry

/** 继续观看入口：已接近尾声的条目从头播放，其余条目回到上次进度。 */
fun openHistoryEntry(entry: HistoryEntry, onOpen: (AppRoute) -> Unit) {
    val nearEnd = entry.durationMs > 0L && entry.positionMs >= entry.durationMs - 1_500L
    val start = if (nearEnd) 0L else entry.positionMs
    if (entry.epId > 0L && entry.seasonId > 0L) {
        onOpen(
            AppRoute.BangumiPlayer(
                seasonId = entry.seasonId,
                epId = entry.epId,
                cid = entry.cid,
                title = entry.title,
                cover = entry.cover,
                startPositionMs = start,
            ),
        )
    } else if (entry.bvid.isNotBlank()) {
        onOpen(
            AppRoute.Player(
                bvid = entry.bvid,
                cid = entry.cid,
                title = entry.title,
                cover = entry.cover,
                ownerName = entry.ownerName,
                aid = entry.aid,
                pageIndex = entry.pageIndex,
                totalPages = entry.totalPages,
                startPositionMs = start,
            ),
        )
    }
}
