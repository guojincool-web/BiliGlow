package com.itoseo.biliglow.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class BiliPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("biliglow_prefs", Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!) }
            .getOrDefault(ThemeMode.SYSTEM)
        set(value) = prefs.edit().putString(KEY_THEME, value.name).apply()

    var danmakuEnabled: Boolean
        get() = prefs.getBoolean(KEY_DANMAKU, true)
        set(value) = prefs.edit().putBoolean(KEY_DANMAKU, value).apply()

    var autoNext: Boolean
        get() = prefs.getBoolean(KEY_AUTO_NEXT, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_NEXT, value).apply()

    var reduceVisualEffects: Boolean
        get() = prefs.getBoolean(KEY_REDUCE_EFFECTS, isSoftwareRenderingEmulator())
        set(value) = prefs.edit().putBoolean(KEY_REDUCE_EFFECTS, value).apply()

    var playbackSpeed: Float
        get() = prefs.getFloat(KEY_PLAYBACK_SPEED, 1f).coerceIn(0.5f, 2f)
        set(value) = prefs.edit().putFloat(KEY_PLAYBACK_SPEED, value.coerceIn(0.5f, 2f)).apply()

    val settings: AppSettings
        get() = AppSettings(
            themeMode = themeMode,
            danmakuEnabled = danmakuEnabled,
            autoNext = autoNext,
            reduceVisualEffects = reduceVisualEffects,
        )

    fun loadHistory(): List<HistoryEntry> = runCatching {
        val array = JSONArray(prefs.getString(KEY_HISTORY, "[]") ?: "[]")
        buildList {
            for (index in 0 until array.length()) {
                val json = array.optJSONObject(index) ?: continue
                val entry = runCatching { decodeHistory(json) }.getOrNull() ?: continue
                add(entry)
            }
        }.sortedByDescending { it.updatedAt }
    }.getOrDefault(emptyList())

    fun saveHistory(entries: List<HistoryEntry>) {
        val array = JSONArray()
        entries.take(MAX_HISTORY).forEach { array.put(encodeHistory(it)) }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    fun upsertHistory(entry: HistoryEntry, current: List<HistoryEntry>): List<HistoryEntry> {
        val next = buildList {
            add(entry)
            current.filterNot { it.key == entry.key }.forEach { add(it) }
        }.sortedByDescending { it.updatedAt }
            .take(MAX_HISTORY)
        saveHistory(next)
        return next
    }

    fun removeHistory(key: String, current: List<HistoryEntry>): List<HistoryEntry> {
        val next = current.filterNot { it.key == key }
        saveHistory(next)
        return next
    }

    fun clearHistory(): List<HistoryEntry> {
        saveHistory(emptyList())
        return emptyList()
    }

    fun loadSearchHistory(): List<String> = runCatching {
        val array = JSONArray(prefs.getString(KEY_SEARCH_HISTORY, "[]") ?: "[]")
        buildList {
            for (index in 0 until array.length()) {
                val value = array.optString(index, "").trim()
                if (value.isNotEmpty()) add(value)
            }
        }
    }.getOrDefault(emptyList())

    fun addSearchHistory(query: String, current: List<String>): List<String> {
        val next = buildList {
            add(query)
            current.filterNot { it == query }.forEach { add(it) }
        }.take(20)
        val array = JSONArray()
        next.forEach { array.put(it) }
        prefs.edit().putString(KEY_SEARCH_HISTORY, array.toString()).apply()
        return next
    }

    fun clearSearchHistory(): List<String> {
        prefs.edit().putString(KEY_SEARCH_HISTORY, "[]").apply()
        return emptyList()
    }

    fun cachedUser(): UserInfo? = runCatching {
        val raw = prefs.getString(KEY_USER, null) ?: return null
        val json = JSONObject(raw)
        UserInfo(
            mid = json.optLong("mid"),
            name = json.optString("name"),
            face = json.optString("face"),
            level = json.optInt("level"),
            coins = json.optDouble("coins", 0.0),
            following = if (json.has("following")) json.optInt("following") else null,
            follower = if (json.has("follower")) json.optInt("follower") else null,
            vipLabel = json.optString("vipLabel"),
            sign = json.optString("sign"),
        )
    }.getOrNull()

    fun saveUser(user: UserInfo?) {
        if (user == null) {
            prefs.edit().remove(KEY_USER).apply()
            return
        }
        val json = JSONObject()
            .put("mid", user.mid)
            .put("name", user.name)
            .put("face", user.face)
            .put("level", user.level)
            .put("coins", user.coins)
            .put("vipLabel", user.vipLabel)
            .put("sign", user.sign)
        user.following?.let { json.put("following", it) }
        user.follower?.let { json.put("follower", it) }
        prefs.edit().putString(KEY_USER, json.toString()).apply()
    }

    private fun encodeHistory(entry: HistoryEntry): JSONObject = JSONObject()
        .put("bvid", entry.bvid)
        .put("aid", entry.aid)
        .put("cid", entry.cid)
        .put("epId", entry.epId)
        .put("seasonId", entry.seasonId)
        .put("title", entry.title)
        .put("cover", entry.cover)
        .put("ownerName", entry.ownerName)
        .put("pageIndex", entry.pageIndex)
        .put("pagePart", entry.pagePart)
        .put("positionMs", entry.positionMs)
        .put("durationMs", entry.durationMs)
        .put("totalPages", entry.totalPages)
        .put("updatedAt", entry.updatedAt)

    private fun decodeHistory(json: JSONObject): HistoryEntry = HistoryEntry(
        bvid = json.optString("bvid"),
        aid = json.optLong("aid"),
        cid = json.optLong("cid"),
        epId = json.optLong("epId"),
        seasonId = json.optLong("seasonId"),
        title = json.optString("title"),
        cover = json.optString("cover"),
        ownerName = json.optString("ownerName"),
        pageIndex = json.optInt("pageIndex"),
        pagePart = json.optString("pagePart"),
        positionMs = json.optLong("positionMs"),
        durationMs = json.optLong("durationMs"),
        totalPages = json.optInt("totalPages", 1),
        updatedAt = json.optLong("updatedAt"),
    )

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_DANMAKU = "danmaku_enabled"
        const val KEY_AUTO_NEXT = "auto_next"
        const val KEY_REDUCE_EFFECTS = "reduce_visual_effects"
        const val KEY_PLAYBACK_SPEED = "playback_speed"
        const val KEY_HISTORY = "local_history"
        const val KEY_SEARCH_HISTORY = "search_history"
        const val KEY_USER = "cached_user"
        const val MAX_HISTORY = 200
    }
}
