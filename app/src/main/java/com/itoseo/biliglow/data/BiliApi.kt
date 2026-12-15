package com.itoseo.biliglow.data

import android.content.Context
import android.util.Log
import com.itoseo.biliglow.BuildConfig
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

const val BILI_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

val PreferIpv4Dns: okhttp3.Dns = object : okhttp3.Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val addresses = okhttp3.Dns.SYSTEM.lookup(hostname)
        val ipv4 = addresses.filterIsInstance<Inet4Address>()
        return ipv4.ifEmpty { addresses }
    }
}

class BiliApiException(
    val code: Int,
    message: String,
) : Exception(message)

fun friendlyBiliMessage(code: Int, raw: String = ""): String = when (code) {
    -101 -> "需要登录后才能使用"
    -400, 400 -> "请求参数有误"
    -403, 403 -> "访问权限不足，或触发了站点风控校验"
    -404, 404 -> "内容不存在或已被删除"
    -412, 412 -> "请求被站点风控拦截，请稍后再试"
    429 -> "请求过于频繁，请稍后再试"
    -509, -799, -352 -> "请求过于频繁或被风控校验拦截，请稍后再试"
    62002 -> "稿件不可见"
    62004 -> "稿件审核中"
    62012 -> "仅UP主自己可见"
    12002 -> "评论区已关闭"
    12009 -> "当前内容不支持评论"
    12022 -> "评论已被删除"
    else -> raw.ifBlank { "请求失败（$code）" }
}

/**
 * 只保留 bilibili.com 域下的 Cookie。所有 B 站子域共享会话，
 * 不会把登录态发送给图片或视频 CDN。
 */
class BiliCookieStore(context: Context) : CookieJar {
    private val prefs = context.getSharedPreferences("biliglow_cookies", Context.MODE_PRIVATE)
    private val lock = Any()
    private val cookies = LinkedHashMap<String, Cookie>()

    init {
        runCatching {
            val array = JSONArray(prefs.getString(KEY, "[]") ?: "[]")
            for (index in 0 until array.length()) {
                val json = array.optJSONObject(index) ?: continue
                val name = json.optString("name")
                if (name.isEmpty()) continue
                val expiresAt = json.optLong("expiresAt", Long.MAX_VALUE)
                cookies[name] = buildCookie(name, json.optString("value"), expiresAt)
            }
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (!isBiliHost(url.host)) return
        var changed = false
        synchronized(lock) {
            for (cookie in cookies) {
                if (!isBiliHost(cookie.domain.removePrefix("."))) continue
                if (cookie.expiresAt < System.currentTimeMillis()) continue
                val old = this.cookies[cookie.name]
                if (old == null || old.value != cookie.value || old.expiresAt != cookie.expiresAt) {
                    this.cookies[cookie.name] = cookie
                    changed = true
                }
            }
            if (changed) persistLocked()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        if (!isBiliHost(url.host)) return emptyList()
        val now = System.currentTimeMillis()
        synchronized(lock) {
            return cookies.values.filter { it.expiresAt >= now }
        }
    }

    fun value(name: String): String {
        val now = System.currentTimeMillis()
        synchronized(lock) { return cookies[name]?.takeIf { it.expiresAt >= now }?.value.orEmpty() }
    }

    fun put(name: String, value: String, expiresAt: Long = Long.MAX_VALUE) {
        if (name.isBlank() || value.isBlank()) return
        synchronized(lock) {
            cookies[name] = buildCookie(name, value, expiresAt)
            persistLocked()
        }
    }

    fun header(): String {
        val now = System.currentTimeMillis()
        synchronized(lock) {
            return cookies.values.filter { it.expiresAt >= now }
                .joinToString("; ") { "${it.name}=${it.value}" }
        }
    }

    fun clear() {
        synchronized(lock) {
            cookies.clear()
            persistLocked()
        }
    }

    /** 扫码登录成功后，从回调 url 的原始查询串里兜底提取会话 Cookie。 */
    fun absorbQueryString(url: String) {
        val query = url.substringAfter('?', "")
        if (query.isBlank()) return
        val wanted = setOf("SESSDATA", "bili_jct", "DedeUserID", "DedeUserID__ckMd5", "sid")
        query.split('&').forEach { pair ->
            val name = pair.substringBefore('=')
            if (name in wanted) {
                val raw = pair.substringAfter('=', "")
                if (raw.isNotEmpty()) {
                    put(name, raw, System.currentTimeMillis() + 180L * 24 * 60 * 60 * 1000)
                }
            }
        }
    }

    private fun buildCookie(name: String, value: String, expiresAt: Long): Cookie =
        Cookie.Builder()
            .name(name)
            .value(value)
            .domain("bilibili.com")
            .path("/")
            .apply {
                if (expiresAt != Long.MAX_VALUE) expiresAt(expiresAt)
            }
            .build()

    private fun persistLocked() {
        val array = JSONArray()
        cookies.values.forEach { cookie ->
            array.put(
                JSONObject()
                    .put("name", cookie.name)
                    .put("value", cookie.value)
                    .put("expiresAt", cookie.expiresAt),
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private fun isBiliHost(host: String): Boolean =
        host == "bilibili.com" || host.endsWith(".bilibili.com")

    private companion object {
        const val KEY = "cookies"
    }
}

object WbiSigner {
    private val mixinTab = intArrayOf(
        46, 47, 18, 2, 53, 8, 23, 32, 15, 50, 10, 31, 58, 3, 45, 35,
        27, 43, 5, 49, 33, 9, 42, 19, 29, 28, 14, 39, 12, 38, 41, 13,
        37, 48, 7, 16, 24, 55, 40, 61, 26, 17, 0, 1, 60, 51, 30, 4,
        22, 25, 54, 21, 56, 59, 6, 63, 57, 62, 11, 36, 20, 34, 44, 52,
    )

    fun mixinKey(imgKey: String, subKey: String): String {
        val merged = imgKey + subKey
        return buildString {
            mixinTab.forEach { index -> if (index < merged.length) append(merged[index]) }
        }.take(32)
    }

    fun sign(params: Map<String, String>, mixinKey: String, nowSec: Long = System.currentTimeMillis() / 1000): String {
        val all = params + ("wts" to nowSec.toString())
        val sorted = all.toSortedMap()
        val query = sorted.entries.joinToString("&") { (key, value) ->
            "${encode(key)}=${encode(value.filter { it !in "!'()*" })}"
        }
        val wRid = md5(query + mixinKey)
        return "$query&w_rid=$wRid"
    }

    fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun md5(text: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(text.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

class BiliApi(context: Context) {
    val cookies = BiliCookieStore(context)
    val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookies)
        .dns(PreferIpv4Dns)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val original = chain.request()
            val builder = original.newBuilder()
            if (original.header("User-Agent") == null) builder.header("User-Agent", BILI_USER_AGENT)
            if (original.header("Referer") == null) builder.header("Referer", "https://www.bilibili.com/")
            if (original.header("Accept-Language") == null) {
                builder.header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
            }
            val response = chain.proceed(builder.build())
            if (BuildConfig.DEBUG) {
                Log.d(
                    "BiliGlowHttp",
                    "${response.code} ${original.method} ${original.url.host}${original.url.encodedPath}",
                )
            }
            response
        }
        .build()

    /**
     * 部分公开读取接口在携带自动生成的 buvid Cookie 时会被站点按“已识别访客”截断结果
     * （例如评论区只返回几条并把 is_end 标为 true）。这些接口用不带 Cookie 的客户端
     * 反而能拿到完整分页，因此单独保留一个无 Cookie 客户端。
     */
    private val plainClient: OkHttpClient by lazy {
        client.newBuilder().cookieJar(CookieJar.NO_COOKIES).build()
    }

    private val wbiMutex = Mutex()
    @Volatile private var cachedMixinKey: String? = null
    @Volatile private var cachedMixinAt = 0L

    private val fingerprintMutex = Mutex()
    @Volatile private var fingerprintTried = false

    suspend fun ensureFingerprint() {
        if (fingerprintTried || cookies.value("buvid3").isNotBlank()) {
            fingerprintTried = true
            return
        }
        fingerprintMutex.withLock {
            if (fingerprintTried) return
            fingerprintTried = true
            runCatching {
                val data = getJson("https://api.bilibili.com/x/frontend/finger/spi").optJSONObject("data")
                    ?: return@runCatching
                val b3 = data.str("b_3")
                val b4 = data.str("b_4")
                if (b3.isNotBlank()) cookies.put("buvid3", b3, System.currentTimeMillis() + 180L * 24 * 60 * 60 * 1000)
                if (b4.isNotBlank()) cookies.put("buvid4", b4, System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000)
                cookies.put("b_nut", (System.currentTimeMillis() / 1000).toString())
            }
        }
    }

    suspend fun getJson(
        url: String,
        params: Map<String, Any?> = emptyMap(),
        signed: Boolean = false,
        allowCodes: Set<Int> = emptySet(),
        headers: Map<String, String> = emptyMap(),
        useCookies: Boolean = true,
    ): JSONObject {
        val body = executeGet(url, params, signed, headers, useCookies)
        val json = runCatching { JSONObject(body) }.getOrElse {
            throw BiliApiException(-1, "站点返回了无法识别的内容")
        }
        val code = json.optInt("code", 0)
        if (code != 0 && code !in allowCodes) {
            throw BiliApiException(code, friendlyBiliMessage(code, json.str("message")))
        }
        return json
    }

    suspend fun getBytes(url: String, headers: Map<String, String> = emptyMap()): ByteArray =
        withContext(Dispatchers.IO) {
            val request = Request.Builder().url(url).apply {
                headers.forEach { (key, value) -> header(key, value) }
            }.build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw BiliApiException(response.code, "内容下载失败（HTTP ${response.code}）")
                }
                response.body?.bytes() ?: ByteArray(0)
            }
        }

    suspend fun postForm(
        url: String,
        form: Map<String, String>,
        csrf: Boolean = true,
    ): JSONObject {
        val body = executePost(url, form, csrf)
        val json = runCatching { JSONObject(body) }.getOrElse {
            throw BiliApiException(-1, "站点返回了无法识别的内容")
        }
        val code = json.optInt("code", 0)
        if (code != 0) throw BiliApiException(code, friendlyBiliMessage(code, json.str("message")))
        return json
    }

    suspend fun postMultipart(
        url: String,
        fields: Map<String, String>,
        fileField: String,
        fileName: String,
        contentType: String,
        bytes: ByteArray,
    ): JSONObject = withContext(Dispatchers.IO) {
        val builder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
        fields.forEach { (key, value) ->
            builder.addFormDataPart(key, value)
        }
        val csrf = cookies.value("bili_jct")
        if (csrf.isNotBlank()) builder.addFormDataPart("csrf", csrf)
        builder.addFormDataPart(
            fileField,
            fileName,
            bytes.toRequestBody(contentType.toMediaType()),
        )
        val request = Request.Builder()
            .url(url)
            .header("Origin", "https://www.bilibili.com")
            .post(builder.build())
            .build()
        val body = client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw BiliApiException(response.code, "上传失败（HTTP ${response.code}）")
            }
            text
        }
        val json = runCatching { JSONObject(body) }.getOrElse {
            throw BiliApiException(-1, "站点返回了无法识别的内容")
        }
        val code = json.optInt("code", 0)
        if (code != 0) {
            throw BiliApiException(code, friendlyBiliMessage(code, json.str("message")))
        }
        json
    }

    private suspend fun executeGet(
        url: String,
        params: Map<String, Any?>,
        signed: Boolean,
        headers: Map<String, String>,
        useCookies: Boolean,
    ): String = withContext(Dispatchers.IO) {
        val finalUrl = buildUrl(url, params, signed)
        val request = Request.Builder().url(finalUrl).apply {
            headers.forEach { (key, value) -> header(key, value) }
        }.build()
        (if (useCookies) client else plainClient).newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val parsed = runCatching { JSONObject(body) }.getOrNull()
                if (parsed != null) return@withContext body
                throw BiliApiException(
                    response.code,
                    friendlyBiliMessage(response.code, "网络请求失败（HTTP ${response.code}）"),
                )
            }
            body
        }
    }

    private suspend fun executePost(url: String, form: Map<String, String>, csrf: Boolean): String =
        withContext(Dispatchers.IO) {
            val builder = FormBody.Builder()
            form.forEach { (key, value) -> builder.add(key, value) }
            if (csrf) {
                val token = cookies.value("bili_jct")
                if (token.isNotBlank()) builder.add("csrf", token)
            }
            val request = Request.Builder()
                .url(url)
                .header("Origin", "https://www.bilibili.com")
                .post(builder.build())
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val parsed = runCatching { JSONObject(body) }.getOrNull()
                    if (parsed != null) return@withContext body
                    throw BiliApiException(
                        response.code,
                        friendlyBiliMessage(response.code, "网络请求失败（HTTP ${response.code}）"),
                    )
                }
                body
            }
        }

    private suspend fun buildUrl(url: String, params: Map<String, Any?>, signed: Boolean): String {
        if (params.isEmpty() && !signed) return url
        val stringParams = params.filterValues { it != null }
            .mapValues { (_, value) -> value.toString() }
        if (signed) {
            val mixin = mixinKey()
            val query = WbiSigner.sign(stringParams, mixin)
            return if (url.contains('?')) "$url&$query" else "$url?$query"
        }
        val query = stringParams.entries.joinToString("&") { (key, value) ->
            "${WbiSigner.encode(key)}=${WbiSigner.encode(value)}"
        }
        return if (query.isEmpty()) url else if (url.contains('?')) "$url&$query" else "$url?$query"
    }

    private suspend fun mixinKey(): String {
        val now = System.currentTimeMillis()
        val cached = cachedMixinKey
        if (cached != null && now - cachedMixinAt < WBI_TTL_MS) return cached
        return wbiMutex.withLock {
            val again = cachedMixinKey
            if (again != null && System.currentTimeMillis() - cachedMixinAt < WBI_TTL_MS) {
                return@withLock again
            }
            val nav = getJson(
                "https://api.bilibili.com/x/web-interface/nav",
                allowCodes = setOf(-101),
            )
            val images = nav.optJSONObject("data")?.optJSONObject("wbi_img")
                ?: throw BiliApiException(-1, "无法获取站点签名密钥")
            val imgKey = images.str("img_url").substringAfterLast('/').substringBefore('.')
            val subKey = images.str("sub_url").substringAfterLast('/').substringBefore('.')
            if (imgKey.isEmpty() || subKey.isEmpty()) throw BiliApiException(-1, "站点签名密钥无效")
            WbiSigner.mixinKey(imgKey, subKey).also {
                cachedMixinKey = it
                cachedMixinAt = System.currentTimeMillis()
            }
        }
    }

    suspend fun nav(): JSONObject = getJson(
        "https://api.bilibili.com/x/web-interface/nav",
        allowCodes = setOf(-101),
    )

    suspend fun generateQr(): QrCodeInfo {
        val data = getJson("https://passport.bilibili.com/x/passport-login/web/qrcode/generate")
            .optJSONObject("data") ?: throw BiliApiException(-1, "无法获取登录二维码")
        val url = data.str("url")
        val key = data.str("qrcode_key")
        if (url.isBlank() || key.isBlank()) throw BiliApiException(-1, "登录二维码数据无效")
        return QrCodeInfo(url = url, key = key)
    }

    suspend fun pollQr(key: String): QrPollResult {
        val json = getJson(
            "https://passport.bilibili.com/x/passport-login/web/qrcode/poll",
            params = mapOf("qrcode_key" to key),
            allowCodes = setOf(-400, -412),
        )
        val data = json.optJSONObject("data")
        if (json.optInt("code", 0) != 0 || data == null) {
            return QrPollResult(
                code = if (json.optInt("code", 0) != 0) json.optInt("code", -1) else -1,
                message = friendlyBiliMessage(json.optInt("code", -1), json.str("message")),
                success = false,
            )
        }
        val code = data.optInt("code", -1)
        val message = data.str("message")
        if (code == 0) {
            val redirect = data.str("url")
            if (redirect.isNotBlank()) cookies.absorbQueryString(redirect)
            return QrPollResult(code = 0, message = "登录成功", success = true)
        }
        val text = when (code) {
            86101 -> "请使用哔哩哔哩客户端扫描二维码"
            86090 -> "已扫描，请在手机上确认登录"
            86038 -> "二维码已失效，请刷新"
            else -> message.ifBlank { "等待扫码" }
        }
        return QrPollResult(code, text, false)
    }

    /** 退出登录时让服务端会话失效；失败也不影响本地清理。 */
    suspend fun logout() {
        runCatching {
            postForm(
                "https://passport.bilibili.com/login/exit/v2",
                mapOf("biliCSRF" to cookies.value("bili_jct")),
                csrf = false,
            )
        }
        cookies.clear()
    }

    private companion object {
        const val WBI_TTL_MS = 6L * 60 * 60 * 1000
    }
}

fun JSONObject.str(name: String, default: String = ""): String {
    if (!has(name) || isNull(name)) return default
    return optString(name, default)
}

fun JSONObject.obj(name: String): JSONObject? = if (has(name) && !isNull(name)) optJSONObject(name) else null

fun JSONObject.arr(name: String): JSONArray? = if (has(name) && !isNull(name)) optJSONArray(name) else null

fun JSONObject.num(name: String, default: Long = 0L): Long {
    if (!has(name) || isNull(name)) return default
    return runCatching { optLong(name, default) }.getOrDefault(default)
}

fun JSONObject.dbl(name: String, default: Double = 0.0): Double {
    if (!has(name) || isNull(name)) return default
    return runCatching { optDouble(name, default) }.getOrDefault(default)
}

fun JSONObject.bool(name: String, default: Boolean = false): Boolean {
    if (!has(name) || isNull(name)) return default
    return optBoolean(name, default)
}
