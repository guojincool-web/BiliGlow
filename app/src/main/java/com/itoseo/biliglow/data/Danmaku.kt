package com.itoseo.biliglow.data

import android.util.Log
import android.util.Xml
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.util.zip.GZIPInputStream
import java.util.zip.Inflater
import org.xmlpull.v1.XmlPullParser

/**
 * 解析哔哩哔哩的 XML 弹幕。XML 先用 XmlPullParser 流式读取，
 * 避免在 700KB、几千条弹幕的番剧文件上使用正则带来的高开销。
 */
object DanmakuParser {
    fun parse(raw: ByteArray): List<DanmakuItem> {
        val xml = decodeXml(raw)
        val grouped = LinkedHashMap<Long, MutableList<DanmakuItem>>()
        try {
            val parser: XmlPullParser = Xml.newPullParser()
            parser.setInput(StringReader(xml))
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "d") {
                    val p = parser.getAttributeValue(null, "p").orEmpty()
                    val text = parser.nextText()
                    val item = parseEntry(p, text) ?: continue
                    val bucket = item.timeMs / 1000L
                    grouped.getOrPut(bucket) { mutableListOf() }.add(item)
                }
                event = parser.next()
            }
        } catch (throwable: Throwable) {
            Log.w("BiliGlow", "danmaku xml parse failed", throwable)
            return emptyList()
        }
        val sorted = buildList {
            grouped.toSortedMap().values.forEach { bucket ->
                bucket.sortedBy { it.timeMs }.take(MAX_PER_SECOND).forEach { add(it) }
            }
        }.take(MAX_TOTAL)
        val laneFreeAt = LongArray(LANE_COUNT)
        return sorted.mapNotNull { item ->
            if (item.mode == 4 || item.mode == 5) return@mapNotNull item
            var lane = -1
            for (candidate in 0 until LANE_COUNT) {
                if (laneFreeAt[candidate] <= item.timeMs) {
                    lane = candidate
                    break
                }
            }
            if (lane < 0) return@mapNotNull null
            laneFreeAt[lane] = item.timeMs + laneOccupancyMs(item.text.length)
            item.copy(lane = lane)
        }
    }

    /**
     * 估算上一条弹幕完全离开右边缘所需的时间：文字越宽、占用的车道越久。
     * 这里按“文字宽度 / 画面宽度 ≈ 字符数 × 0.036”近似，适用于常规竖屏视频。
     */
    private fun laneOccupancyMs(length: Int): Long {
        val widthRatio = length.coerceAtLeast(1) * 0.036f
        return (SCROLL_DURATION_MS * widthRatio / (1f + widthRatio)).toLong() + 120L
    }

    private fun parseEntry(p: String, rawText: String): DanmakuItem? {
        val parts = p.split(',')
        if (parts.size < 4) return null
        val timeSec = parts[0].toDoubleOrNull() ?: return null
        val mode = parts[1].toIntOrNull() ?: 1
        if (mode > 6) return null
        val color = parts[3].toIntOrNull()?.and(0xFFFFFF) ?: 0xFFFFFF
        val text = rawText.replace('\n', ' ').trim()
        if (text.isEmpty()) return null
        return DanmakuItem(
            timeMs = (timeSec * 1000).toLong().coerceAtLeast(0L),
            mode = mode,
            color = color,
            text = text.take(48),
        )
    }

    private fun decodeXml(raw: ByteArray): String {
        if (raw.isEmpty()) return ""
        if (raw[0].toInt().toChar() == '<') return raw.toString(Charsets.UTF_8)
        if (raw.size >= 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()) {
            runCatching {
                return GZIPInputStream(ByteArrayInputStream(raw)).readBytes().toString(Charsets.UTF_8)
            }
        }
        for (nowrap in listOf(false, true)) {
            runCatching {
                val inflater = Inflater(nowrap)
                try {
                    inflater.setInput(raw)
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (!inflater.finished()) {
                        val count = inflater.inflate(buffer)
                        if (count == 0) {
                            if (inflater.needsInput() || inflater.needsDictionary()) break
                            continue
                        }
                        output.write(buffer, 0, count)
                    }
                    val text = output.toString(Charsets.UTF_8.name())
                    if (text.trimStart().startsWith("<")) return text
                } finally {
                    inflater.end()
                }
            }
        }
        return raw.toString(Charsets.UTF_8)
    }

    private const val MAX_PER_SECOND = 12
    private const val MAX_TOTAL = 6000
    private const val LANE_COUNT = 10
    private const val SCROLL_DURATION_MS = 8_500L
}
