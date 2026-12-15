package com.itoseo.biliglow.ui.screens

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.icon.Icon
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.BuildConfig
import com.itoseo.biliglow.data.ThemeMode
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.ConfirmDialog

private enum class SettingsAction {
    CLEAR_HISTORY,
    CLEAR_SEARCH,
    LOGOUT,
}

@Composable
fun SettingsScreen(
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val searchHistory by vm.searchHistory.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val colors = CouiPageDefaults.themeColors()
    var pending by remember { mutableStateOf<SettingsAction?>(null) }

    val dialogTitle = when (pending) {
        SettingsAction.CLEAR_HISTORY -> "清除观看历史"
        SettingsAction.CLEAR_SEARCH -> "清除搜索历史"
        SettingsAction.LOGOUT -> "退出登录"
        null -> ""
    }
    val dialogMessage = when (pending) {
        SettingsAction.CLEAR_HISTORY -> "将移除本机保存的全部观看记录和播放进度，此操作不可撤销。"
        SettingsAction.CLEAR_SEARCH -> "将移除本机保存的全部搜索记录，此操作不可撤销。"
        SettingsAction.LOGOUT -> "退出后将清除本机保存的登录 Cookie，收藏、关注和稍后再看需要重新登录才能查看。本地观看历史会保留。"
        null -> ""
    }
    val confirmText = when (pending) {
        SettingsAction.LOGOUT -> "退出登录"
        else -> "清除"
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            AppTopBar(title = "设置", onBack = onBack)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(bottom = 24.dp),
        ) {
            Group(
                title = "外观",
                footer = "切换后立即生效，并同步状态栏与导航栏图标颜色。",
            ) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    SegmentedControl(
                        modifier = Modifier.fillMaxWidth(),
                        labels = ThemeMode.entries.map { it.title },
                        selectedIndex = themeMode.ordinal,
                        onSelected = { index ->
                            vm.setThemeMode(ThemeMode.entries.getOrElse(index) { ThemeMode.SYSTEM })
                        },
                    )
                }
                Divider(startIndent = 16.dp, endIndent = 16.dp, color = colors.divider)
                Item(
                    icon = { Icon(imageVector = AppIcons.Sparkle, contentDescription = null, tint = colors.accent) },
                    title = {
                        CouiText(
                            text = "简化视觉效果",
                            kind = CouiTextKind.ItemTitle,
                            color = colors.title,
                            maxLines = 1,
                        )
                    },
                    summary = {
                        CouiText(
                            text = "关闭实时模糊与浮动底栏，提升低性能设备上的流畅度；模拟器默认开启",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                            maxLines = 2,
                        )
                    },
                    trailing = {
                        Switch(
                            checked = settings.reduceVisualEffects,
                            onCheckedChange = { vm.setReduceVisualEffects(it) },
                        )
                    },
                )
            }

            Group(
                title = "播放",
                footer = "弹幕与自动连播默认在播放器内即时生效；弹幕开关是每台设备的默认值。",
            ) {
                Item(
                    icon = { Icon(imageVector = AppIcons.Danmaku, contentDescription = null, tint = colors.accent) },
                    title = {
                        CouiText(
                            text = "默认开启弹幕",
                            kind = CouiTextKind.ItemTitle,
                            color = colors.title,
                            maxLines = 1,
                        )
                    },
                    summary = {
                        CouiText(
                            text = "新打开的视频默认加载并显示弹幕",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                            maxLines = 2,
                        )
                    },
                    trailing = {
                        Switch(
                            checked = settings.danmakuEnabled,
                            onCheckedChange = { vm.setDanmakuEnabled(it) },
                        )
                    },
                )
                Divider(startIndent = 56.dp, color = colors.divider)
                Item(
                    icon = { Icon(imageVector = AppIcons.Play, contentDescription = null, tint = colors.accent) },
                    title = {
                        CouiText(
                            text = "自动连播",
                            kind = CouiTextKind.ItemTitle,
                            color = colors.title,
                            maxLines = 1,
                        )
                    },
                    summary = {
                        CouiText(
                            text = "当前视频结束后自动播放下一P或下一集",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                            maxLines = 2,
                        )
                    },
                    trailing = {
                        Switch(
                            checked = settings.autoNext,
                            onCheckedChange = { vm.setAutoNext(it) },
                        )
                    },
                )
            }

            Group(
                title = "数据",
                footer = "观看历史与搜索记录只保存在本机，不会随账号同步。",
            ) {
                Item(
                    icon = { Icon(imageVector = AppIcons.History, contentDescription = null, tint = colors.accent) },
                    title = {
                        CouiText(
                            text = "清除观看历史",
                            kind = CouiTextKind.ItemTitle,
                            color = colors.title,
                            maxLines = 1,
                        )
                    },
                    summary = {
                        CouiText(
                            text = "当前 ${history.size} 条记录",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                            maxLines = 1,
                        )
                    },
                    onClick = { pending = SettingsAction.CLEAR_HISTORY },
                )
                Divider(startIndent = 56.dp, color = colors.divider)
                Item(
                    icon = { Icon(imageVector = AppIcons.Search, contentDescription = null, tint = colors.accent) },
                    title = {
                        CouiText(
                            text = "清除搜索历史",
                            kind = CouiTextKind.ItemTitle,
                            color = colors.title,
                            maxLines = 1,
                        )
                    },
                    summary = {
                        CouiText(
                            text = "当前 ${searchHistory.size} 条记录",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                            maxLines = 1,
                        )
                    },
                    onClick = { pending = SettingsAction.CLEAR_SEARCH },
                )
                if (session != null) {
                    Divider(startIndent = 56.dp, color = colors.divider)
                    Item(
                        icon = { Icon(imageVector = AppIcons.PersonOutline, contentDescription = null, tint = colors.accent) },
                        title = {
                            CouiText(
                                text = "退出登录",
                                kind = CouiTextKind.ItemTitle,
                                color = colors.title,
                                maxLines = 1,
                            )
                        },
                        summary = {
                            CouiText(
                                text = "当前登录：${session?.name.orEmpty()}",
                                kind = CouiTextKind.ItemSummary,
                                color = colors.summary,
                                maxLines = 1,
                            )
                        },
                        onClick = { pending = SettingsAction.LOGOUT },
                    )
                }
            }

            Group(title = "关于") {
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
                            text = "版本 ${BuildConfig.VERSION_NAME} · COUI-Kit 17.0.1 · 非官方客户端",
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                            maxLines = 2,
                            textAlign = TextAlign.Start,
                        )
                    },
                    onClick = { onOpen(AppRoute.About) },
                )
            }

            CouiText(
                text = "哔哩流光 ${BuildConfig.VERSION_NAME}",
                kind = CouiTextKind.GroupFooter,
                color = colors.summary,
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    ConfirmDialog(
        visible = pending != null,
        title = dialogTitle.ifBlank { "确认操作" },
        message = dialogMessage.ifBlank { "确认执行此操作？" },
        confirmText = confirmText.ifBlank { "确定" },
        onConfirm = {
            val action = pending
            pending = null
            when (action) {
                SettingsAction.CLEAR_HISTORY -> vm.clearHistory()
                SettingsAction.CLEAR_SEARCH -> vm.clearSearchHistory()
                SettingsAction.LOGOUT -> vm.logout()
                null -> Unit
            }
        },
        onDismiss = { pending = null },
    )
}
