package com.itoseo.biliglow.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri

private val bvidPattern = Regex("BV[0-9A-Za-z]{10}")

fun openCommentUrl(
    url: String,
    context: Context,
    onOpenVideo: (String) -> Unit,
    onError: () -> Unit,
) {
    val bvid = bvidPattern.find(url)?.value
    if (bvid != null) {
        onOpenVideo(bvid)
        return
    }
    val parsed = runCatching { Uri.parse(url) }.getOrNull()
    if (parsed == null) {
        onError()
        return
    }
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, parsed).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.onFailure {
        onError()
    }
}
