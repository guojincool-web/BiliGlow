package com.itoseo.biliglow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.layout.Scaffold
import com.itos.coui.layout.rememberCouiImeInsets
import com.itos.coui.search.SearchBar
import com.itos.coui.search.rememberCouiSearchBarState
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.itoseo.biliglow.BiliGlowApplication
import com.itoseo.biliglow.BiliGlowViewModel
import com.itoseo.biliglow.data.BangumiSearchItem
import com.itoseo.biliglow.data.UserSearchItem
import com.itoseo.biliglow.data.VideoItem
import com.itoseo.biliglow.ui.AppRoute
import com.itoseo.biliglow.ui.components.AppIcon
import com.itoseo.biliglow.ui.components.AppIcons
import com.itoseo.biliglow.ui.components.Avatar
import com.itoseo.biliglow.ui.components.BiliImage
import com.itoseo.biliglow.ui.components.EmptyState
import com.itoseo.biliglow.ui.components.ErrorCard
import com.itoseo.biliglow.ui.components.VideoRowCard
import com.itoseo.biliglow.ui.components.formatCount
import com.itoseo.biliglow.ui.components.pressScaleClickable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val searchTargets = listOf("视频", "UP主", "番剧")

private val searchOrders = listOf(
    "totalrank" to "综合",
    "click" to "最多播放",
    "pubdate" to "最新",
)

private data class SearchResults(
    val items: List<VideoItem> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val total: Int = 0,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val moreError: String? = null,
)

private data class UserSearchResults(
    val items: List<UserSearchItem> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val total: Int = 0,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val moreError: String? = null,
)

private data class BangumiSearchResults(
    val items: List<BangumiSearchItem> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val total: Int = 0,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val moreError: String? = null,
)

@Composable
fun SearchScreen(
    vm: BiliGlowViewModel,
    onBack: () -> Unit,
    onOpen: (AppRoute) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) {
        (context.applicationContext as BiliGlowApplication).graph.repository
    }
    val searchHistory by vm.searchHistory.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var activeQuery by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf("totalrank") }
    var searchNonce by remember { mutableIntStateOf(0) }
    var suggestions by remember { mutableStateOf(emptyList<String>()) }
    var hotWords by remember { mutableStateOf(emptyList<String>()) }
    var results by remember { mutableStateOf(SearchResults()) }
    var userResults by remember { mutableStateOf(UserSearchResults()) }
    var bangumiResults by remember { mutableStateOf(BangumiSearchResults()) }
    var searchType by rememberSaveable { mutableIntStateOf(0) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val colors = CouiTheme.colorScheme

    LaunchedEffect(Unit) {
        hotWords = runCatching { repository.hotSearch() }.getOrDefault(emptyList())
    }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.isEmpty() || q == activeQuery) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(260)
        suggestions = runCatching { repository.suggestions(q) }.getOrDefault(emptyList())
    }

    LaunchedEffect(activeQuery, searchType, order, searchNonce) {
        val q = activeQuery.trim()
        if (q.isEmpty()) {
            results = SearchResults()
            userResults = UserSearchResults()
            bangumiResults = BangumiSearchResults()
            return@LaunchedEffect
        }
        val currentOrder = order
        val currentType = searchType
        val currentNonce = searchNonce
        when (currentType) {
            0 -> {
                results = SearchResults(loading = true)
                try {
                    val pageResult = repository.searchVideos(q, 1, currentOrder)
                    if (activeQuery.trim() == q && searchType == 0 &&
                        order == currentOrder && searchNonce == currentNonce
                    ) {
                        results = SearchResults(
                            items = pageResult.items,
                            page = pageResult.page,
                            totalPages = pageResult.totalPages,
                            total = pageResult.total,
                        )
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (throwable: Throwable) {
                    if (activeQuery.trim() == q && searchType == 0 &&
                        order == currentOrder && searchNonce == currentNonce
                    ) {
                        results = SearchResults(error = throwable.message ?: "搜索失败")
                    }
                }
            }
            1 -> {
                userResults = UserSearchResults(loading = true)
                try {
                    val pageResult = repository.searchUsers(q, 1)
                    if (activeQuery.trim() == q && searchType == 1 && searchNonce == currentNonce) {
                        userResults = UserSearchResults(
                            items = pageResult.items,
                            page = pageResult.page,
                            totalPages = pageResult.totalPages,
                            total = pageResult.total,
                        )
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (throwable: Throwable) {
                    if (activeQuery.trim() == q && searchType == 1 && searchNonce == currentNonce) {
                        userResults = UserSearchResults(error = throwable.message ?: "搜索失败")
                    }
                }
            }
            else -> {
                bangumiResults = BangumiSearchResults(loading = true)
                try {
                    val pageResult = repository.searchBangumi(q, 1)
                    if (activeQuery.trim() == q && searchType == 2 && searchNonce == currentNonce) {
                        bangumiResults = BangumiSearchResults(
                            items = pageResult.items,
                            page = pageResult.page,
                            totalPages = pageResult.totalPages,
                            total = pageResult.total,
                        )
                    }
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (throwable: Throwable) {
                    if (activeQuery.trim() == q && searchType == 2 && searchNonce == currentNonce) {
                        bangumiResults = BangumiSearchResults(error = throwable.message ?: "搜索失败")
                    }
                }
            }
        }
    }

    fun hideInput() {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
    }

    fun submit(text: String) {
        val q = text.trim()
        if (q.isEmpty()) {
            return
        }
        hideInput()
        query = q
        activeQuery = q
        searchNonce += 1
        vm.addSearchHistory(q)
    }

    fun loadMore() {
        if (searchType != 0) return
        val current = results
        if (current.loading || current.loadingMore || current.error != null || current.moreError != null) return
        if (current.page >= current.totalPages) return
        val q = activeQuery.trim()
        if (q.isEmpty()) return
        val currentOrder = order
        val currentNonce = searchNonce
        val nextPage = current.page + 1
        results = current.copy(loadingMore = true, moreError = null)
        scope.launch {
            try {
                val pageResult = repository.searchVideos(q, nextPage, currentOrder)
                if (activeQuery.trim() == q && searchType == 0 &&
                    order == currentOrder && searchNonce == currentNonce
                ) {
                    results = results.copy(
                        items = results.items + pageResult.items,
                        page = pageResult.page,
                        totalPages = pageResult.totalPages,
                        total = pageResult.total,
                        loadingMore = false,
                        moreError = null,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                if (activeQuery.trim() == q && searchType == 0 &&
                    order == currentOrder && searchNonce == currentNonce
                ) {
                    results = results.copy(
                        loadingMore = false,
                        moreError = throwable.message ?: "加载更多失败",
                    )
                }
            }
        }
    }

    fun loadMoreUsers() {
        if (searchType != 1) return
        val current = userResults
        if (current.loading || current.loadingMore || current.error != null || current.moreError != null) return
        if (current.page >= current.totalPages) return
        val q = activeQuery.trim()
        if (q.isEmpty()) return
        val currentNonce = searchNonce
        val nextPage = current.page + 1
        userResults = current.copy(loadingMore = true, moreError = null)
        scope.launch {
            try {
                val pageResult = repository.searchUsers(q, nextPage)
                if (activeQuery.trim() == q && searchType == 1 && searchNonce == currentNonce) {
                    val existing = userResults.items.map { it.mid }.toMutableSet()
                    userResults = userResults.copy(
                        items = userResults.items + pageResult.items.filter { existing.add(it.mid) },
                        page = pageResult.page,
                        totalPages = pageResult.totalPages,
                        total = pageResult.total,
                        loadingMore = false,
                        moreError = null,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                if (activeQuery.trim() == q && searchType == 1 && searchNonce == currentNonce) {
                    userResults = userResults.copy(
                        loadingMore = false,
                        moreError = throwable.message ?: "加载更多失败",
                    )
                }
            }
        }
    }

    fun loadMoreBangumi() {
        if (searchType != 2) return
        val current = bangumiResults
        if (current.loading || current.loadingMore || current.error != null || current.moreError != null) return
        if (current.page >= current.totalPages) return
        val q = activeQuery.trim()
        if (q.isEmpty()) return
        val currentNonce = searchNonce
        val nextPage = current.page + 1
        bangumiResults = current.copy(loadingMore = true, moreError = null)
        scope.launch {
            try {
                val pageResult = repository.searchBangumi(q, nextPage)
                if (activeQuery.trim() == q && searchType == 2 && searchNonce == currentNonce) {
                    val existing = bangumiResults.items.map { it.seasonId }.toMutableSet()
                    bangumiResults = bangumiResults.copy(
                        items = bangumiResults.items + pageResult.items.filter { existing.add(it.seasonId) },
                        page = pageResult.page,
                        totalPages = pageResult.totalPages,
                        total = pageResult.total,
                        loadingMore = false,
                        moreError = null,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                if (activeQuery.trim() == q && searchType == 2 && searchNonce == currentNonce) {
                    bangumiResults = bangumiResults.copy(
                        loadingMore = false,
                        moreError = throwable.message ?: "加载更多失败",
                    )
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(rememberCouiImeInsets()),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            topBar = {
                SearchTopBar(
                    query = query,
                    onQueryChange = { value ->
                        query = value
                        if (value.isBlank()) {
                            activeQuery = ""
                            results = SearchResults()
                            userResults = UserSearchResults()
                            bangumiResults = BangumiSearchResults()
                            suggestions = emptyList()
                        }
                    },
                    onSearch = { submit(query) },
                    onCancel = onBack,
                )
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding),
            ) {
                val q = query.trim()
                val showingSuggestions = q.isNotEmpty() && (activeQuery.isEmpty() || q != activeQuery.trim())
                when {
                    q.isEmpty() -> SearchDiscovery(
                        history = searchHistory,
                        hotWords = hotWords,
                        onPick = { submit(it) },
                        onClearHistory = { vm.clearSearchHistory() },
                    )
                    showingSuggestions -> SearchSuggestions(
                        query = q,
                        suggestions = suggestions,
                        onPick = { submit(it) },
                        onSearch = { submit(q) },
                    )
                    else -> Column(Modifier.fillMaxSize()) {
                        val loadingNow = when (searchType) {
                            0 -> results.loading
                            1 -> userResults.loading
                            else -> bangumiResults.loading
                        }
                        val errorNow = when (searchType) {
                            0 -> results.error
                            1 -> userResults.error
                            else -> bangumiResults.error
                        }
                        val totalNow = when (searchType) {
                            0 -> results.total
                            1 -> userResults.total
                            else -> bangumiResults.total
                        }
                        val emptyNow = when (searchType) {
                            0 -> results.items.isEmpty()
                            1 -> userResults.items.isEmpty()
                            else -> bangumiResults.items.isEmpty()
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SegmentedControl(
                                modifier = Modifier.fillMaxWidth(),
                                labels = searchTargets,
                                selectedIndex = searchType,
                                onSelected = { index ->
                                    if (index != searchType) {
                                        searchType = index
                                    }
                                },
                            )
                            if (!loadingNow && errorNow == null && totalNow > 0) {
                                CouiText(
                                    text = "搜索“${activeQuery.trim()}” · 共 ${formatCount(totalNow.toLong())} 个结果",
                                    kind = CouiTextKind.GroupFooter,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Start,
                                )
                            }
                            if (searchType == 0) {
                                SegmentedControl(
                                    modifier = Modifier.fillMaxWidth(),
                                    labels = searchOrders.map { it.second },
                                    selectedIndex = searchOrders.indexOfFirst { it.first == order }.coerceAtLeast(0),
                                    onSelected = { index ->
                                        val next = searchOrders.getOrNull(index)?.first
                                        if (next != null && next != order) {
                                            order = next
                                            searchNonce += 1
                                        }
                                    },
                                )
                            }
                        }
                        Box(Modifier.fillMaxWidth().weight(1f)) {
                            when {
                                loadingNow -> SearchResultSkeleton()
                                errorNow != null -> Box(Modifier.fillMaxSize().padding(16.dp)) {
                                    ErrorCard(
                                        message = errorNow ?: "搜索失败",
                                        onRetry = { searchNonce += 1 },
                                    )
                                }
                                emptyNow -> EmptyState(
                                    icon = AppIcons.Search,
                                    title = when (searchType) {
                                        0 -> "没有找到相关视频"
                                        1 -> "没有找到相关 UP 主"
                                        else -> "没有找到相关番剧"
                                    },
                                    description = "换个关键词试试，或减少筛选条件。",
                                    modifier = Modifier.fillMaxSize(),
                                )
                                searchType == 0 -> LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    itemsIndexed(
                                        items = results.items,
                                        key = { index, item -> "${item.bvid}_$index" },
                                    ) { _, video ->
                                        VideoRowCard(
                                            video = video,
                                            onClick = {
                                                onOpen(AppRoute.Video(video.bvid, video.title, video.cover))
                                            },
                                        )
                                    }
                                    item(key = "search_footer") {
                                        SearchFooter(
                                            loadingMore = results.loadingMore,
                                            page = results.page,
                                            totalPages = results.totalPages,
                                            moreError = results.moreError,
                                            onLoadMore = { loadMore() },
                                            onRetry = {
                                                results = results.copy(moreError = null)
                                                loadMore()
                                            },
                                        )
                                    }
                                }
                                searchType == 1 -> LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    items(userResults.items, key = { "user_${it.mid}" }) { user ->
                                        SearchUserRow(
                                            user = user,
                                            onClick = {
                                                onOpen(AppRoute.Space(user.mid, user.name, user.face))
                                            },
                                        )
                                    }
                                    item(key = "search_footer") {
                                        SearchFooter(
                                            loadingMore = userResults.loadingMore,
                                            page = userResults.page,
                                            totalPages = userResults.totalPages,
                                            moreError = userResults.moreError,
                                            onLoadMore = { loadMoreUsers() },
                                            onRetry = {
                                                userResults = userResults.copy(moreError = null)
                                                loadMoreUsers()
                                            },
                                        )
                                    }
                                }
                                else -> LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    items(bangumiResults.items, key = { "bangumi_${it.seasonId}" }) { item ->
                                        SearchBangumiRow(
                                            item = item,
                                            onClick = {
                                                onOpen(AppRoute.Bangumi(item.seasonId, item.title, item.cover))
                                            },
                                        )
                                    }
                                    item(key = "search_footer") {
                                        SearchFooter(
                                            loadingMore = bangumiResults.loadingMore,
                                            page = bangumiResults.page,
                                            totalPages = bangumiResults.totalPages,
                                            moreError = bangumiResults.moreError,
                                            onLoadMore = { loadMoreBangumi() },
                                            onRetry = {
                                                bangumiResults = bangumiResults.copy(moreError = null)
                                                loadMoreBangumi()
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

@Composable
private fun SearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onCancel: () -> Unit,
) {
    val search = rememberCouiSearchBarState(expanded = true)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        SearchBar(
            state = search,
            query = query,
            onQueryChange = onQueryChange,
            onExpandedChange = { expanded -> if (!expanded) onCancel() },
            placeholder = "搜索视频、UP 主、番剧或关键词",
            cancelText = "取消",
            clearDescription = "清除输入",
            onSearch = onSearch,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchDiscovery(
    history: List<String>,
    hotWords: List<String>,
    onPick: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (history.isNotEmpty()) {
            item(key = "history_header") {
                SearchSectionHeader(title = "最近搜索") {
                    CouiButton(onClick = onClearHistory, style = CouiButtonStyle.Transparent) {
                        CouiText(text = "清空", kind = CouiTextKind.Button, maxLines = 1)
                    }
                }
            }
            item(key = "history") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    history.forEach { word ->
                        SearchWordChip(text = word, onClick = { onPick(word) })
                    }
                }
            }
        }
        item(key = "hot_header") {
            SearchSectionHeader(title = "热门搜索")
        }
        if (hotWords.isEmpty()) {
            item(key = "hot_empty") {
                CouiText(
                    text = "暂时没有获取到热门搜索，直接输入关键词搜索吧。",
                    kind = CouiTextKind.ItemSummary,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    maxLines = 2,
                    textAlign = TextAlign.Start,
                )
            }
        } else {
            item(key = "hot") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    hotWords.forEachIndexed { index, word ->
                        SearchWordChip(
                            text = word,
                            highlight = index < 3,
                            onClick = { onPick(word) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(
    title: String,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CouiText(
            text = title,
            kind = CouiTextKind.ItemTitle,
            color = CouiTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        action?.invoke()
    }
}

@Composable
private fun SearchWordChip(
    text: String,
    onClick: () -> Unit,
    highlight: Boolean = false,
) {
    val colors = CouiTheme.colorScheme
    CouiButton(
        onClick = onClick,
        style = if (highlight) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
    ) {
        CouiText(
            text = text,
            kind = CouiTextKind.Button,
            color = if (highlight) colors.onAccent else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchSuggestions(
    query: String,
    suggestions: List<String>,
    onPick: (String) -> Unit,
    onSearch: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
    ) {
        item(key = "search_direct") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSearch)
                    .padding(horizontal = 20.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                AppIcon(
                    icon = AppIcons.Search,
                    contentDescription = null,
                    tint = CouiTheme.colorScheme.accent,
                    size = 19.dp,
                )
                CouiText(
                    text = "搜索 “$query”",
                    kind = CouiTextKind.ItemTitle,
                    color = CouiTheme.colorScheme.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        items(suggestions, key = { "suggest_$it" }) { word ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(word) }
                    .padding(horizontal = 20.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                AppIcon(
                    icon = AppIcons.Search,
                    contentDescription = null,
                    tint = CouiTheme.colorScheme.onSurfaceVariant,
                    size = 18.dp,
                )
                CouiText(
                    text = word,
                    kind = CouiTextKind.ItemTitle,
                    color = CouiTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SearchResultSkeleton() {
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SearchSkeletonRow()
        SearchSkeletonRow()
        SearchSkeletonRow()
        SearchSkeletonRow()
        SearchSkeletonRow()
    }
}

@Composable
private fun SearchSkeletonRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        com.itoseo.biliglow.ui.components.SkeletonBox(
            modifier = Modifier
                .width(148.dp)
                .height(84.dp),
            shape = CouiShape(18.dp, 2f),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            com.itoseo.biliglow.ui.components.SkeletonBox(Modifier.fillMaxWidth().height(14.dp))
            com.itoseo.biliglow.ui.components.SkeletonBox(Modifier.fillMaxWidth(0.72f).height(14.dp))
            com.itoseo.biliglow.ui.components.SkeletonBox(Modifier.fillMaxWidth(0.46f).height(10.dp))
        }
    }
}

@Composable
private fun SearchUserRow(
    user: UserSearchItem,
    onClick: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val meta = buildString {
        if (user.official.isNotBlank()) {
            append(user.official)
            append(" · ")
        }
        append(formatCount(user.fans))
        append("粉丝 · ")
        append(user.videos)
        append("个视频")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(url = user.face, name = user.name, size = 48.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CouiText(
                text = user.name.ifBlank { "匿名用户" },
                kind = CouiTextKind.ItemTitle,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
            CouiText(
                text = meta,
                kind = CouiTextKind.GroupFooter,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
            if (user.sign.isNotBlank()) {
                CouiText(
                    text = user.sign,
                    kind = CouiTextKind.ItemSummary,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                )
            }
        }
    }
}

@Composable
private fun SearchBangumiRow(
    item: BangumiSearchItem,
    onClick: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val meta = buildString {
        if (item.typeName.isNotBlank()) append(item.typeName)
        if (item.indexShow.isNotBlank()) {
            if (isNotEmpty()) append(" · ")
            append(item.indexShow)
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.width(96.dp).aspectRatio(3f / 4f)) {
            BiliImage(
                url = item.cover,
                modifier = Modifier.fillMaxSize(),
                shape = CouiShape(16.dp, 2f),
                resizeSpec = "@400w.webp",
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CouiText(
                text = item.title,
                kind = CouiTextKind.ItemTitle,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
            if (meta.isNotBlank()) {
                CouiText(
                    text = meta,
                    kind = CouiTextKind.GroupFooter,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    textAlign = TextAlign.Start,
                )
            }
            if (item.desc.isNotBlank()) {
                CouiText(
                    text = item.desc,
                    kind = CouiTextKind.ItemSummary,
                    color = colors.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                )
            }
        }
    }
}

@Composable
private fun SearchFooter(
    loadingMore: Boolean,
    page: Int,
    totalPages: Int,
    moreError: String?,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    LaunchedEffect(page, totalPages, moreError) {
        if (!loadingMore && moreError == null && page < totalPages) onLoadMore()
    }
    Box(
        modifier = Modifier.fillMaxWidth().padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            moreError != null -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CouiShape(18.dp, 2f))
                        .background(CouiTheme.colorScheme.accent.copy(alpha = 0.10f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CouiText(
                        text = moreError,
                        kind = CouiTextKind.GroupFooter,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        modifier = Modifier.weight(1f),
                    )
                    CouiButton(onClick = onRetry) {
                        CouiText(text = "重试", kind = CouiTextKind.Button)
                    }
                }
            }
            loadingMore -> {
                CouiText(
                    text = "正在加载更多结果…",
                    kind = CouiTextKind.GroupFooter,
                    color = CouiTheme.colorScheme.accent,
                    maxLines = 1,
                )
            }
            page >= totalPages -> {
                CouiText(
                    text = "没有更多结果了",
                    kind = CouiTextKind.GroupFooter,
                    color = CouiTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
