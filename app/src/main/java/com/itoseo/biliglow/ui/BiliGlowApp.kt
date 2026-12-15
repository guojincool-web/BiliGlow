package com.itoseo.biliglow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.ui.screens.AboutScreen
import com.itoseo.biliglow.ui.screens.BangumiDetailScreen
import com.itoseo.biliglow.ui.screens.FavoriteFolderScreen
import com.itoseo.biliglow.ui.screens.FavoritesScreen
import com.itoseo.biliglow.ui.screens.FollowingScreen
import com.itoseo.biliglow.ui.screens.HistoryScreen
import com.itoseo.biliglow.ui.screens.LoginScreen
import com.itoseo.biliglow.ui.screens.PlayerScreen
import com.itoseo.biliglow.ui.screens.RepliesScreen
import com.itoseo.biliglow.ui.screens.SearchScreen
import com.itoseo.biliglow.ui.screens.SettingsScreen
import com.itoseo.biliglow.ui.screens.SpaceScreen
import com.itoseo.biliglow.ui.screens.VideoDetailScreen
import com.itoseo.biliglow.ui.screens.WatchLaterScreen
import com.itoseo.biliglow.ui.components.LocalReduceVisualEffects

@Composable
fun BiliGlowApp(
    vm: BiliGlowViewModel,
    dark: Boolean,
) {
    CouiTheme(
        darkTheme = dark,
        colorScheme = if (dark) BiliColors.Dark else BiliColors.Light,
    ) {
        val settings by vm.settings.collectAsStateWithLifecycle()
        val reduceEffects = settings.reduceVisualEffects
        CompositionLocalProvider(LocalReduceVisualEffects provides reduceEffects) {
            ProvideCouiMenuBackdrop { windowSource ->
            var selectedTab by rememberSaveable { mutableIntStateOf(0) }
            val backStack = remember { mutableStateListOf<AppRoute>() }
            val focusManager = LocalFocusManager.current
            val keyboard = LocalSoftwareKeyboardController.current
            val open: (AppRoute) -> Unit = { route ->
                focusManager.clearFocus(force = true)
                keyboard?.hide()
                backStack.add(route)
            }
            val pop: () -> Unit = {
                if (backStack.isNotEmpty()) {
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                    backStack.removeAt(backStack.lastIndex)
                }
            }

            BackHandler(enabled = backStack.isNotEmpty()) { pop() }

            Box(
                Modifier
                    .fillMaxSize()
                    .background(CouiTheme.colorScheme.background),
            ) {
                Box(Modifier.fillMaxSize().then(windowSource)) {
                    MainShell(
                        vm = vm,
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                        onOpen = open,
                    )
                    backStack.forEachIndexed { index, route ->
                        key(index, route) {
                            AppRouteLayer(
                                route = route,
                                vm = vm,
                                onBack = pop,
                                onOpen = open,
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun AppRouteLayer(
    route: AppRoute,
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(CouiTheme.colorScheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
    ) {
        AppRouteHost(
            route = route,
            vm = vm,
            onBack = onBack,
            onOpen = onOpen,
        )
    }
}

@Composable
private fun AppRouteHost(
    route: AppRoute,
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    when (route) {
        AppRoute.Search -> SearchScreen(vm = vm, onBack = onBack, onOpen = onOpen)
        AppRoute.Login -> LoginScreen(vm = vm, onBack = onBack, onDone = onBack)
        is AppRoute.Video -> VideoDetailScreen(
            bvid = route.bvid,
            vm = vm,
            onBack = onBack,
            onOpen = onOpen,
        )
        is AppRoute.Replies -> RepliesScreen(
            vm = vm,
            aid = route.aid,
            rootRpid = route.rootRpid,
            ownerMid = route.ownerMid,
            root = route.root,
            onBack = onBack,
            onOpen = onOpen,
        )
        is AppRoute.Player -> PlayerScreen(
            vm = vm,
            bvid = route.bvid,
            epId = null,
            seasonId = null,
            cid = route.cid,
            title = route.title,
            cover = route.cover,
            ownerName = route.ownerName,
            startPositionMs = route.startPositionMs,
            onBack = onBack,
            startFullscreen = route.startFullscreen,
        )
        is AppRoute.Bangumi -> BangumiDetailScreen(
            seasonId = route.seasonId,
            vm = vm,
            onBack = onBack,
            onOpen = onOpen,
        )
        is AppRoute.BangumiPlayer -> PlayerScreen(
            vm = vm,
            bvid = null,
            epId = route.epId,
            seasonId = route.seasonId,
            cid = route.cid,
            title = route.title,
            cover = route.cover,
            ownerName = "",
            startPositionMs = route.startPositionMs,
            onBack = onBack,
        )
        is AppRoute.Space -> SpaceScreen(
            mid = route.mid,
            initialName = route.name,
            initialFace = route.face,
            vm = vm,
            onBack = onBack,
            onOpen = onOpen,
        )
        AppRoute.History -> HistoryScreen(vm = vm, onBack = onBack, onOpen = onOpen)
        AppRoute.Favorites -> FavoritesScreen(vm = vm, onBack = onBack, onOpen = onOpen)
        is AppRoute.FavoriteFolder -> FavoriteFolderScreen(
            mediaId = route.mediaId,
            title = route.title,
            vm = vm,
            onBack = onBack,
            onOpen = onOpen,
        )
        AppRoute.Following -> FollowingScreen(vm = vm, onBack = onBack, onOpen = onOpen)
        AppRoute.WatchLater -> WatchLaterScreen(vm = vm, onBack = onBack, onOpen = onOpen)
        AppRoute.Settings -> SettingsScreen(vm = vm, onBack = onBack, onOpen = onOpen)
        AppRoute.About -> AboutScreen(onBack = onBack)
    }
}
