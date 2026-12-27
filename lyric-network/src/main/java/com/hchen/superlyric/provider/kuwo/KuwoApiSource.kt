/*
 * This file is part of SuperLyric.
 *
 * SuperLyric is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * Copyright (C) 2025-2026 HChenX
 */
package com.hchen.superlyric.provider.kuwo

import com.hchen.hooktool.log.XposedLog
import com.hchen.superlyric.kernel.catalog.CatalogIds
import com.hchen.superlyric.kernel.catalog.LyricCatalog
import com.hchen.superlyric.kernel.identity.TrackIdentity
import com.hchen.superlyric.kernel.model.LyricDoc
import com.hchen.superlyric.kernel.orchestrate.LyricSource
import com.hchen.superlyric.kernel.outcome.LyricOutcome
import com.hchen.superlyric.kernel.pipeline.LyricFormat
import com.hchen.superlyric.kernel.pipeline.LyricRequest
import com.hchen.superlyric.network.HttpClients
import com.hchen.superlyric.network.parseOnlineLyric
import com.hchen.superlyric.network.readBytesBounded
import com.hchen.superlyric.network.readTextBounded
import com.hchen.superlyric.provider.base.FetchSlot
import com.hchen.superlyric.utils.LyricCacheStore
import okhttp3.Request
import org.json.JSONObject
import java.nio.charset.StandardCharsets

/**
 * 酷我歌词 API 取词来源
 *
 * 按曲目 rid 先查 mlyric.kuwo.cn 的 LRCX 逐字通道；通道不可用时回落到 m.kuwo.cn 的
 * songinfoandlrc 行级接口。两条通道的载荷都交给通用解析管线。
 */
class KuwoApiSource : LyricSource {
    override val sourceName: String = "KuwoApi"

    private val requests = FetchSlot()

    override fun start(identity: TrackIdentity, session: LyricSource.Session) {
        requests.launch(sourceName, session) { resolve(identity) }
    }

    override fun cancel() {
        requests.invalidate()
    }

    private fun resolve(identity: TrackIdentity): LyricOutcome {
        val rid = CatalogIds.lyricId(identity, LyricCatalog.KUWO, CatalogIds::kuwoRid)
            ?: return LyricOutcome.Unsupported("kuwo: no identifier")

        resolveWordLyric(rid, identity)?.let { doc ->
            XposedLog.logI(
                sourceName,
                "Fetched word lyric for rid=$rid, lines=" + doc.lines.size +
                        ", wordTimed=" + doc.lines.any { it.hasWords }
            )
            return LyricOutcome.Success(doc)
        }

        val payload = fetchPayload(rid) ?: run {
            XposedLog.logW(sourceName, "No usable lyric payload for rid=$rid")
            return LyricOutcome.TransientFailure(null)
        }
        val lyric = KuwoLyricPayload.parse(payload, identity) ?: run {
            XposedLog.logW(sourceName, "Payload parse failed for rid=$rid")
            return LyricOutcome.TransientFailure(null)
        }

        val doc = parseOnlineLyric(
            sourceName,
            LyricRequest(
                format = LyricFormat.GENERAL,
                text = lyric.lrc,
                title = lyric.title,
                artist = lyric.artist,
                album = lyric.album,
                durationMs = lyric.durationMs,
                lyricId = identity.stableId,
            )
        ) ?: run {
            XposedLog.logW(sourceName, "Lyric pipeline rejected rid=$rid, lines=${lyric.lrc.length}, durationMs=${lyric.durationMs}")
            return LyricOutcome.TransientFailure(null)
        }

        XposedLog.logI(
            sourceName,
            "Fetched lyric for rid=$rid, lines=" + doc.lines.size +
                    ", wordTimed=" + doc.lines.any { it.hasWords }
        )
        return LyricOutcome.Success(doc)
    }

    private fun resolveWordLyric(rid: Long, identity: TrackIdentity): LyricDoc? {
        val key = rid.toString() + WORD_CACHE_SUFFIX
        readCachedWordLyric(key, rid, identity)?.let { return it }

        val bytes = getBytes("$WORD_URL_PREFIX$rid&encode=utf8") ?: return null
        val text = KuwoWordLyricCodec.decode(bytes) ?: run {
            XposedLog.logW(sourceName, "Word lyric decode failed for rid=$rid")
            return null
        }
        val doc = parseWordLyric(text, rid, identity) ?: run {
            XposedLog.logW(sourceName, "Word lyric pipeline rejected rid=$rid, chars=" + text.length)
            return null
        }
        LyricCacheStore.putAsync(null, LyricCacheStore.PROVIDER_KUWO, key, text)
        return doc
    }

    private fun readCachedWordLyric(key: String, rid: Long, identity: TrackIdentity): LyricDoc? {
        val bytes = LyricCacheStore.getBytes(null, LyricCacheStore.PROVIDER_KUWO, key) ?: return null
        val doc = parseWordLyric(String(bytes, StandardCharsets.UTF_8), rid, identity)
        if (doc != null) {
            XposedLog.logD(sourceName, "Word lyric disk cache hit for rid=$rid")
            return doc
        }
        XposedLog.logW(sourceName, "Discarding unusable cached word lyric for rid=$rid")
        LyricCacheStore.delete(null, LyricCacheStore.PROVIDER_KUWO, key)
        return null
    }

    private fun parseWordLyric(text: String, rid: Long, identity: TrackIdentity): LyricDoc? {
        val doc = parseOnlineLyric(
            sourceName,
            LyricRequest(
                format = LyricFormat.GENERAL,
                text = text,
                durationMs = identity.durationMs,
                lyricId = identity.stableId,
            )
        ) ?: return null
        if (doc.title.isNotBlank()) return doc
        return doc.copy(title = identity.title.ifBlank { identity.stableId ?: sourceName })
    }

    private fun fetchPayload(rid: Long): JSONObject? {
        readCached(rid)?.let { return it }

        val json = get("$URL_PREFIX$rid&httpsStatus=1") ?: return null
        if (json.optInt("status", 200) != 200 || !KuwoLyricPayload.hasLyrics(json)) {
            XposedLog.logW(sourceName, "Unusable payload for rid=$rid, status=" + json.optInt("status", 200))
            return null
        }
        LyricCacheStore.putAsync(null, LyricCacheStore.PROVIDER_KUWO, rid.toString(), json.toString())
        return json
    }

    private fun readCached(rid: Long): JSONObject? {
        val key = rid.toString()
        val bytes = LyricCacheStore.getBytes(null, LyricCacheStore.PROVIDER_KUWO, key) ?: return null
        val payload = runCatching { JSONObject(String(bytes, StandardCharsets.UTF_8)) }.getOrNull()
        if (payload != null && KuwoLyricPayload.hasLyrics(payload)) {
            XposedLog.logD(sourceName, "Lyric disk cache hit for rid=$key")
            return payload
        }
        XposedLog.logW(sourceName, "Discarding unusable cached payload for rid=$key")
        LyricCacheStore.delete(null, LyricCacheStore.PROVIDER_KUWO, key)
        return null
    }

    private fun get(url: String): JSONObject? = try {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Referer", "https://www.kuwo.cn/")
            .build()
        val call = HttpClients.standard.newCall(request)
        requests.withCall(call) { call.execute() }.use { response ->
            if (!response.isSuccessful) {
                XposedLog.logW(sourceName, "HTTP " + response.code + " from " + request.url.host)
                null
            } else {
                response.body.readTextBounded().let(::JSONObject)
            }
        }
    } catch (t: Throwable) {
        XposedLog.logW(sourceName, "GET failed: " + t.javaClass.simpleName + ": " + t.message)
        null
    }

    private fun getBytes(url: String): ByteArray? = try {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Referer", "https://www.kuwo.cn/")
            .build()
        val call = HttpClients.standard.newCall(request)
        requests.withCall(call) { call.execute() }.use { response ->
            if (!response.isSuccessful) {
                XposedLog.logW(sourceName, "HTTP " + response.code + " from " + request.url.host)
                null
            } else {
                response.body.readBytesBounded()
            }
        }
    } catch (t: Throwable) {
        XposedLog.logW(sourceName, "GET failed: " + t.javaClass.simpleName + ": " + t.message)
        null
    }

    private companion object {
        const val URL_PREFIX = "https://m.kuwo.cn/newh5/singles/songinfoandlrc?musicId="
        const val WORD_URL_PREFIX = "https://mlyric.kuwo.cn/mobi.s?f=web&type=lyric&lrcx=1&rid="
        const val WORD_CACHE_SUFFIX = "_lrcx"
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    }
}
