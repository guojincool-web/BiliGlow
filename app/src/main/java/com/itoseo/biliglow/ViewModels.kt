package com.itoseo.biliglow

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.itoseo.biliglow.data.AppSettings
import com.itoseo.biliglow.data.HistoryEntry
import com.itoseo.biliglow.data.ThemeMode
import com.itoseo.biliglow.data.UserInfo
import com.itoseo.biliglow.data.VideoItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BiliGlowViewModel(application: Application) : AndroidViewModel(application) {
    private val graph = (application as BiliGlowApplication).graph
    private val repository = graph.repository
    private val prefs = graph.prefs

    private val _session = MutableStateFlow(prefs.cachedUser())
    val session: StateFlow<UserInfo?> = _session.asStateFlow()

    private val _themeMode = MutableStateFlow(prefs.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _settings = MutableStateFlow(prefs.settings)
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _history = MutableStateFlow(prefs.loadHistory())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _searchHistory = MutableStateFlow(prefs.loadSearchHistory())
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private val _commentsRevision = MutableStateFlow(0L)
    val commentsRevision: StateFlow<Long> = _commentsRevision.asStateFlow()

    init {
        viewModelScope.launch {
            graph.api.ensureFingerprint()
            refreshSession()
        }
    }

    suspend fun fetchSession(): UserInfo? = repository.fetchNavUser()

    fun applySession(user: UserInfo?) {
        _session.value = user
        prefs.saveUser(user)
    }

    fun refreshSession() {
        viewModelScope.launch {
            runCatching { repository.fetchNavUser() }
                .onSuccess { user -> applySession(user) }
        }
    }

    fun completeQrLogin() {
        viewModelScope.launch {
            runCatching { repository.fetchNavUser() }
                .onSuccess { user -> if (user != null) applySession(user) }
        }
    }

    fun logout(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.logout() }
            applySession(null)
            onDone()
        }
    }

    /** 回复页内的写操作完成后，让仍留在返回栈中的视频详情页刷新评论列表。 */
    fun refreshComments() {
        _commentsRevision.value += 1L
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.themeMode = mode
        _themeMode.value = mode
    }

    fun setDanmakuEnabled(enabled: Boolean) {
        prefs.danmakuEnabled = enabled
        _settings.update { it.copy(danmakuEnabled = enabled) }
    }

    fun setAutoNext(enabled: Boolean) {
        prefs.autoNext = enabled
        _settings.update { it.copy(autoNext = enabled) }
    }

    fun setReduceVisualEffects(enabled: Boolean) {
        prefs.reduceVisualEffects = enabled
        _settings.update { it.copy(reduceVisualEffects = enabled) }
    }

    fun persistHistory(entry: HistoryEntry) {
        _history.value = prefs.upsertHistory(entry, _history.value)
    }

    fun removeHistory(key: String) {
        _history.value = prefs.removeHistory(key, _history.value)
    }

    fun clearHistory() {
        _history.value = prefs.clearHistory()
    }

    fun addSearchHistory(query: String) {
        val value = query.trim()
        if (value.isEmpty()) return
        _searchHistory.value = prefs.addSearchHistory(value, _searchHistory.value)
    }

    fun clearSearchHistory() {
        _searchHistory.value = prefs.clearSearchHistory()
    }
}

data class HomeUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val banners: List<VideoItem> = emptyList(),
    val videos: List<VideoItem> = emptyList(),
    val loadingMore: Boolean = false,
    val loadMoreError: String? = null,
    val endReached: Boolean = false,
) {
    val isEmpty: Boolean get() = !loading && error == null && videos.isEmpty() && banners.isEmpty()
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as BiliGlowApplication).graph.repository
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var nextFreshIdx = 1
    private var job: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        job?.cancel()
        job = viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = it.videos.isEmpty(),
                    refreshing = it.videos.isNotEmpty(),
                    error = null,
                    loadMoreError = null,
                )
            }
            try {
                val result = coroutineScope {
                    val banners = async {
                        try {
                            repository.popular(1).first.take(6)
                        } catch (cancel: CancellationException) {
                            throw cancel
                        } catch (throwable: Throwable) {
                            Log.w("BiliGlow", "home banners failed", throwable)
                            emptyList()
                        }
                    }
                    val feed = repository.homeFeed(1)
                    banners.await() to feed
                }
                val (banners, feed) = result
                nextFreshIdx = 2
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        banners = banners,
                        videos = feed,
                        endReached = feed.isEmpty(),
                        error = null,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = throwable.message ?: "推荐加载失败",
                    )
                }
            }
        }
    }

    fun loadMore() {
        val current = _state.value
        if (current.loading || current.loadingMore || current.endReached || current.loadMoreError != null) return
        _state.update { it.copy(loadingMore = true, loadMoreError = null) }
        viewModelScope.launch {
            try {
                val feed = repository.homeFeed(nextFreshIdx)
                nextFreshIdx += 1
                _state.update { state ->
                    val existing = state.videos.map { it.bvid }.toMutableSet()
                    val merged = buildList {
                        addAll(state.videos)
                        feed.forEach { item -> if (existing.add(item.bvid)) add(item) }
                    }
                    state.copy(
                        videos = merged,
                        loadingMore = false,
                        endReached = feed.isEmpty(),
                        loadMoreError = null,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                _state.update {
                    it.copy(loadingMore = false, loadMoreError = throwable.message ?: "加载更多失败")
                }
            }
        }
    }

    fun retryLoadMore() {
        _state.update { it.copy(loadMoreError = null) }
        loadMore()
    }
}

data class PopularUiState(
    val segment: Int = 0,
    val popular: List<VideoItem> = emptyList(),
    val popularLoading: Boolean = true,
    val popularError: String? = null,
    val popularEnd: Boolean = false,
    val popularLoadingMore: Boolean = false,
    val ranking: List<VideoItem> = emptyList(),
    val rankingLoading: Boolean = false,
    val rankingError: String? = null,
    val categoryId: Int = 0,
) {
    val currentLoading: Boolean get() = if (segment == 0) popularLoading else rankingLoading
}

class PopularViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as BiliGlowApplication).graph.repository
    private val _state = MutableStateFlow(PopularUiState())
    val state: StateFlow<PopularUiState> = _state.asStateFlow()
    private var popularPage = 1
    private var job: Job? = null
    private var lastPopularRequestWasReset = true

    init {
        loadPopular(reset = true)
    }

    fun selectSegment(segment: Int) {
        _state.update { it.copy(segment = segment) }
        if (segment == 1 && _state.value.ranking.isEmpty() && !_state.value.rankingLoading) {
            loadRanking(_state.value.categoryId)
        }
    }

    fun refresh() {
        if (_state.value.segment == 0) loadPopular(reset = true) else loadRanking(_state.value.categoryId)
    }

    private fun loadPopular(reset: Boolean) {
        if (!reset && (_state.value.popularLoading || _state.value.popularLoadingMore || _state.value.popularEnd)) return
        job?.cancel()
        lastPopularRequestWasReset = reset
        val page = if (reset) 1 else popularPage + 1
        _state.update {
            it.copy(
                popularLoading = reset && it.popular.isEmpty(),
                popularError = null,
                popularLoadingMore = !reset,
                popularEnd = if (reset) false else it.popularEnd,
            )
        }
        job = viewModelScope.launch {
            try {
                val (items, noMore) = repository.popular(page)
                popularPage = page
                _state.update { state ->
                    val merged = if (reset) items else {
                        val existing = state.popular.map { it.bvid }.toMutableSet()
                        buildList {
                            addAll(state.popular)
                            items.forEach { if (existing.add(it.bvid)) add(it) }
                        }
                    }
                    state.copy(
                        popular = merged,
                        popularLoading = false,
                        popularLoadingMore = false,
                        popularError = null,
                        popularEnd = noMore || items.isEmpty(),
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                _state.update {
                    it.copy(
                        popularLoading = false,
                        popularLoadingMore = false,
                        popularError = throwable.message ?: "热门加载失败",
                    )
                }
            }
        }
    }

    fun loadMorePopular() {
        if (_state.value.popularLoadingMore || _state.value.popularEnd) return
        loadPopular(reset = false)
    }

    fun retryPopular() {
        loadPopular(reset = lastPopularRequestWasReset)
    }

    fun selectRankingCategory(rid: Int) {
        if (rid == _state.value.categoryId && _state.value.ranking.isNotEmpty()) return
        _state.update { it.copy(categoryId = rid) }
        loadRanking(rid)
    }

    private fun loadRanking(rid: Int) {
        job?.cancel()
        _state.update { it.copy(rankingLoading = true, rankingError = null) }
        job = viewModelScope.launch {
            try {
                val items = repository.ranking(rid)
                _state.update {
                    it.copy(
                        ranking = items,
                        rankingLoading = false,
                        rankingError = null,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                _state.update {
                    it.copy(
                        rankingLoading = false,
                        rankingError = throwable.message ?: "排行榜加载失败",
                    )
                }
            }
        }
    }
}

data class BangumiUiState(
    val seasonType: Int = 1,
    val sort: Int = 2,
    val items: List<com.itoseo.biliglow.data.BangumiItem> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val end: Boolean = false,
    val total: Int = 0,
)

class BangumiViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as BiliGlowApplication).graph.repository
    private val _state = MutableStateFlow(BangumiUiState())
    val state: StateFlow<BangumiUiState> = _state.asStateFlow()
    private var page = 1
    private var job: Job? = null
    private var lastRequestWasReset = true

    init {
        load(reset = true)
    }

    fun refresh() = load(reset = true)

    fun selectSeasonType(type: Int) {
        if (type == _state.value.seasonType) return
        _state.update { it.copy(seasonType = type, items = emptyList(), loading = true, error = null, end = false) }
        load(reset = true)
    }

    fun selectSort(sort: Int) {
        if (sort == _state.value.sort) return
        _state.update { it.copy(sort = sort, items = emptyList(), loading = true, error = null, end = false) }
        load(reset = true)
    }

    private fun load(reset: Boolean) {
        if (!reset && (_state.value.loadingMore || _state.value.end || _state.value.loading)) return
        job?.cancel()
        lastRequestWasReset = reset
        val current = _state.value
        val targetPage = if (reset) 1 else page + 1
        _state.update {
            it.copy(
                loading = reset && it.items.isEmpty(),
                loadingMore = !reset,
                error = null,
                end = if (reset) false else it.end,
            )
        }
        job = viewModelScope.launch {
            try {
                val result = repository.bangumiIndex(current.seasonType, current.sort, targetPage)
                page = targetPage
                _state.update { state ->
                    val merged = if (reset) result.items else state.items + result.items
                    state.copy(
                        items = merged,
                        loading = false,
                        loadingMore = false,
                        error = null,
                        end = !result.hasNext || result.items.isEmpty(),
                        total = result.total,
                    )
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                _state.update {
                    it.copy(
                        loading = false,
                        loadingMore = false,
                        error = throwable.message ?: "番剧加载失败",
                    )
                }
            }
        }
    }

    fun loadMore() {
        load(reset = false)
    }

    fun retry() {
        load(reset = lastRequestWasReset)
    }
}
