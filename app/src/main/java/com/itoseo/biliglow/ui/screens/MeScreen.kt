package com.itoseo.biliglow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.data.UserInfo
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcon
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.Avatar
import com.itoseo.biliglow.ui.components.BrandMark
import com.itoseo.biliglow.ui.components.ConfirmDialog
import com.itoseo.biliglow.ui.components.PrimaryButton
import com.itoseo.biliglow.ui.components.formatCount
import com.itoseo.biliglow.ui.components.pressScaleClickable
import java.util.Locale

@Composable
fun MeScreen(
    vm: BiliGlowViewModel,
    contentPadding: PaddingValues,
    onOpen: (AppRoute) -> Unit,
) {
    val session by vm.session.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val colors = CouiPageDefaults.themeColors()
    var showLogout by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                top = contentPadding.calculateTopPadding() + 6.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
    ) {
        Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
            if (session != null) {
                UserHeader(
                    user = session!!,
                    onClick = {
                        session?.let { user ->
                            onOpen(AppRoute.Space(user.mid, user.name, user.face))
                        }
                    },
                )
            } else {
                GuestHeader(onLogin = { onOpen(AppRoute.Login) })
            }
        }

        Group(title = "我的内容") {
            Item(
                icon = { Icon(imageVector = AppIcons.History, contentDescription = null, tint = colors.accent) },
                title = {
                    CouiText(
                        text = "观看历史",
                        kind = CouiTextKind.ItemTitle,
                        color = colors.title,
                        maxLines = 1,
                    )
                },
                summary = {
                    CouiText(
                        text = if (history.isEmpty()) "暂无记录，观看视频后会自动保存进度" else "${history.size} 条记录 · 仅保存在本机",
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                        maxLines = 1,
                    )
                },
                trailing = {
                    AppIcon(
                        icon = AppIcons.Next,
                        contentDescription = null,
                        tint = colors.summary.copy(alpha = 0.65f),
                        size = 18.dp,
                    )
                },
                onClick = { onOpen(AppRoute.History) },
            )
            Divider(startIndent = 56.dp, color = colors.divider)
            ProfileEntry(
                icon = AppIcons.Favorite,
                title = "我的收藏",
                summary = if (session == null) "登录后查看收藏夹" else "按收藏夹查看收藏的视频",
                colors = colors,
                onClick = { onOpen(if (session == null) AppRoute.Login else AppRoute.Favorites) },
            )
            Divider(startIndent = 56.dp, color = colors.divider)
            ProfileEntry(
                icon = AppIcons.PersonOutline,
                title = "我的关注",
                summary = if (session == null) "登录后查看关注的 UP 主" else "查看关注的 UP 主与 TA 的投稿",
                colors = colors,
                onClick = { onOpen(if (session == null) AppRoute.Login else AppRoute.Following) },
            )
            Divider(startIndent = 56.dp, color = colors.divider)
            ProfileEntry(
                icon = AppIcons.Clock,
                title = "稍后再看",
                summary = if (session == null) "登录后同步稍后再看" else "哔哩哔哩账号里的稍后再看列表",
                colors = colors,
                onClick = { onOpen(if (session == null) AppRoute.Login else AppRoute.WatchLater) },
            )
        }

        Group(
            title = "更多",
            footer = "哔哩流光是非官方第三方客户端，与哔哩哔哩官方没有隶属或授权关系。",
        ) {
            Item(
                icon = { Icon(imageVector = AppIcons.Setting, contentDescription = null, tint = colors.accent) },
                title = {
                    CouiText(
                        text = "设置",
                        kind = CouiTextKind.ItemTitle,
                        color = colors.title,
                        maxLines = 1,
                    )
                },
                summary = {
                    CouiText(
                        text = "主题、弹幕、自动连播与数据管理",
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                        maxLines = 1,
                    )
                },
                trailing = {
                    AppIcon(
                        icon = AppIcons.Next,
                        contentDescription = null,
                        tint = colors.summary.copy(alpha = 0.65f),
                        size = 18.dp,
                    )
                },
                onClick = { onOpen(AppRoute.Settings) },
            )
            Divider(startIndent = 56.dp, color = colors.divider)
            Item(
                icon = { Icon(imageVector = AppIcons.Info, contentDescription = null, tint = colors.accent) },
                title = {
                    CouiText(
                        text = "关于哔哩流光",
                        kind = CouiTextKind.ItemTitle,
                        color = colors.title,
                        maxLines = 1,
                    )
                },
                summary = {
                    CouiText(
                        text = "版本、COUI-Kit 与开源许可",
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                        maxLines = 1,
                    )
                },
                trailing = {
                    AppIcon(
                        icon = AppIcons.Next,
                        contentDescription = null,
                        tint = colors.summary.copy(alpha = 0.65f),
                        size = 18.dp,
                    )
                },
                onClick = { onOpen(AppRoute.About) },
            )
        }

        if (session != null) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                CouiButton(
                    onClick = { showLogout = true },
                    style = CouiButtonStyle.Secondary,
                ) {
                    CouiText(text = "退出登录", kind = CouiTextKind.Button, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    ConfirmDialog(
        visible = showLogout,
        title = "退出登录",
        message = "退出后将清除本机保存的登录 Cookie，收藏、关注和稍后再看需要重新登录才能查看。本地观看历史会保留。",
        confirmText = "退出登录",
        onConfirm = {
            showLogout = false
            vm.logout()
        },
        onDismiss = { showLogout = false },
    )
}

@Composable
private fun ProfileEntry(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            )
        },
        trailing = {
            AppIcon(
                icon = AppIcons.Next,
                contentDescription = null,
                tint = colors.summary.copy(alpha = 0.65f),
                size = 18.dp,
            )
        },
        onClick = onClick,
    )
}

@Composable
private fun UserHeader(user: UserInfo, onClick: () -> Unit) {
    val colors = CouiTheme.colorScheme
    val card = CouiPageDefaults.themeColors().card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleClickable(onClick = onClick)
            .clip(CouiShape(26.dp, 3f))
            .background(
                Brush.linearGradient(
                    listOf(colors.accent.copy(alpha = 0.25f), colors.accent.copy(alpha = 0.08f), card),
                ),
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(url = user.face, name = user.name, size = 60.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    CouiText(
                        text = user.name.ifBlank { "哔哩哔哩用户" },
                        kind = CouiTextKind.ItemTitle,
                        color = colors.onSurface,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Box(
                        modifier = Modifier
                            .clip(CouiCapsuleShape)
                            .background(colors.accent)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        CouiText(
                            text = "LV.${user.level}",
                            kind = CouiTextKind.GroupFooter,
                            color = colors.onAccent,
                            maxLines = 1,
                        )
                    }
                }
                CouiText(
                    text = user.vipLabel.ifBlank { "哔哩哔哩普通用户" },
                    kind = CouiTextKind.GroupFooter,
                    color = colors.accent,
                    maxLines = 1,
                )
                CouiText(
                    text = user.sign.ifBlank { "点击查看个人空间与投稿" },
                    kind = CouiTextKind.ItemSummary,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            AppIcon(
                icon = AppIcons.Next,
                contentDescription = null,
                tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
                size = 18.dp,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeaderStat("关注", user.following?.let { formatCount(it.toLong()) } ?: "—", Modifier.weight(1f))
            HeaderStat("粉丝", user.follower?.let { formatCount(it.toLong()) } ?: "—", Modifier.weight(1f))
            HeaderStat("硬币", String.format(Locale.US, "%.1f", user.coins), Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeaderStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(CouiShape(16.dp, 2f))
            .background(CouiTheme.colorScheme.background.copy(alpha = 0.55f))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        CouiText(
            text = value,
            kind = CouiTextKind.ItemTitle,
            color = CouiTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        CouiText(
            text = label,
            kind = CouiTextKind.GroupFooter,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun GuestHeader(onLogin: () -> Unit) {
    val colors = CouiTheme.colorScheme
    val card = CouiPageDefaults.themeColors().card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CouiShape(26.dp, 3f))
            .background(Brush.linearGradient(listOf(colors.accent.copy(alpha = 0.22f), card)))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BrandMark(size = 46.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                CouiText(
                    text = "登录哔哩哔哩",
                    kind = CouiTextKind.ItemTitle,
                    color = colors.onSurface,
                    maxLines = 1,
                )
                CouiText(
                    text = "扫码登录后查看收藏、关注与稍后再看",
                    kind = CouiTextKind.ItemSummary,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }
        CouiText(
            text = "登录状态只保存在本机；观看历史与搜索记录始终只存在本机。未登录也能浏览推荐、热门、排行榜、搜索和番剧。",
            kind = CouiTextKind.ItemSummary,
            color = colors.onSurfaceVariant,
            maxLines = 4,
        )
        PrimaryButton(
            text = "扫码登录",
            onClick = onLogin,
            modifier = Modifier.fillMaxWidth(),
            icon = AppIcons.Person,
        )
    }
}
