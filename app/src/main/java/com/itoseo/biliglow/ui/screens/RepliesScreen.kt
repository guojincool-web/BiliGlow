package com.itoseo.biliglow.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Scaffold
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowApplication
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.data.CommentItem
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.CommentComposerBar
import com.itoseo.biliglow.ui.components.CommentRow
import com.itoseo.biliglow.ui.components.ConfirmDialog
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.ErrorCard
import com.itoseo.biliglow.ui.components.SecondaryButton
import com.itoseo.biliglow.ui.components.formatCount
import com.itoseo.biliglow.ui.components.openCommentUrl
import com.itoseo.biliglow.ui.components.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun RepliesScreen(
    vm: BiliGlowViewModel,
    aid: Long,
    rootRpid: Long,
    ownerMid: Long,
    root: CommentItem,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as BiliGlowApplication).graph.repository
    }
    val scope = rememberCoroutineScope()
    val session by vm.session.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var rootComment by remember(root.rpid) { mutableStateOf(root) }
    var replies by remember { mutableStateOf(emptyList<CommentItem>()) }
    var total by remember { mutableIntStateOf(root.replyCount) }
    var page by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var moreError by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var draft by rememberSaveable { mutableStateOf("") }
    var replyImages by remember { mutableStateOf(emptyList<Uri>()) }
    var sending by remember { mutableStateOf(false) }
    var liking by remember { mutableStateOf(emptySet<Long>()) }
    var pendingDelete by remember { mutableStateOf<CommentItem?>(null) }
    var replyTarget by remember { mutableStateOf<CommentItem?>(null) }
    var composerFocusKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(aid, rootRpid, refreshNonce, session?.mid) {
        loading = true
        error = null
        moreError = null
        replies = emptyList()
        page = 1
        total = root.replyCount
        try {
            val result = repository.replies(
                aid = aid,
                root = rootRpid,
                page = 1,
                ownerMid = ownerMid,
                useCookies = session != null,
            )
            replies = result.items
            total = result.total
            rootComment = rootComment.copy(replyCount = result.total)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            error = throwable.message ?: "回复加载失败"
        } finally {
            loading = false
        }
    }

    fun loadMore() {
        if (loading || loadingMore) return
        if (replies.size >= total) return
        val next = page + 1
        loadingMore = true
        moreError = null
        scope.launch {
            try {
                val result = repository.replies(
                    aid = aid,
                    root = rootRpid,
                    page = next,
                    ownerMid = ownerMid,
                    useCookies = session != null,
                )
                val existing = replies.map { it.rpid }.toMutableSet()
                replies = replies + result.items.filter { existing.add(it.rpid) }
                total = result.total
                page = next
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                moreError = throwable.message ?: "加载回复失败"
            } finally {
                loadingMore = false
            }
        }
    }

    fun beginReply(target: CommentItem?) {
        if (session == null) {
            onOpen(AppRoute.Login)
            return
        }
        replyTarget = target
        composerFocusKey += 1
    }

    fun submitReply() {
        val currentSession = session
        if (currentSession == null) {
            onOpen(AppRoute.Login)
            return
        }
        val message = draft.trim()
        if (message.isEmpty() || sending) return
        val target = replyTarget
        sending = true
        scope.launch {
            try {
                val uploaded = replyImages.map { repository.uploadCommentImage(context, it) }
                val result = repository.addComment(
                    aid = aid,
                    message = message,
                    root = rootRpid,
                    parent = target?.rpid ?: rootRpid,
                    ownerMid = ownerMid,
                    pictures = uploaded,
                )
                val created = result.comment?.let { serverComment ->
                    if (serverComment.pictures.isEmpty() && uploaded.isNotEmpty()) {
                        serverComment.copy(pictures = uploaded)
                    } else {
                        serverComment
                    }
                } ?: if (result.rpid > 0L) {
                    CommentItem(
                        rpid = result.rpid,
                        author = currentSession.name,
                        avatar = currentSession.face,
                        message = message,
                        like = 0,
                        ctime = System.currentTimeMillis() / 1000L,
                        isUp = ownerMid == currentSession.mid,
                        replyCount = 0,
                        mid = currentSession.mid,
                        pictures = uploaded,
                    )
                } else {
                    null
                }
                if (created != null) {
                    replies = replies + created
                    total += 1
                    rootComment = rootComment.copy(replyCount = total)
                } else {
                    refreshNonce += 1
                }
                draft = ""
                replyImages = emptyList()
                replyTarget = null
                focusManager.clearFocus()
                keyboard?.hide()
                vm.refreshComments()
                toast(context, "回复已发布")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                toast(context, throwable.message ?: "回复发布失败")
            } finally {
                sending = false
            }
        }
    }

    fun toggleLike(target: CommentItem) {
        if (session == null) {
            onOpen(AppRoute.Login)
            return
        }
        if (target.rpid in liking) return
        val isRoot = target.rpid == rootComment.rpid
        val source = if (isRoot) {
            rootComment
        } else {
            replies.firstOrNull { it.rpid == target.rpid } ?: return
        }
        val targetLiked = !source.liked
        val previous = source
        liking = liking + source.rpid
        val updated = source.copy(
            liked = targetLiked,
            like = (source.like + if (targetLiked) 1 else -1).coerceAtLeast(0),
        )
        if (isRoot) {
            rootComment = updated
        } else {
            replies = replies.map { if (it.rpid == source.rpid) updated else it }
        }
        scope.launch {
            try {
                repository.likeComment(aid, source.rpid, targetLiked)
                if (isRoot) vm.refreshComments()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                if (isRoot) {
                    rootComment = previous
                } else {
                    replies = replies.map { if (it.rpid == source.rpid) previous else it }
                }
                toast(context, throwable.message ?: "点赞失败")
            } finally {
                liking = liking - source.rpid
            }
        }
    }

    fun canDelete(target: CommentItem): Boolean {
        val currentSession = session ?: return false
        return target.mid == currentSession.mid || ownerMid == currentSession.mid
    }

    fun deleteTarget(target: CommentItem) {
        pendingDelete = null
        scope.launch {
            try {
                repository.deleteComment(aid, target.rpid)
                if (target.rpid == rootComment.rpid) {
                    vm.refreshComments()
                    toast(context, "评论已删除")
                    onBack()
                } else {
                    if (replyTarget?.rpid == target.rpid) replyTarget = null
                    refreshNonce += 1
                    vm.refreshComments()
                    toast(context, "回复已删除")
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                toast(context, throwable.message ?: "删除失败")
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(rememberCouiImeInsets()),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "评论回复",
                onBack = onBack,
            )
        },
        bottomBar = {
            val target = replyTarget
            CommentComposerBar(
                draft = draft,
                onDraftChange = { draft = it },
                placeholder = if (target != null) {
                    "输入回复内容"
                } else {
                    "回复 @${rootComment.author.ifBlank { "匿名用户" }}"
                },
                loginPrompt = "登录后回复",
                sendContentDescription = "发送回复",
                loggedIn = session != null,
                sending = sending,
                onSend = { submitReply() },
                onLogin = { onOpen(AppRoute.Login) },
                replyToName = target?.author,
                onCancelReply = { replyTarget = null },
                focusRequestKey = composerFocusKey,
                images = replyImages,
                onImagesPicked = { uris ->
                    replyImages = (replyImages + uris).take(9)
                },
                onRemoveImage = { uri ->
                    replyImages = replyImages.filterNot { it == uri }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 28.dp,
            ),
        ) {
            item(key = "root") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CommentRow(
                        comment = rootComment,
                        onLike = { toggleLike(rootComment) },
                        onReply = { beginReply(null) },
                        onDelete = if (canDelete(rootComment)) {
                            { pendingDelete = rootComment }
                        } else {
                            null
                        },
                        onAuthorClick = if (rootComment.mid > 0L) {
                            {
                                onOpen(
                                    AppRoute.Space(
                                        rootComment.mid,
                                        rootComment.author,
                                        rootComment.avatar,
                                    ),
                                )
                            }
                        } else {
                            null
                        },
                        onMentionClick = { mention ->
                            onOpen(
                                AppRoute.Space(
                                    mention.mid,
                                    mention.name,
                                    mention.avatar,
                                ),
                            )
                        },
                        onLinkClick = { link ->
                            openCommentUrl(
                                url = link.url,
                                context = context,
                                onOpenVideo = { bvid -> onOpen(AppRoute.Video(bvid)) },
                                onError = { toast(context, "无法打开链接") },
                            )
                        },
                        likeBusy = rootComment.rpid in liking,
                    )
                    Divider(
                        startIndent = 16.dp,
                        endIndent = 16.dp,
                        color = CouiTheme.colorScheme.outlineVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CouiText(
                            text = "全部回复",
                            kind = CouiTextKind.ItemTitle,
                            color = CouiTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Start,
                        )
                        if (total > 0) {
                            CouiText(
                                text = "共 ${formatCount(total.toLong())} 条",
                                kind = CouiTextKind.GroupFooter,
                                color = CouiTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            when {
                loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CouiText(
                                text = "正在加载回复…",
                                kind = CouiTextKind.GroupFooter,
                                color = CouiTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
                error != null -> {
                    item(key = "error") {
                        Box(Modifier.padding(16.dp)) {
                            ErrorCard(
                                message = error ?: "回复加载失败",
                                onRetry = { refreshNonce += 1 },
                            )
                        }
                    }
                }
                replies.isEmpty() -> {
                    item(key = "empty") {
                        EmptyState(
                            icon = AppIcons.Danmaku,
                            title = "还没有回复",
                            description = "这条评论暂时没有人回复。",
                        )
                    }
                }
                else -> {
                    items(replies, key = { "reply_${it.rpid}" }) { reply ->
                        CommentRow(
                            comment = reply,
                            onLike = { toggleLike(reply) },
                            onReply = { beginReply(reply) },
                            onDelete = if (canDelete(reply)) {
                                { pendingDelete = reply }
                            } else {
                                null
                            },
                            onAuthorClick = if (reply.mid > 0L) {
                                {
                                    onOpen(
                                        AppRoute.Space(
                                            reply.mid,
                                            reply.author,
                                            reply.avatar,
                                        ),
                                    )
                                }
                            } else {
                                null
                            },
                            onMentionClick = { mention ->
                                onOpen(
                                    AppRoute.Space(
                                        mention.mid,
                                        mention.name,
                                        mention.avatar,
                                    ),
                                )
                            },
                            onLinkClick = { link ->
                                openCommentUrl(
                                    url = link.url,
                                    context = context,
                                    onOpenVideo = { bvid -> onOpen(AppRoute.Video(bvid)) },
                                    onError = { toast(context, "无法打开链接") },
                                )
                            },
                            likeBusy = reply.rpid in liking,
                        )
                    }
                    item(key = "more") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                moreError != null -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CouiText(
                                            text = moreError ?: "加载回复失败",
                                            kind = CouiTextKind.GroupFooter,
                                            color = CouiTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            modifier = Modifier.weight(1f),
                                            textAlign = TextAlign.Start,
                                        )
                                        SecondaryButton(
                                            text = "重试",
                                            onClick = { loadMore() },
                                        )
                                    }
                                }
                                replies.size < total -> {
                                    SecondaryButton(
                                        text = if (loadingMore) "正在加载回复…" else "加载更多回复",
                                        onClick = { loadMore() },
                                        enabled = !loadingMore,
                                    )
                                }
                                else -> {
                                    CouiText(
                                        text = "已显示全部回复",
                                        kind = CouiTextKind.GroupFooter,
                                        color = CouiTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    pendingDelete?.let { target ->
        val deletingRoot = target.rpid == rootComment.rpid
        ConfirmDialog(
            visible = true,
            title = if (deletingRoot) "删除评论" else "删除回复",
            message = if (deletingRoot) {
                "删除后无法恢复，确定删除这条评论吗？"
            } else {
                "删除后无法恢复，确定删除这条回复吗？"
            },
            confirmText = "删除",
            onConfirm = { deleteTarget(target) },
            onDismiss = { pendingDelete = null },
        )
    }
}
