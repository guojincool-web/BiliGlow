package com.itoseo.biliglow.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BuildConfig
import com.itoseo.biliglow.ui.components.AppIcon
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.BrandMark
import com.itoseo.biliglow.ui.components.openUrl

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = CouiPageDefaults.themeColors()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            AppTopBar(title = "关于", onBack = onBack)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(bottom = 28.dp),
        ) {
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BrandMark(size = 76.dp)
                CouiText(
                    text = "哔哩流光",
                    kind = CouiTextKind.TopBar,
                    color = CouiTheme.colorScheme.onSurface,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
                CouiText(
                    text = "BiliGlow · 使用 COUI-Kit 的非官方哔哩哔哩客户端",
                    kind = CouiTextKind.ItemSummary,
                    color = colors.summary,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                CouiText(
                    text = "版本 ${BuildConfig.VERSION_NAME}",
                    kind = CouiTextKind.GroupFooter,
                    color = colors.summary,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }

            Group(title = "项目与内容来源") {
                AboutLinkItem(
                    icon = AppIcons.Sparkle,
                    title = "COUI-Kit 17.0.1",
                    summary = "ColorOS 风格 Jetpack Compose 组件库 · MPL-2.0",
                    colors = colors,
                    onClick = { context.openUrl("https://github.com/ItosEO/COUI-Kit") },
                )
                Divider(startIndent = 56.dp, color = colors.divider)
                AboutLinkItem(
                    icon = AppIcons.LiveTv,
                    title = "哔哩哔哩",
                    summary = "视频、番剧、弹幕、评论等内容来自 bilibili.com",
                    colors = colors,
                    onClick = { context.openUrl("https://www.bilibili.com") },
                )
            }

            Group(title = "开源组件") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CouiText(
                        text = "Jetpack Compose · AndroidX Media3（ExoPlayer）· OkHttp · Coil · ZXing · COUI-Kit",
                        kind = CouiTextKind.ItemSummary,
                        color = colors.title,
                        maxLines = 4,
                        textAlign = TextAlign.Start,
                    )
                    CouiText(
                        text = "各组件遵循其各自的开源许可；应用图标与品牌图形为本项目自绘。",
                        kind = CouiTextKind.GroupFooter,
                        color = colors.summary,
                        maxLines = 3,
                        textAlign = TextAlign.Start,
                    )
                }
            }

            Group(title = "免责声明与隐私") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CouiText(
                        text = "哔哩流光是一个非官方的第三方哔哩哔哩客户端，与上海幻电信息科技有限公司（哔哩哔哩）没有隶属、授权或背书关系。应用中的视频、番剧、弹幕、评论、封面等内容均来自哔哩哔哩公开接口，版权归原权利人所有。",
                        kind = CouiTextKind.ItemSummary,
                        color = colors.title,
                        maxLines = 8,
                        textAlign = TextAlign.Start,
                    )
                    CouiText(
                        text = "扫码登录只是在本机保存哔哩哔哩的登录 Cookie，用于访问你的收藏、关注与稍后再看。应用没有自建服务器，不收集、不上传任何用户数据；观看历史与搜索记录只保存在本机。",
                        kind = CouiTextKind.ItemSummary,
                        color = colors.title,
                        maxLines = 8,
                        textAlign = TextAlign.Start,
                    )
                    CouiText(
                        text = "本应用不提供视频下载、去广告或绕过付费、会员与登录限制的功能。请遵守哔哩哔哩用户协议及当地法律法规。",
                        kind = CouiTextKind.ItemSummary,
                        color = colors.title,
                        maxLines = 6,
                        textAlign = TextAlign.Start,
                    )
                }
            }

            CouiText(
                text = "BiliGlow ${BuildConfig.VERSION_NAME} · 非官方客户端",
                kind = CouiTextKind.GroupFooter,
                color = colors.summary,
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, start = 24.dp, end = 24.dp),
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AboutLinkItem(
    icon: ImageVector,
    title: String,
    summary: String,
    colors: com.itos.coui.layout.CouiPageColors,
    onClick: () -> Unit,
) {
    Item(
        icon = { Icon(imageVector = icon, contentDescription = null, tint = colors.accent) },
        title = {
            CouiText(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = colors.title,
                maxLines = 1,
            )
        },
        summary = {
            CouiText(
                text = summary,
                kind = CouiTextKind.ItemSummary,
                color = colors.summary,
                maxLines = 2,
                textAlign = TextAlign.Start,
            )
        },
        trailing = {
            AppIcon(
                icon = AppIcons.OpenInNew,
                contentDescription = null,
                tint = colors.summary.copy(alpha = 0.65f),
                size = 18.dp,
            )
        },
        onClick = onClick,
    )
}
