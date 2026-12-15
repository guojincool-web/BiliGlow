package com.itoseo.biliglow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.itos.coui.shape.CouiShape
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.data.CommentEmote
import com.itoseo.biliglow.data.CommentItem
import com.itoseo.biliglow.data.CommentLink
import com.itoseo.biliglow.data.CommentMention
import com.itoseo.biliglow.data.CommentPicture

/**
 * 评论卡片，视频详情和回复页共用。
 * 传入 [onClick] 后整行可点击，用于进入回复列表。
 */
@Composable
fun CommentRow(
    comment: CommentItem,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLike: (() -> Unit)? = null,
    onReply: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onAuthorClick: (() -> Unit)? = null,
    onMentionClick: ((CommentMention) -> Unit)? = null,
    onLinkClick: ((CommentLink) -> Unit)? = null,
    showReplyPreview: Boolean = false,
    likeBusy: Boolean = false,
) {
    val colors = CouiTheme.colorScheme
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    val rowModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(rowModifier)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Avatar(
            url = comment.avatar,
            name = comment.author,
            size = 34.dp,
            modifier = if (onAuthorClick != null) {
                Modifier.clickable { onAuthorClick() }
            } else {
                Modifier
            },
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CouiText(
                    modifier = if (onAuthorClick != null) {
                        Modifier
                            .clip(CouiCapsuleShape)
                            .clickable { onAuthorClick() }
                    } else {
                        Modifier
                    },
                    text = comment.author.ifBlank { "匿名用户" },
                    kind = CouiTextKind.ItemTitle,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (comment.isUp) {
                    Box(
                        modifier = Modifier
                            .clip(CouiCapsuleShape)
                            .background(colors.accent)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    ) {
                        BasicText(
                            text = "UP",
                            style = TextStyle(
                                color = colors.onAccent,
                                fontSize = TextUnit(9f, TextUnitType.Sp),
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
            val hasRichText = (comment.emotes.isNotEmpty() &&
                comment.emotes.keys.any { it.isNotEmpty() && comment.message.contains(it) }) ||
                (comment.mentions.any { it.name.isNotBlank() && comment.message.contains("@${it.name}") }) ||
                (comment.links.any { it.key.isNotBlank() && comment.message.contains(it.key) })
            if (hasRichText) {
                CommentRichText(
                    message = comment.message,
                    emotes = comment.emotes,
                    mentions = comment.mentions,
                    links = comment.links,
                    onMentionClick = onMentionClick,
                    onLinkClick = onLinkClick,
                )
            } else {
                CouiText(
                    text = comment.message,
                    kind = CouiTextKind.ItemSummary,
                    color = colors.onSurface,
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                )
            }
            val unmatchedLinks = comment.links.filter {
                it.key.isNotBlank() && !comment.message.contains(it.key)
            }
            if (unmatchedLinks.isNotEmpty() && onLinkClick != null) {
                CommentLinkChips(
                    links = unmatchedLinks,
                    onLinkClick = onLinkClick,
                )
            }
            if (comment.pictures.isNotEmpty()) {
                CommentPictureGrid(
                    pictures = comment.pictures,
                    onPictureClick = { viewerIndex = it },
                )
            }
            if (showReplyPreview && comment.previewReplies.isNotEmpty()) {
                CommentReplyPreviewBlock(
                    replies = comment.previewReplies,
                    replyCount = comment.replyCount,
                    onClick = onReply ?: onClick,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CouiText(
                    text = formatDateTime(comment.ctime * 1000L),
                    kind = CouiTextKind.GroupFooter,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                Row(
                    modifier = if (onLike != null) {
                        Modifier
                            .clip(CouiCapsuleShape)
                            .clickable(enabled = !likeBusy) { onLike() }
                            .padding(horizontal = 3.dp, vertical = 3.dp)
                    } else {
                        Modifier
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    AppIcon(
                        icon = if (comment.liked) AppIcons.ThumbUpFilled else AppIcons.ThumbUp,
                        contentDescription = when {
                            onLike == null -> null
                            comment.liked -> "取消点赞"
                            else -> "点赞"
                        },
                        tint = if (comment.liked) colors.accent else colors.onSurfaceVariant,
                        size = 12.dp,
                    )
                    CouiText(
                        text = formatCount(comment.like.toLong()),
                        kind = CouiTextKind.GroupFooter,
                        color = if (comment.liked) colors.accent else colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (onReply != null || comment.replyCount > 0) {
                    val replyLabel = if (comment.replyCount > 0) {
                        "回复 ${formatCount(comment.replyCount.toLong())}"
                    } else {
                        "回复"
                    }
                    Row(
                        modifier = if (onReply != null) {
                            Modifier
                                .clip(CouiCapsuleShape)
                                .clickable { onReply() }
                                .padding(horizontal = 3.dp, vertical = 3.dp)
                        } else {
                            Modifier
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        AppIcon(
                            icon = AppIcons.Danmaku,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            size = 12.dp,
                        )
                        CouiText(
                            text = replyLabel,
                            kind = CouiTextKind.GroupFooter,
                            color = if (onReply != null || onClick != null) colors.accent else colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                if (onDelete != null) {
                    IconBubble(
                        icon = AppIcons.Delete,
                        contentDescription = "删除评论",
                        onClick = onDelete,
                        size = 22.dp,
                        iconSize = 13.dp,
                        tint = colors.onSurfaceVariant,
                        background = Color.Transparent,
                    )
                }
            }
        }
    }
    viewerIndex?.let { index ->
        CommentPictureViewer(
            pictures = comment.pictures,
            initialIndex = index,
            onDismiss = { viewerIndex = null },
        )
    }
}

@Composable
internal fun CommentRichText(
    message: String,
    emotes: Map<String, CommentEmote>,
    mentions: List<CommentMention> = emptyList(),
    links: List<CommentLink> = emptyList(),
    maxLines: Int = 8,
    kind: CouiTextKind = CouiTextKind.ItemSummary,
    modifier: Modifier = Modifier,
    onMentionClick: ((CommentMention) -> Unit)? = null,
    onLinkClick: ((CommentLink) -> Unit)? = null,
) {
    val colors = CouiTheme.colorScheme
    val style = rememberCouiTextStyle(kind).copy(
        color = colors.onSurface,
        textAlign = TextAlign.Start,
    )
    val builder = AnnotatedString.Builder()
    val inlineContent = mutableMapOf<String, InlineTextContent>()
    val tokens = buildList {
        emotes.forEach { (text, emote) ->
            if (text.isNotBlank()) add(RichCommentToken(text, RichCommentTokenKind.Emote, emote = emote))
        }
        mentions.forEach { mention ->
            if (mention.name.isNotBlank()) {
                add(
                    RichCommentToken(
                        "@${mention.name}",
                        RichCommentTokenKind.Mention,
                        mention = mention,
                    ),
                )
            }
        }
        links.forEach { link ->
            if (link.key.isNotBlank()) {
                add(RichCommentToken(link.key, RichCommentTokenKind.Link, link = link))
            }
        }
    }.sortedByDescending { it.text.length }
    val tokensByFirstChar = tokens.groupBy { it.text.first() }
    val mentionStyle = TextLinkStyles(style = SpanStyle(color = colors.accent))
    val linkStyle = TextLinkStyles(
        style = SpanStyle(color = colors.accent, textDecoration = TextDecoration.Underline),
    )
    var index = 0
    var textStart = 0
    var inlineIndex = 0
    while (index < message.length) {
        val token = tokensByFirstChar[message[index]]?.firstOrNull {
            message.startsWith(it.text, index)
        }
        if (token == null) {
            index += 1
            continue
        }
        if (index > textStart) builder.append(message.substring(textStart, index))
        when (token.kind) {
            RichCommentTokenKind.Emote -> {
                val emote = token.emote ?: error("emote token without emote")
                val id = "comment_emote_${inlineIndex++}"
                val size = if (emote.size >= 2) 26.sp else 18.sp
                val placeholder = Placeholder(
                    width = size,
                    height = size,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                )
                builder.appendInlineContent(id, token.text)
                inlineContent[id] = InlineTextContent(placeholder) {
                    AsyncImage(
                        model = emote.url,
                        contentDescription = emote.text,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            RichCommentTokenKind.Mention -> {
                val mention = token.mention
                val start = builder.length
                builder.append(token.text)
                if (mention != null && onMentionClick != null) {
                    builder.addLink(
                        LinkAnnotation.Clickable(
                            tag = "mention_${mention.mid}_$index",
                            styles = mentionStyle,
                            linkInteractionListener = LinkInteractionListener { onMentionClick(mention) },
                        ),
                        start,
                        builder.length,
                    )
                }
            }

            RichCommentTokenKind.Link -> {
                val link = token.link
                val start = builder.length
                builder.append(token.text)
                if (link != null && onLinkClick != null) {
                    builder.addLink(
                        LinkAnnotation.Clickable(
                            tag = "link_$index",
                            styles = linkStyle,
                            linkInteractionListener = LinkInteractionListener { onLinkClick(link) },
                        ),
                        start,
                        builder.length,
                    )
                }
            }
        }
        index += token.text.length
        textStart = index
    }
    if (textStart < message.length) builder.append(message.substring(textStart))
    BasicText(
        text = builder.toAnnotatedString(),
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        inlineContent = inlineContent,
        modifier = modifier,
    )
}

private enum class RichCommentTokenKind {
    Emote,
    Mention,
    Link,
}

private data class RichCommentToken(
    val text: String,
    val kind: RichCommentTokenKind,
    val emote: CommentEmote? = null,
    val mention: CommentMention? = null,
    val link: CommentLink? = null,
)

@Composable
private fun CommentLinkChips(
    links: List<CommentLink>,
    onLinkClick: (CommentLink) -> Unit,
) {
    val colors = CouiTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        links.forEach { link ->
            Row(
                modifier = Modifier
                    .clip(CouiShape(14.dp, 2f))
                    .background(colors.container)
                    .clickable { onLinkClick(link) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                AppIcon(
                    icon = AppIcons.OpenInNew,
                    contentDescription = null,
                    tint = colors.accent,
                    size = 13.dp,
                )
                CouiText(
                    text = link.title.ifBlank { link.key.ifBlank { link.url } },
                    kind = CouiTextKind.GroupFooter,
                    color = colors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CommentReplyPreviewBlock(
    replies: List<CommentItem>,
    replyCount: Int,
    onClick: (() -> Unit)?,
) {
    val colors = CouiTheme.colorScheme
    val visibleReplies = replies.take(3)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CouiShape(14.dp, 2f))
            .background(colors.container)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        visibleReplies.forEach { reply ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Avatar(url = reply.avatar, name = reply.author, size = 22.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    CouiText(
                        text = reply.author.ifBlank { "匿名用户" },
                        kind = CouiTextKind.GroupFooter,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (reply.message.isNotBlank()) {
                        CommentRichText(
                            message = reply.message,
                            emotes = reply.emotes,
                            mentions = reply.mentions,
                            links = reply.links,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
        if (replyCount > visibleReplies.size) {
            CouiText(
                text = "查看全部 ${formatCount(replyCount.toLong())} 条回复",
                kind = CouiTextKind.GroupFooter,
                color = colors.accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CommentPictureGrid(
    pictures: List<CommentPicture>,
    onPictureClick: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        pictures.withIndex().chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { indexed ->
                    BiliImage(
                        url = indexed.value.url,
                        modifier = Modifier
                            .size(82.dp)
                            .clip(CouiShape(12.dp, 2f))
                            .clickable { onPictureClick(indexed.index) },
                        shape = CouiShape(12.dp, 2f),
                        resizeSpec = "@320w.webp",
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentPictureViewer(
    pictures: List<CommentPicture>,
    initialIndex: Int,
    onDismiss: () -> Unit,
) {
    if (pictures.isEmpty()) return
    var index by remember(pictures, initialIndex) {
        mutableStateOf(initialIndex.coerceIn(0, pictures.lastIndex))
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            BiliImage(
                url = pictures[index].url,
                modifier = Modifier.fillMaxSize(),
                shape = RectangleShape,
                contentScale = ContentScale.Fit,
                resizeSpec = "@1080w.webp",
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(20.dp),
            ) {
                IconBubble(
                    icon = AppIcons.Close,
                    contentDescription = "关闭图片",
                    onClick = onDismiss,
                    size = 38.dp,
                    iconSize = 20.dp,
                    tint = Color.White,
                    background = Color.Black.copy(alpha = 0.45f),
                )
            }
            if (pictures.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    IconBubble(
                        icon = AppIcons.Back,
                        contentDescription = "上一张",
                        onClick = { index = (index - 1 + pictures.size) % pictures.size },
                        size = 36.dp,
                        iconSize = 18.dp,
                        tint = Color.White,
                        background = Color.Black.copy(alpha = 0.45f),
                    )
                    Box(
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.55f), CouiCapsuleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        BasicText(
                            text = "${index + 1} / ${pictures.size}",
                            style = TextStyle(color = Color.White, fontSize = 13.sp),
                        )
                    }
                    IconBubble(
                        icon = AppIcons.Next,
                        contentDescription = "下一张",
                        onClick = { index = (index + 1) % pictures.size },
                        size = 36.dp,
                        iconSize = 18.dp,
                        tint = Color.White,
                        background = Color.Black.copy(alpha = 0.45f),
                    )
                }
            }
        }
    }
}
