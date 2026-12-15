package com.itoseo.biliglow.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.text.Html
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BiliRepository(
    private val api: BiliApi,
) {
    // ---------- 登录与用户 ----------

    suspend fun fetchNavUser(): UserInfo? {
        val data = api.nav().obj("data") ?: return null
        if (!data.bool("isLogin")) return null
        val base = UserInfo(
            mid = data.num("mid"),
            name = data.str("uname"),
            face = normalizeUrl(data.str("face")),
            level = data.obj("level_info")?.num("current_level")?.toInt() ?: 0,
            coins = data.dbl("money"),
            vipLabel = data.obj("vip_label")?.str("text").orEmpty(),
            sign = data.str("sign"),
        )
        val withStats = runCatching {
            val stat = api.getJson(
                "https://api.bilibili.com/x/relation/stat",
                mapOf("vmid" to base.mid),
            ).obj("data")
            if (stat == null) base else base.copy(
                following = stat.num("following").toInt(),
                follower = stat.num("follower").toInt(),
            )
        }.getOrDefault(base)
        return withStats
    }

    suspend fun generateQr(): QrCodeInfo = api.generateQr()

    suspend fun pollQr(key: String): QrPollResult = api.pollQr(key)

    suspend fun logout() = api.logout()

    // ---------- 首页、热门、排行榜 ----------

    suspend fun homeFeed(freshIdx: Int): List<VideoItem> {
        val wbiParams = mapOf(
            "web_location" to 1430650,
            "y_num" to 4,
            "fresh_type" to 4,
            "feed_version" to "V8",
            "fresh_idx_1h" to freshIdx,
            "fetch_row" to freshIdx,
            "fresh_idx" to freshIdx,
            "brush" to 0,
            "homepage_ver" to 1,
            "ps" to 12,
            "last_y_num" to 5,
            "screen" to "1080x2400",
        )
        val data = runCatching {
            api.getJson(
                "https://api.bilibili.com/x/web-interface/wbi/index/top/feed/rcmd",
                wbiParams,
                signed = true,
            ).obj("data")
        }.getOrNull()
        val wbiItems = data?.arr("item")?.let { parseRcmdItems(it) }.orEmpty()
        if (wbiItems.isNotEmpty()) return wbiItems

        // 旧版推荐接口作为兜底，不需要 WBI 签名。
        val legacy = api.getJson(
            "https://api.bilibili.com/x/web-interface/index/top/rcmd",
            mapOf(
                "fresh_type" to 3,
                "version" to 1,
                "ps" to 12,
                "fresh_idx" to freshIdx,
                "fresh_idx_1h" to freshIdx,
            ),
        ).obj("data")
        return legacy?.arr("item")?.let { parseRcmdItems(it) }.orEmpty()
    }

    private fun parseRcmdItems(array: JSONArray): List<VideoItem> = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val goto = item.str("goto")
            if (goto.isNotEmpty() && goto != "av") continue
            val bvid = item.str("bvid")
            if (bvid.isBlank()) continue
            val owner = item.obj("owner")
            val aid = item.num("aid", item.num("id"))
            if (aid <= 0L) continue
            add(
                VideoItem(
                    bvid = bvid,
                    aid = aid,
                    cid = item.num("cid"),
                    title = htmlText(item.str("title")),
                    cover = normalizeUrl(item.str("pic")),
                    durationSec = item.num("duration"),
                    owner = Owner(
                        mid = owner?.num("mid") ?: 0L,
                        name = owner?.str("name").orEmpty(),
                        face = normalizeUrl(owner?.str("face").orEmpty()),
                    ),
                    stats = parseStats(item.obj("stat")),
                    pubdate = item.num("pubdate"),
                    desc = item.str("desc"),
                ),
            )
        }
    }

    suspend fun popular(page: Int): Pair<List<VideoItem>, Boolean> {
        val data = api.getJson(
            "https://api.bilibili.com/x/web-interface/popular",
            mapOf("ps" to 20, "pn" to page),
        ).obj("data") ?: return emptyList<VideoItem>() to true
        val items = data.arr("list")?.let { parseVideoArray(it) }.orEmpty()
        return items to data.bool("no_more", items.isEmpty())
    }

    suspend fun ranking(rid: Int): List<VideoItem> {
        val data = api.getJson(
            "https://api.bilibili.com/x/web-interface/ranking/v2",
            mapOf("rid" to rid, "type" to "all"),
        ).obj("data")
        return data?.arr("list")?.let { parseVideoArray(it) }.orEmpty()
    }

    // ---------- 搜索 ----------

    suspend fun searchVideos(keyword: String, page: Int, order: String): SearchPage {
        val data = api.getJson(
            "https://api.bilibili.com/x/web-interface/wbi/search/type",
            mapOf(
                "search_type" to "video",
                "keyword" to keyword,
                "page" to page,
                "order" to order,
                "duration" to 0,
                "tids" to 0,
            ),
            signed = true,
        ).obj("data")
        val items = data?.arr("result")?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val json = array.optJSONObject(index) ?: continue
                    val bvid = json.str("bvid")
                    if (bvid.isBlank()) continue
                    add(
                        VideoItem(
                            bvid = bvid,
                            aid = json.num("aid"),
                            title = htmlText(json.str("title")),
                            cover = normalizeUrl(json.str("pic")),
                            durationSec = parseDurationSeconds(json.str("duration")),
                            owner = Owner(
                                mid = json.num("mid"),
                                name = htmlText(json.str("author")),
                                face = "",
                            ),
                            stats = VideoStats(
                                view = json.num("play"),
                                danmaku = json.num("video_review"),
                                favorite = json.num("favorites"),
                                reply = json.num("review"),
                            ),
                            pubdate = json.num("pubdate"),
                            desc = htmlText(json.str("description")),
                            tname = json.str("typename"),
                        ),
                    )
                }
            }
        }.orEmpty()
        return SearchPage(
            items = items,
            page = data?.num("page", page.toLong())?.toInt() ?: page,
            totalPages = data?.num("numPages", 1)?.toInt()?.coerceAtLeast(1) ?: 1,
            total = data?.num("numResults")?.toInt() ?: items.size,
        )
    }

    suspend fun searchUsers(keyword: String, page: Int): UserSearchPage {
        val data = api.getJson(
            "https://api.bilibili.com/x/web-interface/wbi/search/type",
            mapOf(
                "search_type" to "bili_user",
                "keyword" to keyword,
                "page" to page,
            ),
            signed = true,
        ).obj("data")
        val items = data?.arr("result")?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val json = array.optJSONObject(index) ?: continue
                    val mid = json.num("mid")
                    if (mid <= 0L) continue
                    add(
                        UserSearchItem(
                            mid = mid,
                            name = htmlText(json.str("uname")),
                            face = normalizeUrl(json.str("upic")),
                            sign = htmlText(json.str("usign")),
                            official = json.obj("official_verify")?.str("desc").orEmpty(),
                            fans = json.num("fans"),
                            videos = json.num("videos").toInt(),
                        ),
                    )
                }
            }
        }.orEmpty()
        return UserSearchPage(
            items = items,
            page = data?.num("page", page.toLong())?.toInt() ?: page,
            totalPages = data?.num("numPages", 1)?.toInt()?.coerceAtLeast(1) ?: 1,
            total = data?.num("numResults")?.toInt() ?: items.size,
        )
    }

    suspend fun searchBangumi(keyword: String, page: Int): BangumiSearchPage {
        val data = api.getJson(
            "https://api.bilibili.com/x/web-interface/wbi/search/type",
            mapOf(
                "search_type" to "media_bangumi",
                "keyword" to keyword,
                "page" to page,
            ),
            signed = true,
        ).obj("data")
        val items = data?.arr("result")?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val json = array.optJSONObject(index) ?: continue
                    val seasonId = json.num("season_id")
                    if (seasonId <= 0L) continue
                    add(
                        BangumiSearchItem(
                            seasonId = seasonId,
                            title = htmlText(json.str("title")),
                            cover = normalizeUrl(json.str("cover")),
                            typeName = json.str("season_type_name"),
                            indexShow = json.str("index_show"),
                            desc = htmlText(json.str("desc")),
                        ),
                    )
                }
            }
        }.orEmpty()
        return BangumiSearchPage(
            items = items,
            page = data?.num("page", page.toLong())?.toInt() ?: page,
            totalPages = data?.num("numPages", 1)?.toInt()?.coerceAtLeast(1) ?: 1,
            total = data?.num("numResults")?.toInt() ?: items.size,
        )
    }

    suspend fun suggestions(keyword: String): List<String> {
        val result = api.getJson(
            "https://s.search.bilibili.com/main/suggest",
            mapOf("term" to keyword, "main_ver" to "v1"),
        ).obj("result") ?: return emptyList()
        val tags = result.arr("tag") ?: return emptyList()
        return buildList {
            for (index in 0 until tags.length()) {
                val value = tags.optJSONObject(index)?.str("value").orEmpty().trim()
                if (value.isNotEmpty()) add(value)
            }
        }.distinct().take(10)
    }

    suspend fun hotSearch(): List<String> {
        val json = api.getJson(
            "https://s.search.bilibili.com/main/hotword",
            mapOf("limit" to 10),
        )
        val list = json.arr("list") ?: return emptyList()
        return buildList {
            for (index in 0 until list.length()) {
                val item = list.optJSONObject(index) ?: continue
                val keyword = item.str("keyword").ifBlank { item.str("show_name") }
                if (keyword.isNotBlank()) add(keyword)
            }
        }.distinct().take(10)
    }

    // ---------- 视频详情、评论、相关推荐 ----------

    suspend fun videoDetail(bvid: String): VideoDetail {
        val data = api.getJson(
            "https://api.bilibili.com/x/web-interface/view",
            mapOf("bvid" to bvid),
        ).obj("data") ?: throw BiliApiException(-1, "无法读取视频详情")
        val pages = buildList {
            data.arr("pages")?.let { array ->
                for (index in 0 until array.length()) {
                    val page = array.optJSONObject(index) ?: continue
                    add(
                        PageInfo(
                            cid = page.num("cid"),
                            page = page.num("page", (index + 1).toLong()).toInt(),
                            part = htmlText(page.str("part")).ifBlank { "P${index + 1}" },
                            durationSec = page.num("duration"),
                        ),
                    )
                }
            }
        }.ifEmpty {
            listOf(
                PageInfo(
                    cid = data.num("cid"),
                    page = 1,
                    part = "正片",
                    durationSec = data.num("duration"),
                ),
            )
        }
        val owner = data.obj("owner")
        return VideoDetail(
            bvid = data.str("bvid").ifBlank { bvid },
            aid = data.num("aid"),
            title = htmlText(data.str("title")),
            cover = normalizeUrl(data.str("pic")),
            desc = htmlText(data.str("desc").ifBlank { data.str("dynamic") }),
            durationSec = data.num("duration"),
            pubdate = data.num("pubdate"),
            owner = Owner(
                mid = owner?.num("mid") ?: 0L,
                name = owner?.str("name").orEmpty(),
                face = normalizeUrl(owner?.str("face").orEmpty()),
            ),
            stats = parseStats(data.obj("stat")),
            pages = pages,
            tname = data.str("tname").ifBlank { data.str("tname_v2") },
        )
    }

    suspend fun relatedVideos(bvid: String): List<VideoItem> {
        val json = api.getJson(
            "https://api.bilibili.com/x/web-interface/archive/related",
            mapOf("bvid" to bvid),
        )
        val data = json.opt("data")
        return when (data) {
            is JSONArray -> parseVideoArray(data)
            is JSONObject -> data.arr("list")?.let { parseVideoArray(it) }.orEmpty()
            else -> emptyList()
        }.filter { it.bvid != bvid }
    }

    suspend fun comments(
        aid: Long,
        mode: Int,
        cursor: Long,
        ownerMid: Long,
        useCookies: Boolean = false,
    ): CommentPage {
        val data = api.getJson(
            "https://api.bilibili.com/x/v2/reply/main",
            mapOf("type" to 1, "oid" to aid, "mode" to mode, "ps" to 20, "next" to cursor),
            useCookies = useCookies,
        ).obj("data") ?: return CommentPage(emptyList(), 0)
        val upperMid = data.obj("upper")?.num("mid") ?: ownerMid
        val items = buildList {
            data.obj("top")?.obj("upper")?.let { top ->
                parseReply(top, upperMid)?.let { add(it) }
            }
            data.arr("top_replies")?.let { array ->
                for (index in 0 until array.length()) {
                    val reply = array.optJSONObject(index) ?: continue
                    val item = parseReply(reply, upperMid) ?: continue
                    if (none { it.rpid == item.rpid }) add(item)
                }
            }
            data.arr("replies")?.let { array ->
                for (index in 0 until array.length()) {
                    val reply = array.optJSONObject(index) ?: continue
                    val item = parseReply(reply, upperMid) ?: continue
                    if (none { it.rpid == item.rpid }) add(item)
                }
            }
        }
        val cursorJson = data.obj("cursor")
        val result = CommentPage(
            items = items,
            total = cursorJson?.num("all_count")?.toInt() ?: items.size,
            nextCursor = cursorJson?.num("next") ?: 0L,
            ended = cursorJson?.bool("is_end") ?: true,
        )
        return result
    }

    suspend fun replies(
        aid: Long,
        root: Long,
        page: Int,
        ownerMid: Long,
        useCookies: Boolean = false,
    ): CommentPage {
        val data = api.getJson(
            "https://api.bilibili.com/x/v2/reply/reply",
            mapOf("type" to 1, "oid" to aid, "root" to root, "ps" to 20, "pn" to page),
            useCookies = useCookies,
        ).obj("data") ?: return CommentPage(emptyList(), 0)
        val upperMid = data.obj("upper")?.num("mid") ?: ownerMid
        val items = buildList {
            data.arr("replies")?.let { array ->
                for (index in 0 until array.length()) {
                    val reply = array.optJSONObject(index) ?: continue
                    parseReply(reply, upperMid)?.let { add(it) }
                }
            }
        }
        return CommentPage(items, data.obj("page")?.num("count")?.toInt() ?: items.size)
    }

    suspend fun addComment(
        aid: Long,
        message: String,
        root: Long = 0L,
        parent: Long = 0L,
        ownerMid: Long = 0L,
        pictures: List<CommentPicture> = emptyList(),
    ): CommentAddResult {
        val form = mutableMapOf(
            "type" to "1",
            "oid" to aid.toString(),
            "message" to message,
            "plat" to "1",
        )
        if (root > 0L) form["root"] = root.toString()
        if (parent > 0L) form["parent"] = parent.toString()
        if (pictures.isNotEmpty()) {
            val array = JSONArray()
            pictures.forEach { picture ->
                array.put(
                    JSONObject()
                        .put("img_src", picture.url)
                        .put("img_width", picture.width)
                        .put("img_height", picture.height)
                        .put("img_size", picture.size),
                )
            }
            form["picture"] = array.toString()
        }
        val data = api.postForm(
            "https://api.bilibili.com/x/v2/reply/add",
            form,
        ).obj("data")
        val reply = data?.obj("reply")?.let { parseReply(it, ownerMid) }
        return CommentAddResult(
            rpid = data?.num("rpid") ?: reply?.rpid ?: 0L,
            comment = reply,
        )
    }

    suspend fun likeComment(aid: Long, rpid: Long, like: Boolean) {
        api.postForm(
            "https://api.bilibili.com/x/v2/reply/action",
            mapOf(
                "type" to "1",
                "oid" to aid.toString(),
                "rpid" to rpid.toString(),
                "action" to if (like) "1" else "0",
            ),
        )
    }

    suspend fun deleteComment(aid: Long, rpid: Long) {
        api.postForm(
            "https://api.bilibili.com/x/v2/reply/del",
            mapOf(
                "type" to "1",
                "oid" to aid.toString(),
                "rpid" to rpid.toString(),
            ),
        )
    }

    suspend fun uploadCommentImage(context: Context, uri: Uri): CommentPicture =
        withContext(Dispatchers.IO) {
            try {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val maxSide = maxOf(info.size.width, info.size.height)
                    if (maxSide > 2048) {
                        val scale = 2048f / maxSide
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1),
                        )
                    }
                }
                val flattened = Bitmap.createBitmap(decoded.width, decoded.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(flattened)
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(decoded, 0f, 0f, null)
                decoded.recycle()
                val output = java.io.ByteArrayOutputStream()
                flattened.compress(Bitmap.CompressFormat.JPEG, 88, output)
                flattened.recycle()
                val json = api.postMultipart(
                    url = "https://api.bilibili.com/x/dynamic/feed/draw/upload_bfs",
                    fields = mapOf("category" to "daily"),
                    fileField = "file_up",
                    fileName = "comment_${System.currentTimeMillis()}.jpg",
                    contentType = "image/jpeg",
                    bytes = output.toByteArray(),
                )
                val data = json.obj("data") ?: throw BiliApiException(-1, "图片上传失败")
                val url = normalizeUrl(data.str("image_url"))
                if (url.isBlank()) throw BiliApiException(-1, "图片上传失败")
                CommentPicture(
                    url = url,
                    width = data.num("image_width").toInt(),
                    height = data.num("image_height").toInt(),
                    size = data.num("img_size").toInt(),
                )
            } catch (error: BiliApiException) {
                throw error
            } catch (error: Exception) {
                throw BiliApiException(-1, "读取图片失败：${error.message.orEmpty()}")
            }
        }

    suspend fun emojiPanel(): List<EmotePackage> {
        val data = api.getJson(
            "https://api.bilibili.com/x/emote/user/panel/web",
            mapOf("business" to "reply"),
        ).obj("data") ?: return emptyList()
        val packages = data.arr("packages") ?: return emptyList()
        return buildList {
            for (index in 0 until packages.length()) {
                val packageJson = packages.optJSONObject(index) ?: continue
                val emotes = buildList {
                    val array = packageJson.arr("emote") ?: return@buildList
                    for (emoteIndex in 0 until array.length()) {
                        val emoteJson = array.optJSONObject(emoteIndex) ?: continue
                        if (emoteJson.obj("flags")?.bool("no_access") == true) continue
                        val text = emoteJson.str("text")
                        if (text.isBlank()) continue
                        val url = normalizeUrl(emoteJson.str("url"))
                        add(
                            CommentEmote(
                                text = text,
                                url = url,
                                size = emoteJson.obj("meta")?.num("size")?.toInt() ?: 1,
                            ),
                        )
                    }
                }
                if (emotes.isEmpty()) continue
                add(
                    EmotePackage(
                        id = packageJson.num("id"),
                        name = packageJson.str("text").ifBlank { "表情包" },
                        iconUrl = normalizeUrl(packageJson.str("url")),
                        emotes = emotes,
                    ),
                )
            }
        }
    }

    suspend fun danmaku(cid: Long): List<DanmakuItem> {
        val raw = runCatching {
            api.getBytes("https://api.bilibili.com/x/v1/dm/list.so?oid=$cid")
        }.getOrElse {
            api.getBytes("https://comment.bilibili.com/$cid.xml")
        }
        return withContext(Dispatchers.Default) { DanmakuParser.parse(raw) }
    }

    private fun parseReply(
        json: JSONObject,
        upperMid: Long,
        includePreviewReplies: Boolean = true,
    ): CommentItem? {
        val member = json.obj("member") ?: return null
        val contentJson = json.obj("content")
        val content = htmlText(contentJson?.str("message").orEmpty())
        val mid = member.str("mid").toLongOrNull() ?: member.num("mid", json.num("mid"))
        val emotes = buildMap {
            val emoteJson = contentJson?.obj("emote") ?: return@buildMap
            for (key in emoteJson.keys()) {
                val item = emoteJson.optJSONObject(key) ?: continue
                val url = normalizeUrl(item.str("url"))
                if (!url.startsWith("http")) continue
                val text = item.str("text").ifBlank { key }
                put(
                    text,
                    CommentEmote(
                        text = text,
                        url = url,
                        size = item.obj("meta")?.num("size")?.toInt() ?: 1,
                    ),
                )
            }
        }
        val pictures = buildList {
            val array = contentJson?.arr("pictures") ?: return@buildList
            for (index in 0 until array.length()) {
                val picture = array.optJSONObject(index) ?: continue
                val url = normalizeUrl(picture.str("img_src"))
                if (url.isBlank()) continue
                add(
                    CommentPicture(
                        url = url,
                        width = picture.num("img_width").toInt(),
                        height = picture.num("img_height").toInt(),
                        size = picture.num("img_size").toInt(),
                    ),
                )
            }
        }
        val mentions = contentJson?.arr("members")?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val mentionMid = item.str("mid").toLongOrNull() ?: item.num("mid")
                    val name = item.str("uname")
                    if (mentionMid <= 0L || name.isBlank()) continue
                    add(
                        CommentMention(
                            mid = mentionMid,
                            name = name,
                            avatar = normalizeUrl(item.str("avatar")),
                        ),
                    )
                }
            }.distinctBy { it.mid }
        }.orEmpty()
        val links = buildList {
            val jumpJson = contentJson?.obj("jump_url") ?: return@buildList
            for (key in jumpJson.keys()) {
                val item = jumpJson.optJSONObject(key) ?: continue
                val url = resolveCommentLinkUrl(key, item) ?: continue
                add(
                    CommentLink(
                        key = key.trim(),
                        title = item.str("title"),
                        url = url,
                    ),
                )
            }
        }.distinctBy { it.key }
        val previewReplies = if (!includePreviewReplies) {
            emptyList()
        } else {
            buildList {
                val array = json.arr("replies") ?: return@buildList
                for (index in 0 until array.length()) {
                    val reply = array.optJSONObject(index) ?: continue
                    parseReply(reply, upperMid, includePreviewReplies = false)?.let { add(it) }
                }
            }
        }
        return CommentItem(
            rpid = json.num("rpid"),
            author = member.str("uname"),
            avatar = normalizeUrl(member.str("avatar")),
            message = content,
            like = json.num("like").toInt(),
            ctime = json.num("ctime"),
            isUp = upperMid > 0L && mid == upperMid,
            replyCount = json.num("rcount", json.num("count")).toInt(),
            mid = mid,
            liked = json.optInt("action", 0) == 1,
            emotes = emotes,
            pictures = pictures,
            mentions = mentions,
            links = links,
            previewReplies = previewReplies,
        )
    }

    private fun resolveCommentLinkUrl(key: String, meta: JSONObject): String? {
        val raw = key.trim()
        if (raw.isBlank()) return null
        if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
        if (raw.startsWith("//")) return "https:$raw"
        if (Regex("^BV[0-9A-Za-z]{10}$").matches(raw)) {
            return "https://www.bilibili.com/video/$raw"
        }
        if (Regex("^av\\d+$", RegexOption.IGNORE_CASE).matches(raw)) {
            return "https://www.bilibili.com/video/$raw"
        }
        val schema = meta.str("appUrlSchema").trim()
        if (schema.startsWith("http://") || schema.startsWith("https://")) return schema
        if (schema.startsWith("//")) return "https:$schema"
        resolveBiliAppUrl(schema)?.let { return it }
        resolveBiliAppUrl(raw)?.let { return it }
        if (raw.startsWith("/")) return "https://www.bilibili.com$raw"
        if (raw.contains('.') && !raw.contains(' ')) return "https://$raw"
        return null
    }

    private fun resolveBiliAppUrl(value: String): String? {
        val video = Regex("^(bilibili://)?video/(\\d+)").find(value)
        if (video != null) {
            return "https://www.bilibili.com/video/av${video.groupValues[2]}"
        }
        val space = Regex("^(bilibili://)?space/(\\d+)").find(value)
        if (space != null) {
            return "https://space.bilibili.com/${space.groupValues[2]}"
        }
        return null
    }

    // ---------- 播放地址 ----------

    suspend fun ugcPlaySource(bvid: String, cid: Long): PlaySource {
        val params = mapOf(
            "bvid" to bvid,
            "cid" to cid,
            "qn" to 127,
            "fnval" to 4048,
            "fnver" to 0,
            "fourk" to 1,
        )
        val data = runCatching {
            api.getJson(
                "https://api.bilibili.com/x/player/wbi/playurl",
                params,
                signed = true,
            ).obj("data")
        }.getOrNull() ?: api.getJson(
            "https://api.bilibili.com/x/player/playurl",
            params,
        ).obj("data")
        return parsePlaySource(
            data ?: throw BiliApiException(-1, "无法获取播放地址"),
        )
    }

    suspend fun bangumiPlaySource(epId: Long, cid: Long): PlaySource {
        val response = api.getJson(
            "https://api.bilibili.com/pgc/player/web/playurl",
            mapOf(
                "ep_id" to epId,
                "cid" to cid,
                "qn" to 127,
                "fnval" to 4048,
                "fnver" to 0,
                "fourk" to 1,
            ),
        )
        val data = response.obj("data") ?: response.obj("result")
            ?: throw BiliApiException(-1, "无法获取番剧播放地址")
        return parsePlaySource(data)
    }

    private fun parsePlaySource(data: JSONObject): PlaySource {
        val dash = data.obj("dash") ?: data.obj("result")?.obj("dash")
        val videoStreams = dash?.arr("video")?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val seg = item.obj("segment_base") ?: item.obj("SegmentBase")
                    add(
                        VideoStream(
                            id = item.num("id").toInt(),
                            codecid = item.num("codecid").toInt(),
                            codecs = item.str("codecs"),
                            mimeType = item.str("mimeType").ifBlank { item.str("mime_type") },
                            baseUrl = item.str("baseUrl").ifBlank { item.str("base_url") },
                            backupUrls = stringList(item.arr("backupUrl") ?: item.arr("backup_url")),
                            bandwidth = item.num("bandwidth").toInt(),
                            width = item.num("width").toInt(),
                            height = item.num("height").toInt(),
                            frameRate = item.str("frameRate").ifBlank { item.str("frame_rate") },
                            initRange = seg?.str("initialization").orEmpty(),
                            indexRange = seg?.str("index_range") ?: seg?.str("indexRange").orEmpty(),
                        ),
                    )
                }
            }
        }.orEmpty()

        val audioStreams = dash?.arr("audio")?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val seg = item.obj("segment_base") ?: item.obj("SegmentBase")
                    add(
                        AudioStream(
                            id = item.num("id").toInt(),
                            codecs = item.str("codecs"),
                            mimeType = item.str("mimeType").ifBlank { item.str("mime_type") },
                            baseUrl = item.str("baseUrl").ifBlank { item.str("base_url") },
                            backupUrls = stringList(item.arr("backupUrl") ?: item.arr("backup_url")),
                            bandwidth = item.num("bandwidth").toInt(),
                            initRange = seg?.str("initialization").orEmpty(),
                            indexRange = seg?.str("index_range") ?: seg?.str("indexRange").orEmpty(),
                        ),
                    )
                }
            }
        }.orEmpty()

        val durl = buildList {
            data.arr("durl")?.let { array ->
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val url = item.str("url")
                    if (url.isNotBlank()) {
                        add(DurlSegment(normalizeUrl(url), item.num("length"), item.num("size")))
                    }
                }
            }
            if (isEmpty()) {
                data.arr("durls")?.let { array ->
                    for (index in 0 until array.length()) {
                        val item = array.optJSONObject(index) ?: continue
                        item.arr("durl")?.let { segments ->
                            for (segmentIndex in 0 until segments.length()) {
                                val segment = segments.optJSONObject(segmentIndex) ?: continue
                                val url = segment.str("url")
                                if (url.isNotBlank()) {
                                    add(DurlSegment(normalizeUrl(url), segment.num("length"), segment.num("size")))
                                }
                            }
                        }
                    }
                }
            }
        }

        val durationFromDash = dash?.num("duration")?.times(1000L) ?: 0L
        val duration = data.num("timelength").takeIf { it > 0L } ?: durationFromDash
        val quality = data.num("quality").toInt()
        val preview = data.bool("is_preview") || data.obj("video_info")?.bool("is_preview") == true
        if (videoStreams.isEmpty() && durl.isEmpty()) {
            val reason = data.str("message").ifBlank { "该视频暂时没有可用的播放地址" }
            throw BiliApiException(-1, reason)
        }
        return PlaySource(
            qualityId = quality,
            videoStreams = videoStreams,
            audioStreams = audioStreams,
            durationMs = duration,
            durl = durl,
            preview = preview,
        )
    }

    // ---------- 番剧 ----------

    suspend fun bangumiIndex(seasonType: Int, sort: Int, page: Int): BangumiPage {
        val data = api.getJson(
            "https://api.bilibili.com/pgc/season/index/result",
            mapOf(
                "season_type" to seasonType,
                "page" to page,
                "pagesize" to 20,
                "sort" to sort,
                "type" to 1,
            ),
        ).obj("data") ?: return BangumiPage(emptyList(), page, false, 0)
        val items = buildList {
            data.arr("list")?.let { array ->
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val seasonId = item.num("season_id")
                    if (seasonId <= 0L) continue
                    add(
                        BangumiItem(
                            seasonId = seasonId,
                            title = htmlText(item.str("title")),
                            cover = normalizeUrl(item.str("cover")),
                            subTitle = item.str("subTitle"),
                            indexShow = item.str("index_show"),
                            score = item.str("score"),
                            badge = item.str("badge"),
                            seasonType = item.num("season_type", seasonType.toLong()).toInt(),
                        ),
                    )
                }
            }
        }
        return BangumiPage(
            items = items,
            page = page,
            hasNext = itemHasNext(data.opt("has_next")),
            total = data.num("total").toInt(),
        )
    }

    private fun itemHasNext(value: Any?): Boolean = when (value) {
        is Boolean -> value
        is Number -> value.toInt() != 0
        is String -> value == "1" || value.equals("true", ignoreCase = true)
        else -> false
    }

    suspend fun bangumiDetail(seasonId: Long): BangumiDetail {
        val response = api.getJson(
            "https://api.bilibili.com/pgc/view/web/season",
            mapOf("season_id" to seasonId),
        )
        val data = response.obj("data") ?: response.obj("result")
            ?: throw BiliApiException(-1, "无法读取番剧详情")
        val episodes = buildList {
            data.arr("episodes")?.let { array ->
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        BangumiEpisode(
                            epId = item.num("id", item.num("ep_id")),
                            cid = item.num("cid"),
                            aid = item.num("aid"),
                            bvid = item.str("bvid"),
                            title = item.str("title"),
                            longTitle = htmlText(item.str("long_title")),
                            cover = normalizeUrl(item.str("cover")),
                            durationMs = item.num("duration"),
                            badge = item.str("badge"),
                        ),
                    )
                }
            }
        }
        val rating = data.obj("rating")
        val stat = data.obj("stat")
        return BangumiDetail(
            seasonId = data.num("season_id", seasonId),
            title = htmlText(data.str("title")),
            cover = normalizeUrl(data.str("cover")),
            evaluate = data.str("evaluate"),
            ratingScore = rating?.dbl("score") ?: 0.0,
            ratingCount = rating?.num("count")?.toInt() ?: 0,
            episodes = episodes,
            statView = stat?.num("views") ?: 0L,
            statFavorite = stat?.num("favorites") ?: 0L,
            statDanmaku = stat?.num("danmakus") ?: 0L,
            subtitle = data.str("subtitle"),
            seasonTitle = data.str("season_title"),
        )
    }

    // ---------- 我的：收藏、关注、稍后再看、空间 ----------

    suspend fun favoriteFolders(mid: Long, aid: Long = 0L): List<FavoriteFolder> {
        val data = api.getJson(
            "https://api.bilibili.com/x/v3/fav/folder/created/list-all",
            buildMap {
                put("up_mid", mid)
                if (aid > 0L) {
                    put("type", 2)
                    put("rid", aid)
                }
            },
        ).obj("data") ?: return emptyList()
        val list = data.arr("list") ?: return emptyList()
        return buildList {
            for (index in 0 until list.length()) {
                val item = list.optJSONObject(index) ?: continue
                add(
                    FavoriteFolder(
                        mediaId = item.num("id"),
                        title = htmlText(item.str("title")),
                        mediaCount = item.num("media_count").toInt(),
                        cover = normalizeUrl(item.str("cover")),
                        favState = item.num("fav_state") == 1L,
                    ),
                )
            }
        }
    }

    suspend fun favoriteMedia(mediaId: Long, page: Int): Pair<List<VideoItem>, Boolean> {
        val data = api.getJson(
            "https://api.bilibili.com/x/v3/fav/resource/list",
            mapOf("media_id" to mediaId, "ps" to 20, "pn" to page, "platform" to "web"),
        ).obj("data") ?: return emptyList<VideoItem>() to true
        val items = data.arr("medias")?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val bvid = item.str("bvid")
                    if (bvid.isBlank()) continue
                    val upper = item.obj("upper")
                    val cnt = item.obj("cnt_info")
                    add(
                        VideoItem(
                            bvid = bvid,
                            aid = item.num("id", item.num("aid")),
                            cid = item.num("cid"),
                            title = htmlText(item.str("title")),
                            cover = normalizeUrl(item.str("cover")),
                            durationSec = item.num("duration"),
                            owner = Owner(
                                mid = upper?.num("mid") ?: 0L,
                                name = upper?.str("name").orEmpty(),
                                face = normalizeUrl(upper?.str("face").orEmpty()),
                            ),
                            stats = VideoStats(
                                view = cnt?.num("play") ?: 0L,
                                danmaku = cnt?.num("danmaku") ?: 0L,
                                favorite = cnt?.num("collect") ?: 0L,
                            ),
                            pubdate = item.num("pubtime"),
                        ),
                    )
                }
            }
        }.orEmpty()
        return items to data.bool("has_more", items.isEmpty())
    }

    suspend fun following(mid: Long, page: Int): Pair<List<FollowingUser>, Boolean> {
        val data = api.getJson(
            "https://api.bilibili.com/x/relation/followings",
            mapOf("vmid" to mid, "pn" to page, "ps" to 20, "order" to "desc"),
        ).obj("data") ?: return emptyList<FollowingUser>() to true
        val items = data.arr("list")?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        FollowingUser(
                            mid = item.num("mid"),
                            name = item.str("uname"),
                            face = normalizeUrl(item.str("face")),
                            sign = item.str("sign"),
                            official = item.obj("official")?.str("title").orEmpty(),
                        ),
                    )
                }
            }
        }.orEmpty()
        val total = data.num("total").toInt()
        return items to (items.isEmpty() || page * 20 >= total)
    }

    suspend fun watchLater(page: Int): List<VideoItem> {
        val first = runCatching {
            api.getJson(
                "https://api.bilibili.com/x/v2/watchlater",
                mapOf("jsonp" to "jsonp", "ps" to 20, "pn" to page),
            ).opt("data")
        }.getOrNull()
        val data = when (first) {
            is JSONObject -> first
            else -> api.getJson(
                "https://api.bilibili.com/x/v2/history/toview/web",
                mapOf("pn" to page, "ps" to 20),
            ).opt("data") as? JSONObject
        } ?: return emptyList()
        val list = data.arr("list") ?: return emptyList()
        return buildList {
            for (index in 0 until list.length()) {
                val item = list.optJSONObject(index) ?: continue
                val bvid = item.str("bvid")
                if (bvid.isBlank()) continue
                val owner = item.obj("owner")
                add(
                    VideoItem(
                        bvid = bvid,
                        aid = item.num("aid"),
                        cid = item.num("cid"),
                        title = htmlText(item.str("title")),
                        cover = normalizeUrl(item.str("cover").ifBlank { item.str("pic") }),
                        durationSec = item.num("duration"),
                        owner = Owner(
                            mid = owner?.num("mid") ?: item.num("mid"),
                            name = owner?.str("name").orEmpty().ifBlank { item.str("author") },
                            face = normalizeUrl(owner?.str("face").orEmpty()),
                        ),
                        stats = parseStats(item.obj("stat")),
                        pubdate = item.num("pubdate").takeIf { it > 0 } ?: item.num("add_at") / 1000L,
                    ),
                )
            }
        }
    }

    suspend fun cardInfo(mid: Long): CardInfo? {
        val data = api.getJson(
            "https://api.bilibili.com/x/web-interface/card",
            mapOf("mid" to mid),
        ).obj("data") ?: return null
        val card = data.obj("card") ?: return null
        return CardInfo(
            mid = card.num("mid"),
            name = card.str("name"),
            face = normalizeUrl(card.str("face")),
            sign = card.str("sign"),
            fans = card.num("fans", data.num("follower")),
            following = card.num("attention", data.num("following")),
            archiveCount = data.num("archive_count"),
        )
    }

    suspend fun spaceVideos(mid: Long, page: Int): List<VideoItem> {
        val data = api.getJson(
            "https://api.bilibili.com/x/space/wbi/arc/search",
            mapOf("mid" to mid, "ps" to 30, "pn" to page, "order" to "pubdate"),
            signed = true,
        ).obj("data") ?: return emptyList()
        val list = data.obj("list")?.arr("vlist") ?: return emptyList()
        return buildList {
            for (index in 0 until list.length()) {
                val item = list.optJSONObject(index) ?: continue
                val bvid = item.str("bvid")
                if (bvid.isBlank()) continue
                add(
                    VideoItem(
                        bvid = bvid,
                        aid = item.num("aid"),
                        cid = item.num("cid"),
                        title = htmlText(item.str("title")),
                        cover = normalizeUrl(item.str("pic")),
                        durationSec = item.num("duration"),
                        owner = Owner(
                            mid = item.num("mid", mid),
                            name = item.str("author"),
                            face = "",
                        ),
                        stats = VideoStats(
                            view = item.num("play"),
                            danmaku = item.num("video_review"),
                        ),
                        pubdate = item.num("pubdate"),
                        desc = item.str("description"),
                    ),
                )
            }
        }
    }

    // ---------- 交互 ----------

    suspend fun like(aid: Long, like: Boolean) {
        api.postForm(
            "https://api.bilibili.com/x/web-interface/archive/like",
            mapOf("aid" to aid.toString(), "like" to if (like) "1" else "2"),
        )
    }

    suspend fun coin(aid: Long) {
        api.postForm(
            "https://api.bilibili.com/x/web-interface/coin/add",
            mapOf(
                "aid" to aid.toString(),
                "multiply" to "1",
                "select_like" to "0",
            ),
        )
    }

    suspend fun follow(mid: Long, follow: Boolean) {
        api.postForm(
            "https://api.bilibili.com/x/relation/modify",
            mapOf(
                "fid" to mid.toString(),
                "act" to if (follow) "1" else "2",
                "re_src" to "11",
            ),
        )
    }

    suspend fun videoRelation(bvid: String): VideoRelation {
        val data = api.getJson(
            "https://api.bilibili.com/x/web-interface/archive/relation",
            mapOf("bvid" to bvid),
        ).obj("data") ?: return VideoRelation()
        return VideoRelation(
            liked = data.boolish("like"),
            coined = data.boolish("coin"),
            favorite = data.boolish("favorite"),
        )
    }

    suspend fun isFollowing(mid: Long): Boolean {
        val data = api.getJson(
            "https://api.bilibili.com/x/relation",
            mapOf("fid" to mid),
        ).obj("data") ?: return false
        val attribute = data.num("attribute")
        return attribute == 2L || attribute == 6L
    }

    suspend fun addFavorite(aid: Long, folderId: Long) {
        api.postForm(
            "https://api.bilibili.com/x/v3/fav/resource/deal",
            mapOf(
                "rid" to aid.toString(),
                "type" to "2",
                "add_media_ids" to folderId.toString(),
                "del_media_ids" to "",
            ),
        )
    }

    suspend fun removeFavorite(aid: Long, folderIds: List<Long>) {
        if (folderIds.isEmpty()) return
        api.postForm(
            "https://api.bilibili.com/x/v3/fav/resource/deal",
            mapOf(
                "rid" to aid.toString(),
                "type" to "2",
                "add_media_ids" to "",
                "del_media_ids" to folderIds.joinToString(","),
            ),
        )
    }

    suspend fun createFavoriteFolder(title: String, privacy: Int = 1): FavoriteFolder {
        val data = api.postForm(
            "https://api.bilibili.com/x/v3/fav/folder/add",
            mapOf(
                "title" to title,
                "privacy" to privacy.toString(),
            ),
        ).obj("data") ?: throw BiliApiException(-1, "收藏夹创建失败")
        return FavoriteFolder(
            mediaId = data.num("id"),
            title = htmlText(data.str("title")).ifBlank { title },
            mediaCount = data.num("media_count").toInt(),
            cover = normalizeUrl(data.str("cover")),
            favState = data.num("fav_state") == 1L,
        )
    }

    suspend fun addWatchLater(aid: Long) {
        api.postForm(
            "https://api.bilibili.com/x/v2/history/toview/add",
            mapOf("aid" to aid.toString()),
        )
    }

    suspend fun removeWatchLater(aid: Long) {
        api.postForm(
            "https://api.bilibili.com/x/v2/history/toview/del",
            mapOf("aid" to aid.toString()),
        )
    }

    // ---------- 解析辅助 ----------

    private fun parseVideoArray(array: JSONArray): List<VideoItem> = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val bvid = item.str("bvid")
            if (bvid.isBlank()) continue
            add(parseVideo(item))
        }
    }

    private fun parseVideo(item: JSONObject): VideoItem {
        val owner = item.obj("owner")
        val stat = item.obj("stat")
        return VideoItem(
            bvid = item.str("bvid"),
            aid = item.num("aid"),
            cid = item.num("cid"),
            title = htmlText(item.str("title")),
            cover = normalizeUrl(item.str("pic").ifBlank { item.str("cover") }),
            durationSec = item.num("duration"),
            owner = Owner(
                mid = owner?.num("mid") ?: 0L,
                name = owner?.str("name").orEmpty(),
                face = normalizeUrl(owner?.str("face").orEmpty()),
            ),
            stats = parseStats(stat),
            pubdate = item.num("pubdate"),
            desc = htmlText(item.str("desc")),
            tname = item.str("tname").ifBlank { item.str("tname_v2") },
        )
    }

    private fun parseStats(json: JSONObject?): VideoStats {
        if (json == null) return VideoStats()
        return VideoStats(
            view = json.num("view", json.num("vv")),
            danmaku = json.num("danmaku"),
            reply = json.num("reply"),
            favorite = json.num("favorite", json.num("favorites")),
            coin = json.num("coin"),
            share = json.num("share"),
            like = json.num("like"),
        )
    }

    private fun JSONObject.boolish(name: String): Boolean {
        if (!has(name) || isNull(name)) return false
        return when (val value = opt(name)) {
            is Boolean -> value
            is Number -> value.toInt() != 0
            is String -> value == "1" || value.equals("true", ignoreCase = true)
            else -> false
        }
    }

    private fun stringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val value = array.optString(index, "")
                if (value.isNotBlank()) add(normalizeUrl(value))
            }
        }
    }
}

fun normalizeUrl(url: String): String {
    val value = url.trim()
    return when {
        value.startsWith("//") -> "https:$value"
        value.startsWith("http://") -> "https://" + value.removePrefix("http://")
        else -> value
    }
}

fun htmlText(value: String): String = runCatching {
    Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY).toString()
}.getOrDefault(value).trim()

fun parseDurationSeconds(value: String): Long {
    val parts = value.trim().split(':').mapNotNull { it.trim().toLongOrNull() }
    if (parts.isEmpty()) return value.trim().toLongOrNull() ?: 0L
    return when (parts.size) {
        1 -> parts[0]
        2 -> parts[0] * 60 + parts[1]
        3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
        else -> 0L
    }
}
