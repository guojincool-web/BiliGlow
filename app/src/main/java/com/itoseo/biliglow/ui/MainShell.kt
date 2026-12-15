package com.itoseo.biliglow.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.Scaffold
import com.itos.coui.navigation.CouiNavigationBarAction
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BangumiViewModel
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.HomeViewModel
import com.itoseo.biliglow.PopularViewModel
import com.itoseo.biliglow.ui.components.AppIcon
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.AppTopBar
import com.itoseo.biliglow.ui.components.BrandTopBar
import com.itoseo.biliglow.ui.components.IconBubble
import com.itoseo.biliglow.ui.components.LocalReduceVisualEffects
import com.itoseo.biliglow.ui.components.TopBarIconButton
import com.itoseo.biliglow.ui.screens.BangumiScreen
import com.itoseo.biliglow.ui.screens.HomeScreen
import com.itoseo.biliglow.ui.screens.MeScreen
import com.itoseo.biliglow.ui.screens.PopularScreen

private data class BottomTab(
    val title: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

@Composable
private fun bottomTabs(): List<BottomTab> = listOf(
    BottomTab("首页", AppIcons.HomeOutline, AppIcons.Home),
    BottomTab("热门", AppIcons.Hot, AppIcons.Hot),
    BottomTab("追番", AppIcons.TvOutline, AppIcons.LiveTv),
    BottomTab("我的", AppIcons.PersonOutline, AppIcons.Person),
)

@Composable
fun MainShell(
    vm: BiliGlowViewModel,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    val homeVm: HomeViewModel = viewModel()
    val stateHolder = rememberSaveableStateHolder()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = CouiTheme.colorScheme.background,
        topBar = {
            when (selectedTab) {
                0 -> BrandTopBar(
                    actions = {
                        TopBarIconButton(
                            icon = AppIcons.Refresh,
                            contentDescription = "刷新推荐",
                            onClick = { homeVm.refresh() },
                        )
                    },
                )
                1 -> AppTopBar(
                    title = "热门",
                    actions = {
                        val popularVm: PopularViewModel = viewModel()
                        TopBarIconButton(
                            icon = AppIcons.Refresh,
                            contentDescription = "刷新热门",
                            onClick = { popularVm.refresh() },
                        )
                    },
                )
                2 -> AppTopBar(
                    title = "追番",
                    actions = {
                        val bangumiVm: BangumiViewModel = viewModel()
                        TopBarIconButton(
                            icon = AppIcons.Refresh,
                            contentDescription = "刷新番剧",
                            onClick = { bangumiVm.refresh() },
                        )
                    },
                )
                else -> AppTopBar(title = "我的")
            }
        },
        bottomBar = {
            AppBottomBar(
                selected = selectedTab,
                onSelect = onTabSelected,
                onSearch = { onOpen(AppRoute.Search) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().consumeWindowInsets(padding)) {
            stateHolder.SaveableStateProvider(selectedTab) {
                when (selectedTab) {
                    0 -> HomeScreen(vm = vm, homeVm = homeVm, contentPadding = padding, onOpen = onOpen)
                    1 -> {
                        val popularVm: PopularViewModel = viewModel()
                        PopularScreen(popularVm = popularVm, contentPadding = padding, onOpen = onOpen)
                    }
                    2 -> {
                        val bangumiVm: BangumiViewModel = viewModel()
                        BangumiScreen(bangumiVm = bangumiVm, contentPadding = padding, onOpen = onOpen)
                    }
                    else -> MeScreen(vm = vm, contentPadding = padding, onOpen = onOpen)
                }
            }
        }
    }
}

@Composable
private fun AppBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    onSearch: () -> Unit,
) {
    val tabs = bottomTabs()
    if (!LocalReduceVisualEffects.current && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val renderer = remember { runCatching { CouiFloatingRenderer() }.getOrNull() }
        if (renderer != null) {
            Box(Modifier.fillMaxWidth()) {
                NavigationBar(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    renderer = renderer,
                    items = tabs.map { tab ->
                        CouiNavigationItem(
                            title = tab.title,
                            icon = tab.icon,
                            selectedIcon = tab.selectedIcon,
                        )
                    },
                    selectedIndex = selected,
                    onSelection = onSelect,
                    dark = CouiTheme.isDark,
                    rightAction = CouiNavigationBarAction(
                        icon = CouiIcons.Outlined.Search,
                        contentDescription = "搜索",
                        onClick = onSearch,
                    ),
                )
            }
            return
        }
    }
    CompatBottomBar(
        tabs = tabs,
        selected = selected,
        onSelect = onSelect,
        onSearch = onSearch,
    )
}

@Composable
private fun CompatBottomBar(
    tabs: List<BottomTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onSearch: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val dark = CouiTheme.isDark
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .clip(CouiCapsuleShape)
                .background(if (dark) Color(0xF22A2A2A) else Color(0xF5FFFFFF))
                .border(1.dp, colors.outlineVariant.copy(alpha = 0.55f), CouiCapsuleShape)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selectedItem = index == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CouiCapsuleShape)
                        .clickable(role = Role.Tab) { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    AppIcon(
                        icon = if (selectedItem) tab.selectedIcon else tab.icon,
                        contentDescription = null,
                        tint = if (selectedItem) colors.accent else colors.onSurfaceVariant,
                        size = 23.dp,
                    )
                    Text(
                        text = tab.title,
                        kind = CouiTextKind.GroupFooter,
                        color = if (selectedItem) colors.accent else colors.onSurfaceVariant,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        IconBubble(
            icon = AppIcons.Search,
            contentDescription = "搜索",
            onClick = onSearch,
            size = 56.dp,
            iconSize = 24.dp,
            tint = colors.onAccent,
            background = colors.accent,
        )
    }
}
