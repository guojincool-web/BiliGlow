package com.itoseo.biliglow.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Scaffold
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowApplication
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.data.CommentItem
import com.itoseo.biliglow.data.FavoriteFolder
import com.itoseo.biliglow.data.HistoryEntry
import com.itoseo.biliglow.data.VideoDetail
import com.itoseo.biliglow.data.VideoItem
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcon
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.Avatar
import com.itoseo.biliglow.ui.components.BiliImage
import com.itoseo.biliglow.ui.components.CommentComposerBar
import com.itoseo.biliglow.ui.components.CommentRow
import com.itoseo.biliglow.ui.components.ConfirmDialog
import com.itoseo.biliglow.ui.components.DurationBadge
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.ErrorCard
import com.itoseo.biliglow.ui.components.GlassCard
import com.itoseo.biliglow.ui.components.InlineVideoPlayer
import com.itoseo.biliglow.ui.components.NewFavoriteFolderDialog
import com.itoseo.biliglow.ui.components.PrimaryButton
import com.itoseo.biliglow.ui.components.SecondaryButton
import com.itoseo.biliglow.ui.components.SkeletonBox
import com.itoseo.biliglow.ui.components.TopBarIconButton
import com.itoseo.biliglow.ui.components.VideoRowCard
import com.itoseo.biliglow.ui.components.formatCount
import com.itoseo.biliglow.ui.components.formatDate
import com.itoseo.biliglow.ui.components.formatDateTime
import com.itoseo.biliglow.ui.components.formatDurationMs
import com.itoseo.biliglow.ui.components.formatDurationSeconds
import com.itoseo.biliglow.ui.components.pressScaleClickable
import com.itoseo.biliglow.ui.components.openCommentUrl
import com.itoseo.biliglow.ui.components.shareText
import com.itoseo.biliglow.ui.components.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun VideoDetailScreen(
    bvid: String,
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as BiliGlowApplication).graph.repository
    }
    val history by vm.history.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val commentsRevision by vm.commentsRevision.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    var detail by remember { mutableStateOf<VideoDetail?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedCid by rememberSaveable { mutableLongStateOf(0L) }
    var liked by rememberSaveable { mutableStateOf(false) }
    var coined by rememberSaveable { mutableStateOf(false) }
    var favorited by rememberSaveable { mutableStateOf(false) }
    var followed by rememberSaveable { mutableStateOf(false) }
    var likeCount by remember { mutableLongStateOf(0L) }
    var coinCount by remember { mutableLongStateOf(0L) }
    var favoriteCount by remember { mutableLongStateOf(0L) }
    var favoriteFolders by remember { mutableStateOf(emptyList<FavoriteFolder>()) }
    var favoriteFoldersLoading by remember { mutableStateOf(false) }
    var favoriteDialogVisible by remember { mutableStateOf(false) }
    var selectedFavoriteFolder by remember { mutableStateOf<Long?>(null) }
    var newFolderDialogVisible by remember { mutableStateOf(false) }
    var newFolderTitle by rememberSaveable { mutableStateOf("") }
    var newFolderPrivacy by rememberSaveable { mutableStateOf(true) }
    var creatingFolder by remember { mutableStateOf(false) }
    var descExpanded by rememberSaveable { mutableStateOf(false) }
    var inlineActive by remember { mutableStateOf(false) }
    var inlineStartPositionMs by remember { mutableLongStateOf(0L) }
    var initialPageResolved by remember(detail?.bvid) { mutableStateOf(false) }
    var commentSort by rememberSaveable { mutableIntStateOf(3) }
    var commentSortMenuOpen by remember { mutableStateOf(false) }

    var comments by remember { mutableStateOf(emptyList<CommentItem>()) }
    var commentTotal by remember { mutableIntStateOf(0) }
    var commentsNextCursor by remember { mutableLongStateOf(0L) }
    var commentsEnded by remember { mutableStateOf(true) }
    var commentsLoading by remember { mutableStateOf(true) }
    var commentsLoadingMore by remember { mutableStateOf(false) }
    var commentsError by remember { mutableStateOf<String?>(null) }
    var commentsMoreError by remember { mutableStateOf<String?>(null) }
    var commentsNonce by remember { mutableIntStateOf(0) }
    var commentDraft by rememberSaveable { mutableStateOf("") }
    var commentImages by remember { mutableStateOf(emptyList<Uri>()) }
    var commentSending by remember { mutableStateOf(false) }
    var commentLiking by remember { mutableStateOf(emptySet<Long>()) }
    var pendingDeleteComment by remember { mutableStateOf<CommentItem?>(null) }

    var related by remember { mutableStateOf(emptyList<VideoItem>()) }
    var relatedLoading by remember { mutableStateOf(true) }
    var relatedError by remember { mutableStateOf<String?>(null) }
    var relatedNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(bvid, reloadNonce) {
        loading = true
        error = null
        try {
            val loaded = repository.videoDetail(bvid)
            detail = loaded
            likeCount = loaded.stats.like
            coinCount = loaded.stats.coin
            favoriteCount = loaded.stats.favorite
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            if (detail == null) error = throwable.message ?: "视频加载失败"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(detail?.bvid, session?.mid, reloadNonce) {
        val d = detail ?: return@LaunchedEffect
        val user = session
        if (user == null) {
            liked = false
            coined = false
            favorited = false
            followed = false
            favoriteFolders = emptyList()
            return@LaunchedEffect
        }
        try {
            val relation = repository.videoRelation(d.bvid)
            if (detail?.aid == d.aid) {
                liked = relation.liked
                coined = relation.coined
                favorited = relation.favorite
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Throwable) {
        }
        try {
            val following = repository.isFollowing(d.owner.mid)
            if (detail?.aid == d.aid) followed = following
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Throwable) {
        }
        try {
            val folders = repository.favoriteFolders(user.mid, d.aid)
            if (detail?.aid == d.aid) favoriteFolders = folders
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Throwable) {
        }
    }

    LaunchedEffect(detail?.aid, commentsNonce, commentSort, session?.mid, commentsRevision) {
        val d = detail ?: return@LaunchedEffect
        commentsLoading = true
        commentsError = null
        commentsMoreError = null
        comments = emptyList()
        commentTotal = 0
        commentsNextCursor = 0L
        commentsEnded = true
        try {
            val page = repository.comments(
                aid = d.aid,
                mode = commentSort,
                cursor = 0L,
                ownerMid = d.owner.mid,
                useCookies = session != null,
            )
            if (detail?.aid == d.aid) {
                comments = page.items
                commentTotal = page.total
                commentsNextCursor = page.nextCursor
                commentsEnded = page.ended
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            if (detail?.aid == d.aid) commentsError = throwable.message ?: "评论加载失败"
        } finally {
            if (detail?.aid == d.aid) commentsLoading = false
        }
    }

    LaunchedEffect(detail?.bvid, relatedNonce) {
        val d = detail ?: return@LaunchedEffect
        relatedLoading = true
        relatedError = null
        try {
            val items = repository.relatedVideos(d.bvid)
            if (detail?.bvid == d.bvid) related = items
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            if (detail?.bvid == d.bvid) relatedError = throwable.message ?: "相关推荐加载失败"
        } finally {
            if (detail?.bvid == d.bvid) relatedLoading = false
        }
    }

    val resume: HistoryEntry? = detail?.let { d ->
        history.firstOrNull { entry ->
            entry.bvid == bvid &&
                d.pages.any { it.cid == entry.cid } &&
                entry.positionMs > 5_000L &&
                entry.durationMs > 10_000L &&
                entry.positionMs < entry.durationMs - 3_000L
        }
    }

    LaunchedEffect(detail?.bvid, resume?.cid) {
        val d = detail ?: return@LaunchedEffect
        if (initialPageResolved) return@LaunchedEffect
        val resumePage = resume?.let { entry -> d.pages.firstOrNull { it.cid == entry.cid } }
        val target = resumePage ?: d.pages.firstOrNull()
        if (target != null) {
            selectedCid = target.cid
            initialPageResolved = true
        }
    }

    fun resumeEntryFor(cid: Long): HistoryEntry? =
        history.firstOrNull { entry ->
            entry.bvid == bvid &&
                entry.cid == cid &&
                entry.positionMs > 5_000L &&
                entry.durationMs > 10_000L &&
                entry.positionMs < entry.durationMs - 3_000L
        }

    fun openRoute(route: AppRoute) {
        if (inlineActive) inlineActive = false
        onOpen(route)
    }

    fun shareCurrent() {
        val d = detail ?: return
        context.shareText(
            text = "【${d.title}】 https://www.bilibili.com/video/${d.bvid}",
            title = "分享视频",
        )
    }

    fun startInline(startOver: Boolean) {
        val d = detail ?: return
        val pages = d.pages
        if (pages.isEmpty()) return
        val page = pages.firstOrNull { it.cid == selectedCid } ?: pages.first()
        selectedCid = page.cid
        inlineStartPositionMs = if (startOver) 0L else resumeEntryFor(page.cid)?.positionMs ?: 0L
        inlineActive = true
    }

    fun toggleLike() {
        val d = detail ?: return
        if (session == null) {
            openRoute(AppRoute.Login)
            return
        }
        val target = !liked
        val wasLiked = liked
        liked = target
        likeCount = (likeCount + if (target) 1 else -1).coerceAtLeast(0L)
        scope.launch {
            try {
                repository.like(d.aid, target)
                toast(context, if (target) "已点赞" else "已取消点赞")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                liked = wasLiked
                likeCount = (likeCount + if (target) -1 else 1).coerceAtLeast(0L)
                toast(context, throwable.message ?: "点赞失败")
            }
        }
    }

    fun coinOnce() {
        val d = detail ?: return
        if (session == null) {
            openRoute(AppRoute.Login)
            return
        }
        if (coined) {
            toast(context, "已经投过币了")
            return
        }
        scope.launch {
            try {
                repository.coin(d.aid)
                coined = true
                coinCount += 1
                toast(context, "投币成功")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                toast(context, throwable.message ?: "投币失败")
            }
        }
    }

    fun toggleFollow() {
        val d = detail ?: return
        if (session == null) {
            openRoute(AppRoute.Login)
            return
        }
        val target = !followed
        followed = target
        scope.launch {
            try {
                repository.follow(d.owner.mid, target)
                toast(context, if (target) "已关注" else "已取消关注")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                followed = !target
                toast(context, throwable.message ?: "关注操作失败")
            }
        }
    }

    fun addFavoriteFolder(folderId: Long) {
        val d = detail ?: return
        val folderName = favoriteFolders.firstOrNull { it.mediaId == folderId }?.title.orEmpty()
        val wasFavorited = favorited
        favoriteDialogVisible = false
        selectedFavoriteFolder = null
        scope.launch {
            try {
                repository.addFavorite(d.aid, folderId)
                favorited = true
                if (!wasFavorited) favoriteCount += 1
                favoriteFolders = favoriteFolders.map {
                    if (it.mediaId == folderId) it.copy(favState = true) else it
                }
                toast(context, if (folderName.isNotBlank()) "已收藏到「$folderName」" else "已收藏")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                toast(context, throwable.message ?: "收藏失败")
            }
        }
    }

    fun openFavoritePicker() {
        val user = session
        if (user == null) {
            openRoute(AppRoute.Login)
            return
        }
        if (favoriteFoldersLoading) {
            toast(context, "正在加载收藏夹…")
            return
        }
        favoriteFoldersLoading = true
        scope.launch {
            try {
                val folders = repository.favoriteFolders(user.mid, detail?.aid ?: 0L)
                favoriteFolders = folders
                selectedFavoriteFolder = null
                favoriteDialogVisible = true
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                toast(context, throwable.message ?: "收藏夹加载失败")
            } finally {
                favoriteFoldersLoading = false
            }
        }
    }

    fun cancelFavorite() {
        val d = detail ?: return
        val user = session ?: return
        favoriteDialogVisible = false
        selectedFavoriteFolder = null
        scope.launch {
            try {
                var folders = favoriteFolders
                var folderIds = folders.filter { it.favState }.map { it.mediaId }
                if (folderIds.isEmpty()) {
                    folders = repository.favoriteFolders(user.mid, d.aid)
                    favoriteFolders = folders
                    folderIds = folders.filter { it.favState }.map { it.mediaId }
                }
                if (folderIds.isEmpty()) {
                    toast(context, "没有找到收藏该视频的收藏夹")
                    return@launch
                }
                repository.removeFavorite(d.aid, folderIds)
                favorited = false
                favoriteCount = (favoriteCount - 1).coerceAtLeast(0L)
                favoriteFolders = folders.map { it.copy(favState = false) }
                toast(context, "已取消收藏")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                toast(context, throwable.message ?: "取消收藏失败")
            }
        }
    }

    fun openNewFavoriteFolderDialog() {
        newFolderTitle = ""
        newFolderPrivacy = true
        favoriteDialogVisible = false
        selectedFavoriteFolder = null
        newFolderDialogVisible = true
    }

    fun dismissNewFavoriteFolderDialog() {
        if (creatingFolder) return
        newFolderDialogVisible = false
        favoriteDialogVisible = true
    }

    fun createNewFavoriteFolder() {
        val d = detail ?: return
        val title = newFolderTitle.trim()
        if (title.isEmpty() || creatingFolder) return
        creatingFolder = true
        scope.launch {
            try {
                val folder = repository.createFavoriteFolder(
                    title = title,
                    privacy = if (newFolderPrivacy) 1 else 0,
                )
                favoriteFolders = (favoriteFolders + folder).distinctBy { it.mediaId }
                selectedFavoriteFolder = folder.mediaId
                newFolderDialogVisible = false
                favoriteDialogVisible = true
                toast(context, "收藏夹已创建")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                toast(context, throwable.message ?: "收藏夹创建失败")
            } finally {
                creatingFolder = false
            }
        }
    }

    fun addToWatchLater() {
        val d = detail ?: return
        if (session == null) {
            openRoute(AppRoute.Login)
            return
        }
        scope.launch {
            try {
                repository.addWatchLater(d.aid)
                toast(context, "已加入稍后再看")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                toast(context, throwable.message ?: "加入稍后再看失败")
            }
        }
    }

    fun loadMoreComments() {
        val d = detail ?: return
        if (commentsLoading || commentsLoadingMore) return
        if (commentsEnded) return
        val cursor = commentsNextCursor
        commentsLoadingMore = true
        commentsMoreError = null
        scope.launch {
            try {
                val page = repository.comments(
                    aid = d.aid,
                    mode = commentSort,
                    cursor = cursor,
                    ownerMid = d.owner.mid,
                    useCookies = session != null,
                )
                if (detail?.aid == d.aid) {
                    val existing = comments.map { it.rpid }.toMutableSet()
                    comments = comments + page.items.filter { existing.add(it.rpid) }
                    commentTotal = page.total
                    commentsNextCursor = page.nextCursor
                    commentsEnded = page.ended
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                if (detail?.aid == d.aid) commentsMoreError = throwable.message ?: "加载评论失败"
            } finally {
                if (detail?.aid == d.aid) commentsLoadingMore = false
            }
        }
    }

    fun openReplies(comment: CommentItem) {
        val d = detail ?: return
        openRoute(
            AppRoute.Replies(
                aid = d.aid,
                rootRpid = comment.rpid,
                ownerMid = d.owner.mid,
                root = comment,
            ),
        )
    }

    fun submitComment() {
        val d = detail ?: return
        val currentSession = session
        if (currentSession == null) {
            openRoute(AppRoute.Login)
            return
        }
        val message = commentDraft.trim()
        if (message.isEmpty() || commentSending) return
        commentSending = true
        scope.launch {
            try {
                val uploaded = commentImages.map { repository.uploadCommentImage(context, it) }
                val result = repository.addComment(
                    aid = d.aid,
                    message = message,
                    ownerMid = d.owner.mid,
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
                        isUp = d.owner.mid == currentSession.mid,
                        replyCount = 0,
                        mid = currentSession.mid,
                        pictures = uploaded,
                    )
                } else {
                    null
                }
                if (created != null) {
                    comments = listOf(created) + comments
                    commentTotal += 1
                } else {
                    commentsNonce += 1
                }
                commentDraft = ""
                commentImages = emptyList()
                focusManager.clearFocus()
                keyboard?.hide()
                toast(context, "评论已发布")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                toast(context, throwable.message ?: "评论发布失败")
            } finally {
                commentSending = false
            }
        }
    }

    fun toggleCommentLike(comment: CommentItem) {
        val currentSession = session
        if (currentSession == null) {
            openRoute(AppRoute.Login)
            return
        }
        val d = detail ?: return
        if (comment.rpid in commentLiking) return
        val targetLiked = !comment.liked
        val previousLiked = comment.liked
        val previousLike = comment.like
        commentLiking = commentLiking + comment.rpid
        comments = comments.map { item ->
            if (item.rpid == comment.rpid) {
                item.copy(
                    liked = targetLiked,
                    like = (item.like + if (targetLiked) 1 else -1).coerceAtLeast(0),
                )
            } else {
                item
            }
        }
        scope.launch {
            try {
                repository.likeComment(d.aid, comment.rpid, targetLiked)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                comments = comments.map { item ->
                    if (item.rpid == comment.rpid) {
                        item.copy(liked = previousLiked, like = previousLike)
                    } else {
                        item
                    }
                }
                toast(context, throwable.message ?: "点赞失败")
            } finally {
                commentLiking = commentLiking - comment.rpid
            }
        }
    }

    fun canDeleteComment(comment: CommentItem): Boolean {
        val currentSession = session ?: return false
        val d = detail ?: return false
        return comment.mid == currentSession.mid || d.owner.mid == currentSession.mid
    }

    fun deleteComment(target: CommentItem) {
        val d = detail ?: return
        pendingDeleteComment = null
        scope.launch {
            try {
                repository.deleteComment(d.aid, target.rpid)
                commentsNonce += 1
                toast(context, "评论已删除")
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                toast(context, throwable.message ?: "删除评论失败")
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(rememberCouiImeInsets()),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = "视频详情",
                onBack = onBack,
                actions = {
                    if (detail != null) {
                        TopBarIconButton(
                            icon = AppIcons.Clock,
                            contentDescription = "稍后再看",
                            onClick = { addToWatchLater() },
                        )
                        TopBarIconButton(
                            icon = AppIcons.Share,
                            contentDescription = "分享视频",
                            onClick = { shareCurrent() },
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (detail != null && selectedTab == 1) {
                CommentComposerBar(
                    draft = commentDraft,
                    onDraftChange = { commentDraft = it },
                    placeholder = "发一条友善的评论",
                    loggedIn = session != null,
                    sending = commentSending,
                    onSend = { submitComment() },
                    onLogin = { openRoute(AppRoute.Login) },
                    images = commentImages,
                    onImagesPicked = { uris ->
                        commentImages = (commentImages + uris).take(9)
                    },
                    onRemoveImage = { uri ->
                        commentImages = commentImages.filterNot { it == uri }
                    },
                )
            }
        },
    ) { padding ->
        when {
            loading && detail == null -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().consumeWindowInsets(padding),
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 24.dp,
                    ),
                ) {
                    item {
                        Box(Modifier.padding(horizontal = 16.dp)) {
                            SkeletonBox(
                                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                                shape = CouiShape(22.dp, 2f),
                            )
                        }
                    }
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SkeletonBox(Modifier.fillMaxWidth().height(20.dp))
                            SkeletonBox(Modifier.fillMaxWidth(0.78f).height(20.dp))
                            SkeletonBox(Modifier.fillMaxWidth(0.48f).height(12.dp))
                            Spacer(Modifier.size(4.dp))
                            SkeletonBox(Modifier.fillMaxWidth().height(44.dp), shape = CouiCapsuleShape)
                        }
                    }
                }
            }
            error != null && detail == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    ErrorCard(
                        message = error ?: "视频加载失败",
                        onRetry = { reloadNonce += 1 },
                    )
                }
            }
            detail == null -> Unit
            else -> {
                val d = detail!!
                val pages = d.pages
                val page = pages.firstOrNull { it.cid == selectedCid } ?: pages.first()
                val pageResume = resumeEntryFor(page.cid)
                val canResume = pageResume != null
                val ctaText = when {
                    canResume -> "继续播放 · ${formatDurationMs(pageResume.positionMs)}"
                    pages.size > 1 -> "播放 P${page.page}"
                    else -> "立即播放"
                }
                val meta = "${formatCount(d.stats.view)}播放 · ${formatCount(d.stats.danmaku)}弹幕 · ${formatDate(d.pubdate)}"
                val inlineHistory = HistoryEntry(
                    bvid = d.bvid,
                    aid = d.aid,
                    cid = page.cid,
                    title = d.title,
                    cover = d.cover,
                    ownerName = d.owner.name,
                    pageIndex = page.page,
                    pagePart = page.part,
                    totalPages = pages.size,
                )

                Column(Modifier.fillMaxSize().consumeWindowInsets(padding)) {
                    if (inlineActive) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = padding.calculateTopPadding() + 6.dp,
                                )
                                .aspectRatio(16f / 9f)
                                .clip(CouiShape(24.dp, 3f)),
                        ) {
                            key(page.cid) {
                                InlineVideoPlayer(
                                    bvid = d.bvid,
                                    cid = page.cid,
                                    startPositionMs = inlineStartPositionMs,
                                    historyBase = inlineHistory,
                                    onPersistHistory = { entry -> vm.persistHistory(entry) },
                                    onFullscreen = { position ->
                                        inlineActive = false
                                        onOpen(
                                            AppRoute.Player(
                                                bvid = d.bvid,
                                                cid = page.cid,
                                                title = d.title,
                                                cover = d.cover,
                                                ownerName = d.owner.name,
                                                aid = d.aid,
                                                pageIndex = page.page,
                                                totalPages = pages.size,
                                                startPositionMs = position,
                                                startFullscreen = true,
                                            ),
                                        )
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(
                            top = if (inlineActive) 6.dp else padding.calculateTopPadding() + 6.dp,
                            bottom = padding.calculateBottomPadding() + 28.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                    if (!inlineActive) {
                        item(key = "hero") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .aspectRatio(16f / 9f)
                                .clip(CouiShape(24.dp, 3f))
                                .pressScaleClickable { startInline(false) },
                        ) {
                            BiliImage(
                                url = d.cover,
                                modifier = Modifier.fillMaxSize(),
                                shape = CouiShape(24.dp, 3f),
                                resizeSpec = "@960w.webp",
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.46f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    modifier = Modifier.size(30.dp),
                                    imageVector = AppIcons.Play,
                                    contentDescription = "播放",
                                    tint = Color.White,
                                )
                            }
                            if (d.durationSec > 0) {
                                DurationBadge(
                                    text = formatDurationSeconds(d.durationSec),
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                                )
                            }
                        }
                    }
                    }

                    item(key = "title") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CouiText(
                                text = d.title,
                                kind = CouiTextKind.TopBar,
                                color = CouiTheme.colorScheme.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start,
                            )
                            CouiText(
                                text = meta,
                                kind = CouiTextKind.GroupFooter,
                                color = CouiTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                textAlign = TextAlign.Start,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressScaleClickable {
                                        openRoute(AppRoute.Space(d.owner.mid, d.owner.name, d.owner.face))
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Avatar(url = d.owner.face, name = d.owner.name, size = 36.dp)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    CouiText(
                                        text = d.owner.name.ifBlank { "未知 UP 主" },
                                        kind = CouiTextKind.ItemTitle,
                                        color = CouiTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Start,
                                    )
                                    CouiText(
                                        text = "UP 主 · 点击查看个人空间",
                                        kind = CouiTextKind.GroupFooter,
                                        color = CouiTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        textAlign = TextAlign.Start,
                                    )
                                }
                                CouiButton(
                                    onClick = { toggleFollow() },
                                    style = if (followed) CouiButtonStyle.Secondary else CouiButtonStyle.Primary,
                                ) {
                                    CouiText(
                                        text = if (followed) "已关注" else "关注",
                                        kind = CouiTextKind.Button,
                                        maxLines = 1,
                                    )
                                }
                                AppIcon(
                                    icon = AppIcons.Next,
                                    contentDescription = null,
                                    tint = CouiTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    size = 18.dp,
                                )
                            }
                            if (!inlineActive) {
                            if (resume != null && !canResume) {
                                CouiText(
                                    text = "上次在 P${resume.pageIndex} 看到 ${formatDurationMs(resume.positionMs)}，可在简介下方的分P中选择继续。",
                                    kind = CouiTextKind.GroupFooter,
                                    color = CouiTheme.colorScheme.accent,
                                    maxLines = 2,
                                    textAlign = TextAlign.Start,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PrimaryButton(
                                    text = ctaText,
                                    onClick = { startInline(false) },
                                    modifier = Modifier.weight(1f),
                                    icon = AppIcons.Play,
                                )
                                if (canResume) {
                                    SecondaryButton(
                                        text = "从头播放",
                                        onClick = { startInline(true) },
                                    )
                                }
                            }
                            }
                        }
                    }

                    if (pages.size > 1) {
                        item(key = "pages") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                CouiText(
                                    text = "分P · 共 ${pages.size} P",
                                    kind = CouiTextKind.ItemTitle,
                                    color = CouiTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    maxLines = 1,
                                    textAlign = TextAlign.Start,
                                )
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(pages, key = { "page_${it.cid}" }) { p ->
                                        val selected = p.cid == page.cid
                                        CouiButton(
                                            onClick = {
                                                selectedCid = p.cid
                                                if (inlineActive) {
                                                    inlineStartPositionMs =
                                                        resumeEntryFor(p.cid)?.positionMs ?: 0L
                                                }
                                            },
                                            style = if (selected) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
                                        ) {
                                            CouiText(
                                                text = "P${p.page}",
                                                kind = CouiTextKind.Button,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                CouiText(
                                    text = "P${page.page} · ${page.part}" +
                                        if (page.durationSec > 0) " · ${formatDurationSeconds(page.durationSec)}" else "",
                                    kind = CouiTextKind.GroupFooter,
                                    color = CouiTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Start,
                                )
                            }
                        }
                    }

                    item(key = "tabs") {
                        SegmentedControl(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            labels = listOf("简介", "评论", "相关"),
                            selectedIndex = selectedTab,
                            onSelected = { tab ->
                                selectedTab = tab
                                if (tab != 1) {
                                    focusManager.clearFocus()
                                    keyboard?.hide()
                                }
                            },
                        )
                    }

                    when (selectedTab) {
                        0 -> {
                            item(key = "actions") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        DetailActionButton(
                                            text = if (liked) "已赞" else "点赞",
                                            icon = AppIcons.ThumbUp,
                                            active = liked,
                                            modifier = Modifier.weight(1f),
                                            onClick = { toggleLike() },
                                        )
                                        DetailActionButton(
                                            text = if (coined) "已投币" else "投币",
                                            icon = AppIcons.Coin,
                                            active = coined,
                                            modifier = Modifier.weight(1f),
                                            onClick = { coinOnce() },
                                        )
                                        DetailActionButton(
                                            text = if (favorited) "已收藏" else "收藏",
                                            icon = AppIcons.Star,
                                            active = favorited,
                                            modifier = Modifier.weight(1f),
                                            onClick = { openFavoritePicker() },
                                        )
                                    }
                                    CouiText(
                                        text = "点赞 ${formatCount(likeCount)} · 投币 ${formatCount(coinCount)} · 收藏 ${formatCount(d.stats.favorite)} · 评论 ${formatCount(d.stats.reply)}",
                                        kind = CouiTextKind.GroupFooter,
                                        color = CouiTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        textAlign = TextAlign.Start,
                                    )
                                }
                            }
                            item(key = "description") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = CouiShape(20.dp, 2f),
                                        contentPadding = PaddingValues(14.dp),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            val desc = d.desc.trim().takeIf { it.isNotEmpty() && it != "-" }
                                                ?: "这个视频还没有简介。"
                                            val shouldCollapse = desc.length > 120
                                            CouiText(
                                                text = desc,
                                                kind = CouiTextKind.ItemSummary,
                                                color = CouiTheme.colorScheme.onSurface,
                                                maxLines = if (descExpanded || !shouldCollapse) Int.MAX_VALUE else 4,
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
                                    if (d.pubdate > 0) {
                                        CouiText(
                                            text = "发布于 ${formatDateTime(d.pubdate * 1000L)}",
                                            kind = CouiTextKind.GroupFooter,
                                            color = CouiTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            textAlign = TextAlign.Start,
                                        )
                                    }
                                }
                            }
                        }
                        1 -> {
                            item(key = "comments_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CouiText(
                                        text = "评论",
                                        kind = CouiTextKind.ItemTitle,
                                        color = CouiTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box {
                                        Row(
                                            modifier = Modifier
                                                .clip(CouiCapsuleShape)
                                                .clickable { commentSortMenuOpen = true }
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            CouiText(
                                                text = if (commentSort == 3) "热门" else "最新",
                                                kind = CouiTextKind.GroupFooter,
                                                color = CouiTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                            AppIcon(
                                                icon = AppIcons.Next,
                                                contentDescription = null,
                                                tint = CouiTheme.colorScheme.onSurfaceVariant,
                                                size = 14.dp,
                                            )
                                        }
                                        Menu(
                                            expanded = commentSortMenuOpen,
                                            onDismissRequest = { commentSortMenuOpen = false },
                                            items = listOf(
                                                CouiMenuItem(
                                                    value = 3,
                                                    text = "热门",
                                                    selected = commentSort == 3,
                                                ),
                                                CouiMenuItem(
                                                    value = 2,
                                                    text = "最新",
                                                    selected = commentSort == 2,
                                                ),
                                            ),
                                            onItemClick = { item ->
                                                commentSortMenuOpen = false
                                                commentSort = item.value
                                            },
                                            offset = DpOffset(0.dp, 4.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    if (commentTotal > 0) {
                                        CouiText(
                                            text = formatCount(commentTotal.toLong()),
                                            kind = CouiTextKind.GroupFooter,
                                            color = CouiTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            when {
                                commentsLoading -> {
                                    items(4) { index ->
                                        CommentSkeleton(key = "comment_loading_$index")
                                    }
                                }
                                commentsError != null -> {
                                    item(key = "comments_error") {
                                        Box(Modifier.padding(16.dp)) {
                                            ErrorCard(
                                                message = commentsError ?: "评论加载失败",
                                                onRetry = { commentsNonce += 1 },
                                            )
                                        }
                                    }
                                }
                                comments.isEmpty() -> {
                                    item(key = "comments_empty") {
                                        EmptyState(
                                            icon = AppIcons.Danmaku,
                                            title = "还没有评论",
                                            description = "这可能是新发布的视频，或评论区暂时不可用。",
                                        )
                                    }
                                }
                                else -> {
                                    items(comments, key = { "comment_${it.rpid}" }) { comment ->
                                        CommentRow(
                                            comment = comment,
                                            onClick = { openReplies(comment) },
                                            onLike = { toggleCommentLike(comment) },
                                            onReply = { openReplies(comment) },
                                            onDelete = if (canDeleteComment(comment)) {
                                                { pendingDeleteComment = comment }
                                            } else {
                                                null
                                            },
                                            onAuthorClick = if (comment.mid > 0L) {
                                                {
                                                    openRoute(
                                                        AppRoute.Space(
                                                            comment.mid,
                                                            comment.author,
                                                            comment.avatar,
                                                        ),
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                            onMentionClick = { mention ->
                                                openRoute(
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
                                                    onOpenVideo = { bvid ->
                                                        openRoute(AppRoute.Video(bvid))
                                                    },
                                                    onError = {
                                                        toast(context, "无法打开链接")
                                                    },
                                                )
                                            },
                                            showReplyPreview = true,
                                            likeBusy = comment.rpid in commentLiking,
                                        )
                                    }
                                    item(key = "comments_more") {
                                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                            when {
                                                commentsMoreError != null -> {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        CouiText(
                                                            text = commentsMoreError ?: "加载更多评论失败",
                                                            kind = CouiTextKind.GroupFooter,
                                                            color = CouiTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 2,
                                                            modifier = Modifier.weight(1f),
                                                            textAlign = TextAlign.Start,
                                                        )
                                                        SecondaryButton(
                                                            text = "重试",
                                                            onClick = { loadMoreComments() },
                                                        )
                                                    }
                                                }
                                                !commentsEnded -> {
                                                    SecondaryButton(
                                                        text = if (commentsLoadingMore) "正在加载评论…" else "加载更多评论",
                                                        onClick = { loadMoreComments() },
                                                        enabled = !commentsLoadingMore,
                                                    )
                                                }
                                                else -> {
                                                    CouiText(
                                                        text = "已显示全部评论",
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
                        2 -> {
                            item(key = "related_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CouiText(
                                        text = "相关推荐",
                                        kind = CouiTextKind.ItemTitle,
                                        color = CouiTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            when {
                                relatedLoading -> {
                                    items(4) { index ->
                                        RelatedSkeleton(key = "related_loading_$index")
                                    }
                                }
                                relatedError != null -> {
                                    item(key = "related_error") {
                                        Box(Modifier.padding(16.dp)) {
                                            ErrorCard(
                                                message = relatedError ?: "相关推荐加载失败",
                                                onRetry = { relatedNonce += 1 },
                                            )
                                        }
                                    }
                                }
                                related.isEmpty() -> {
                                    item(key = "related_empty") {
                                        EmptyState(
                                            icon = AppIcons.Play,
                                            title = "暂无相关推荐",
                                            description = "这个视频暂时没有可以推荐的其他内容。",
                                        )
                                    }
                                }
                                else -> {
                                    items(related, key = { "related_${it.bvid}" }) { video ->
                                        VideoRowCard(
                                            video = video,
                                            onClick = {
                                                openRoute(AppRoute.Video(video.bvid, video.title, video.cover))
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }
    if (favoriteDialogVisible) {
        val folders = favoriteFolders.distinctBy { it.mediaId }
        SingleChoiceDialog<Long>(
            visible = true,
            title = if (favorited) "已收藏" else "添加到收藏夹",
            message = if (folders.isEmpty()) {
                "还没有收藏夹，可以先新建一个"
            } else {
                "选择要收藏到的收藏夹"
            },
            items = folders.map { folder ->
                CouiSingleChoiceItem(
                    value = folder.mediaId,
                    text = if (folder.favState) "${folder.title}（已收藏）" else folder.title,
                )
            },
            selectedValue = selectedFavoriteFolder,
            onItemSelected = { selectedFavoriteFolder = it },
            onDismissRequest = {
                favoriteDialogVisible = false
                selectedFavoriteFolder = null
            },
            actionRows = listOf(
                listOf(
                    CouiDialogAction(
                        text = "新建收藏夹",
                        onClick = { openNewFavoriteFolderDialog() },
                    ),
                    if (favorited) {
                        CouiDialogAction(
                            text = "取消收藏",
                            onClick = { cancelFavorite() },
                        )
                    } else {
                        null
                    },
                ).filterNotNull(),
                listOf(
                    CouiDialogAction(
                        text = "取消",
                        onClick = {
                            favoriteDialogVisible = false
                            selectedFavoriteFolder = null
                        },
                    ),
                    CouiDialogAction(
                        text = "收藏",
                        onClick = {
                            selectedFavoriteFolder?.let { folderId -> addFavoriteFolder(folderId) }
                        },
                        enabled = selectedFavoriteFolder != null,
                        style = CouiDialogActionStyle.Primary,
                    ),
                ),
            ),
        )
    }
    NewFavoriteFolderDialog(
        visible = newFolderDialogVisible,
        title = newFolderTitle,
        privacy = newFolderPrivacy,
        creating = creatingFolder,
        onTitleChange = { newFolderTitle = it },
        onPrivacyChange = { newFolderPrivacy = it },
        onCreate = { createNewFavoriteFolder() },
        onDismiss = { dismissNewFavoriteFolderDialog() },
    )
    pendingDeleteComment?.let { target ->
        ConfirmDialog(
            visible = true,
            title = "删除评论",
            message = "删除后无法恢复，确定删除这条评论吗？",
            confirmText = "删除",
            onConfirm = { deleteComment(target) },
            onDismiss = { pendingDeleteComment = null },
        )
    }
}

@Composable
private fun DetailActionButton(
    text: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    CouiButton(
        modifier = modifier,
        onClick = onClick,
        style = if (active) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
    ) {
        Icon(
            modifier = Modifier.size(17.dp),
            imageVector = icon,
            contentDescription = null,
        )
        Spacer(Modifier.width(6.dp))
        CouiText(
            text = text,
            kind = CouiTextKind.Button,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CommentSkeleton(key: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SkeletonBox(modifier = Modifier.size(34.dp), shape = CircleShape)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            SkeletonBox(Modifier.width(90.dp).height(11.dp))
            SkeletonBox(Modifier.fillMaxWidth().height(13.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.72f).height(13.dp))
            SkeletonBox(Modifier.width(120.dp).height(10.dp))
        }
    }
}

@Composable
private fun RelatedSkeleton(key: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SkeletonBox(
            modifier = Modifier.width(148.dp).aspectRatio(16f / 9f),
            shape = CouiShape(18.dp, 2f),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            SkeletonBox(Modifier.fillMaxWidth().height(14.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.7f).height(14.dp))
            SkeletonBox(Modifier.fillMaxWidth(0.42f).height(10.dp))
        }
    }
}
