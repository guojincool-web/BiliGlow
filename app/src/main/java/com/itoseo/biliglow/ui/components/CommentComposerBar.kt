package com.itoseo.biliglow.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowApplication
import com.itoseo.biliglow.data.EmotePackage
import kotlinx.coroutines.CancellationException

/**
 * 评论区底部的输入条。
 *
 * 未登录时显示登录引导；登录后显示可多行输入的编辑区、表情/图片入口、字数提示与发送按钮。
 * 回复页通过 [replyToName] 展示当前回复对象，并通过 [focusRequestKey] 请求聚焦。
 */
@Composable
fun CommentComposerBar(
    draft: String,
    onDraftChange: (String) -> Unit,
    placeholder: String,
    loginPrompt: String = "登录后发表评论",
    sendContentDescription: String = "发送评论",
    loggedIn: Boolean,
    sending: Boolean,
    onSend: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
    replyToName: String? = null,
    onCancelReply: (() -> Unit)? = null,
    focusRequestKey: Int = 0,
    images: List<Uri> = emptyList(),
    onImagesPicked: (List<Uri>) -> Unit = {},
    onRemoveImage: (Uri) -> Unit = {},
) {
    val colors = CouiTheme.colorScheme
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val repository = remember(context) {
        (context.applicationContext as BiliGlowApplication).graph.repository
    }

    var emojiPanelOpen by remember { mutableStateOf(false) }
    var emojiPackages by remember { mutableStateOf(emptyList<EmotePackage>()) }
    var emojiLoading by remember { mutableStateOf(false) }
    var emojiError by remember { mutableStateOf<String?>(null) }
    var emojiSelectedPackage by remember { mutableStateOf(0) }
    var emojiRequestKey by remember { mutableStateOf(0) }
    var inputFocused by remember { mutableStateOf(false) }
    val emojiLookup = remember(emojiPackages) {
        emojiPackages.flatMap { it.emotes }.associateBy { it.text }
    }
    val showEmojiPreview = !inputFocused &&
        draft.isNotEmpty() &&
        emojiLookup.keys.any { it.isNotEmpty() && draft.contains(it) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(9),
    ) { uris ->
        if (uris.isNotEmpty()) {
            emojiPanelOpen = false
            val remaining = (9 - images.size).coerceAtLeast(0)
            if (remaining == 0) {
                Toast.makeText(context, "每条评论最多 9 张图片", Toast.LENGTH_SHORT).show()
            } else {
                if (uris.size > remaining) {
                    Toast.makeText(context, "每条评论最多 9 张图片，已保留前 $remaining 张", Toast.LENGTH_SHORT).show()
                }
                onImagesPicked(uris.take(remaining))
            }
        }
    }

    BackHandler(enabled = emojiPanelOpen) {
        emojiPanelOpen = false
    }

    LaunchedEffect(loggedIn) {
        if (!loggedIn) {
            emojiPanelOpen = false
            emojiPackages = emptyList()
            emojiError = null
        }
    }

    LaunchedEffect(emojiPanelOpen, emojiRequestKey) {
        if (!emojiPanelOpen || emojiPackages.isNotEmpty()) return@LaunchedEffect
        emojiLoading = true
        emojiError = null
        try {
            emojiPackages = repository.emojiPanel()
            emojiSelectedPackage = 0
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            emojiError = error.message?.takeIf { it.isNotBlank() } ?: "表情加载失败"
        } finally {
            emojiLoading = false
        }
    }

    LaunchedEffect(loggedIn, focusRequestKey) {
        if (loggedIn && focusRequestKey > 0) {
            emojiPanelOpen = false
            runCatching { focusRequester.requestFocus() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant),
        )
        if (!loggedIn) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onLogin)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppIcon(
                    icon = AppIcons.Danmaku,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    size = 17.dp,
                )
                CouiText(
                    text = loginPrompt,
                    kind = CouiTextKind.ItemSummary,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        } else {
            if (replyToName != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CouiText(
                        text = "回复 @$replyToName",
                        kind = CouiTextKind.GroupFooter,
                        color = colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (onCancelReply != null) {
                        IconBubble(
                            icon = AppIcons.Close,
                            contentDescription = "取消回复",
                            onClick = onCancelReply,
                            size = 24.dp,
                            iconSize = 14.dp,
                            tint = colors.onSurfaceVariant,
                            background = Color.Transparent,
                        )
                    }
                }
            }

            if (images.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(images) { _, uri ->
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CouiShape(12.dp, 2f)),
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "评论图片",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            IconBubble(
                                icon = AppIcons.Close,
                                contentDescription = "移除图片",
                                onClick = { onRemoveImage(uri) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp),
                                size = 22.dp,
                                iconSize = 11.dp,
                                tint = Color.White,
                                background = Color.Black.copy(alpha = 0.58f),
                            )
                        }
                    }
                    item {
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CouiText(
                                text = "${images.size}/9",
                                kind = CouiTextKind.GroupFooter,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (emojiPanelOpen) {
                CommentEmojiPicker(
                    packages = emojiPackages,
                    selectedPackage = emojiSelectedPackage,
                    loading = emojiLoading,
                    error = emojiError,
                    onRetry = { emojiRequestKey += 1 },
                    onSelectPackage = { emojiSelectedPackage = it },
                    onEmojiClick = { emote ->
                        val next = draft + emote.text
                        if (next.length <= 1000) onDraftChange(next)
                    },
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconBubble(
                    icon = AppIcons.Emoji,
                    contentDescription = if (emojiPanelOpen) "收起表情" else "打开表情",
                    onClick = {
                        if (emojiPanelOpen) {
                            emojiPanelOpen = false
                        } else {
                            emojiPanelOpen = true
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    },
                    size = 34.dp,
                    iconSize = 19.dp,
                    tint = if (emojiPanelOpen) colors.accent else colors.onSurfaceVariant,
                    background = if (emojiPanelOpen) colors.container else Color.Transparent,
                )
                IconBubble(
                    icon = AppIcons.Image,
                    contentDescription = "添加图片",
                    onClick = {
                        emojiPanelOpen = false
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = images.size < 9 && !sending,
                    size = 34.dp,
                    iconSize = 19.dp,
                    tint = colors.onSurfaceVariant,
                    background = Color.Transparent,
                )
                BasicTextField(
                    value = draft,
                    onValueChange = { value ->
                        if (value.length <= 1000) onDraftChange(value)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp, max = 112.dp)
                        .focusRequester(focusRequester)
                        .onFocusChanged {
                            inputFocused = it.isFocused
                            if (it.isFocused) emojiPanelOpen = false
                        },
                    textStyle = TextStyle(
                        color = if (showEmojiPreview) {
                            Color.Transparent
                        } else {
                            colors.onSurface
                        },
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    maxLines = 4,
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.container, CouiShape(20.dp, 2f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (draft.isEmpty()) {
                                BasicText(
                                    text = placeholder,
                                    style = TextStyle(
                                        color = colors.onSurfaceVariant,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                            if (showEmojiPreview) {
                                CommentRichText(
                                    message = draft,
                                    emotes = emojiLookup,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable { focusRequester.requestFocus() },
                                )
                            }
                        }
                    },
                )
                IconBubble(
                    icon = AppIcons.Send,
                    contentDescription = sendContentDescription,
                    onClick = {
                        emojiPanelOpen = false
                        onSend()
                    },
                    enabled = draft.isNotBlank() && !sending,
                    size = 40.dp,
                    iconSize = 20.dp,
                    tint = colors.onAccent,
                    background = colors.accent,
                )
            }

            val hint = when {
                sending -> "正在发布…"
                images.isNotEmpty() && draft.isBlank() -> "配图需同时输入文字"
                else -> null
            }
            if (hint != null || draft.length >= 900) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 56.dp, bottom = 4.dp),
                ) {
                    hint?.let {
                        CouiText(
                            text = it,
                            kind = CouiTextKind.GroupFooter,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterStart),
                        )
                    }
                    if (draft.length >= 900) {
                        CouiText(
                            text = "${draft.length}/1000",
                            kind = CouiTextKind.GroupFooter,
                            color = if (draft.length >= 1000) colors.accent else colors.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    }
                }
            }
        }
    }
}
