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
package com.hchen.superlyric.provider.qishui

import com.hchen.hooktool.log.XposedLog
import com.hchen.superlyric.kernel.catalog.CatalogIds
import com.hchen.superlyric.kernel.catalog.LyricCatalog
import com.hchen.superlyric.kernel.identity.TrackIdentity
import com.hchen.superlyric.kernel.orchestrate.LyricSource
import com.hchen.superlyric.kernel.outcome.LyricOutcome
import com.hchen.superlyric.kernel.pipeline.LyricFormat
import com.hchen.superlyric.kernel.pipeline.LyricRequest
import com.hchen.superlyric.network.HttpClients
import com.hchen.superlyric.network.parseOnlineLyric
import com.hchen.superlyric.network.readTextBounded
import com.hchen.superlyric.provider.base.FetchSlot
import com.hchen.superlyric.utils.LyricCacheStore
import okhttp3.Request
import org.json.JSONObject
import java.nio.charset.StandardCharsets

/**
 * 汽水音乐歌词 API 取词来源
 *
 * 走 h5 页面的 seo_track 接口（仅需 web UA，免签名）：返回逐字歌词与完整曲目信息。
 * 汽水曲目使用雪花 track_id，与宿主 mediaId 的 qs: 前缀一一对应。
 */
class QishuiApiSource : LyricSource {
    override val sourceName: String = "QishuiApi"

    private val requests = FetchSlot()

    override fun start(identity: TrackIdentity, session: LyricSource.Session) {
        requests.launch(sourceName, session) { resolve(identity) }
    }

    override fun cancel() {
        requests.invalidate()
    }

    private fun resolve(identity: TrackIdentity): LyricOutcome {
        val trackId = CatalogIds.lyricId(identity, LyricCatalog.QISHUI, CatalogIds::qishuiTrackId)
            ?: return LyricOutcome.Unsupported("qishui: no identifier")

        val payload = fetchPayload(trackId) ?: return LyricOutcome.TransientFailure(null)
        failureFor(payload)?.let { return it }
        val lyric = QishuiLyricPayload.parse(payload, identity)
            ?: return LyricOutcome.TransientFailure(null)

        val doc = parseOnlineLyric(
            sourceName,
            LyricRequest(
                format = LyricFormat.GENERAL,
                text = lyric.content,
                title = lyric.title,
                artist = lyric.artist,
                durationMs = lyric.durationMs,
                lyricId = identity.stableId,
            )
        ) ?: return LyricOutcome.TransientFailure(null)

        XposedLog.logI(
            sourceName,
            "Fetched lyric for track=$trackId, lines=" + doc.lines.size +
                    ", wordTimed=" + doc.lines.any { it.hasWords }
        )
        return LyricOutcome.Success(doc)
    }

    private fun fetchPayload(trackId: String): JSONObject? {
        readCached(trackId)?.let { return it }

        val json = get("$URL_PREFIX" + trackId + "&device_platform=web") ?: return null
        if (!QishuiLyricPayload.hasLyrics(json)) {
            XposedLog.logD(sourceName, "No usable lyric payload for track=" + trackId +
                    ", status=" + json.optInt("status_code", 0))
            return json
        }
        LyricCacheStore.putAsync(null, LyricCacheStore.PROVIDER_QISHUI, trackId, json.toString())
        return json
    }

    private fun readCached(trackId: String): JSONObject? {
        val bytes = LyricCacheStore.getBytes(null, LyricCacheStore.PROVIDER_QISHUI, trackId) ?: return null
        val payload = runCatching { JSONObject(String(bytes, StandardCharsets.UTF_8)) }.getOrNull()
        if (payload != null && QishuiLyricPayload.hasLyrics(payload)) {
            XposedLog.logD(sourceName, "Lyric disk cache hit for track=" + trackId)
            return payload
        }
        XposedLog.logW(sourceName, "Discarding unusable cached payload for track=" + trackId)
        LyricCacheStore.delete(null, LyricCacheStore.PROVIDER_QISHUI, trackId)
        return null
    }

    private fun get(url: String): JSONObject? = try {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Referer", "https://music.douyin.com/")
            .header("Accept", "application/json, text/plain, */*")
            .build()
        val call = HttpClients.standard.newCall(request)
        requests.withCall(call) { call.execute() }.use { response ->
            if (!response.isSuccessful) {
                XposedLog.logD(sourceName, "HTTP " + response.code + " from " + request.url.host)
                null
            } else {
                response.body.readTextBounded().let(::JSONObject)
            }
        }
    } catch (t: Throwable) {
        XposedLog.logD(sourceName, "GET failed: " + t.message)
        null
    }

    internal companion object {
        private val INVALID_TRACK_STATUS_CODES = setOf(1000005, 1000091)

        fun failureFor(payload: JSONObject): LyricOutcome? {
            val status = payload.optInt("status_code", 0)
            return when {
                status in INVALID_TRACK_STATUS_CODES ->
                    LyricOutcome.Unsupported("qishui: invalid track id")

                status != 0 -> LyricOutcome.TransientFailure(null)
                else -> null
            }
        }

        private const val URL_PREFIX = "https://api.qishui.com/luna/h5/seo_track?track_id="
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    }
}
