package com.itoseo.biliglow.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.layout.Scaffold
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowApplication
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.ui.components.AppIcon
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.BrandMark
import com.itoseo.biliglow.ui.components.ConfirmDialog
import com.itoseo.biliglow.ui.components.GlassCard
import com.itoseo.biliglow.ui.components.PrimaryButton
import com.itoseo.biliglow.ui.components.SkeletonBox
import com.itoseo.biliglow.ui.generateQrBitmap
import kotlinx.coroutines.delay

@Composable
fun LoginScreen(
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as BiliGlowApplication).graph.repository
    }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var qrUrl by remember { mutableStateOf<String?>(null) }
    var qrKey by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("正在获取登录二维码…") }
    var expired by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var loggedIn by remember { mutableStateOf(false) }

    LaunchedEffect(refreshNonce) {
        loading = true
        expired = false
        loggedIn = false
        qrUrl = null
        qrKey = null
        status = "正在获取登录二维码…"
        try {
            val qr = repository.generateQr()
            qrUrl = qr.url
            qrKey = qr.key
            status = "请使用哔哩哔哩客户端扫码"
            loading = false
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            status = throwable.message ?: "二维码获取失败"
            loading = false
            expired = true
        }
    }

    LaunchedEffect(qrKey) {
        val key = qrKey ?: return@LaunchedEffect
        while (!expired && !loggedIn) {
            delay(1600)
            val result = runCatching { repository.pollQr(key) }.getOrNull()
            if (result == null) {
                status = "网络异常，正在重试…"
                continue
            }
            if (result.success) {
                status = "登录成功，正在读取账号信息…"
                var user = runCatching { vm.fetchSession() }.getOrNull()
                var attempt = 0
                while (user == null && attempt < 3) {
                    delay(600)
                    attempt += 1
                    user = runCatching { vm.fetchSession() }.getOrNull()
                }
                if (user != null) {
                    vm.applySession(user)
                    loggedIn = true
                    delay(520)
                    onDone()
                } else {
                    status = "登录成功，但读取账号信息失败，请刷新二维码后重试"
                    expired = true
                }
                break
            }
            status = result.message.ifBlank { "等待扫码…" }
            if (result.code == 86038) {
                expired = true
                break
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            AppTopBar(title = "扫码登录", onBack = onBack)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            BrandMark(size = 56.dp)
            CouiText(
                text = "登录哔哩哔哩",
                kind = CouiTextKind.TopBar,
                color = CouiTheme.colorScheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            CouiText(
                text = "打开手机上的哔哩哔哩 App，进入「我的」后点击扫一扫，扫描下方二维码并在手机上确认登录。",
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 4,
                modifier = Modifier.padding(horizontal = 6.dp),
            )

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = CouiShape(26.dp, 3f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .clip(CouiShape(20.dp, 2f))
                            .background(androidx.compose.ui.graphics.Color.White),
                        contentAlignment = Alignment.Center,
                    ) {
                        val url = qrUrl
                        if (loading || url == null) {
                            SkeletonBox(
                                modifier = Modifier.size(200.dp),
                                shape = CouiShape(16.dp, 2f),
                            )
                        } else {
                            val bitmap = remember(url) { generateQrBitmap(url) }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "哔哩哔哩登录二维码",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(214.dp),
                                )
                            } else {
                                CouiText(
                                    text = "二维码生成失败",
                                    kind = CouiTextKind.ItemSummary,
                                    color = androidx.compose.ui.graphics.Color.Black,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        if (expired && !loading) {
                            Box(
                                modifier = Modifier
                                    .size(240.dp)
                                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.62f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CouiText(
                                    text = if (loggedIn) "登录成功" else "二维码已失效",
                                    kind = CouiTextKind.ItemTitle,
                                    color = androidx.compose.ui.graphics.Color.White,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        AppIcon(
                            icon = AppIcons.Scan,
                            contentDescription = null,
                            tint = if (loggedIn) CouiTheme.colorScheme.accent else CouiTheme.colorScheme.onSurfaceVariant,
                            size = 17.dp,
                        )
                        CouiText(
                            text = status,
                            kind = CouiTextKind.ItemSummary,
                            color = if (loggedIn) CouiTheme.colorScheme.accent else CouiTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                        )
                    }

                    CouiButton(
                        onClick = {
                            if (loggedIn) onDone() else refreshNonce += 1
                        },
                        style = if (expired && !loggedIn) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
                    ) {
                        AppIcon(icon = AppIcons.Refresh, contentDescription = null, size = 17.dp)
                        Spacer(Modifier.size(6.dp))
                        CouiText(
                            text = if (expired && !loggedIn) "刷新二维码" else "换一张二维码",
                            kind = CouiTextKind.Button,
                            maxLines = 1,
                        )
                    }
                }
            }

            CouiText(
                text = "登录仅用于同步你的收藏、关注、稍后再看和播放清晰度。登录 Cookie 只保存在本机，应用不会上传或共享它。",
                kind = CouiTextKind.GroupFooter,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 4,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
