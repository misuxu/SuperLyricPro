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

import com.hchen.superlyric.kernel.identity.TrackIdentity
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToLong

/**
 * 酷我 songinfoandlrc 接口返回的 JSON 转换。
 *
 * lrclist 的 time 为秒（字符串，可带两位小数），lineLyric 为行文本；接口不提供逐字。
 * 转换成通用 LRC 后交给现有解析管线，同时用 songinfo 中的真实曲名/歌手/时长覆盖
 * 宿主元数据（宿主会把当前歌词行写进标题）。
 */
internal object KuwoLyricPayload {
    data class Lyric(
        val lrc: String,
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long,
    )

    fun hasLyrics(payload: JSONObject): Boolean =
        payload.optJSONObject("data")?.optJSONArray("lrclist")?.length()?.let { it > 0 } == true

    fun parse(payload: JSONObject, identity: TrackIdentity): Lyric? {
        val data = payload.optJSONObject("data") ?: return null
        val list = data.optJSONArray("lrclist") ?: return null
        if (list.length() == 0) return null

        val entries = ArrayList<Pair<Long, String>>()
        for (index in 0 until list.length()) {
            val item = list.optJSONObject(index) ?: continue
            val text = item.optString("lineLyric", "").trim()
            if (text.isEmpty()) continue
            val seconds = item.optString("time", "").toDoubleOrNull() ?: continue
            if (seconds.isNaN() || seconds.isInfinite() || seconds < 0.0) continue
            entries += (seconds * 1000.0).roundToLong() to text
            if (entries.size >= MAX_LINES) break
        }
        if (entries.isEmpty()) return null

        val lrc = entries.sortedBy { it.first }.joinToString("\n") { (startMs, text) ->
            val minutes = startMs / 60_000L
            val seconds = (startMs % 60_000L) / 1_000L
            val millis = startMs % 1_000L
            String.format(Locale.ROOT, "[%02d:%02d.%03d]%s", minutes, seconds, millis, text)
        }

        val info = data.optJSONObject("songinfo")
        val title = info?.optString("songName", "")?.trim().orEmpty().ifEmpty { identity.title }
        val artist = info?.optString("artist", "")?.trim().orEmpty().ifEmpty { identity.artist }
        val album = info?.optString("album", "")?.trim().orEmpty()
        val durationSeconds = info?.optLong("duration", 0L) ?: 0L
        val durationMs = if (durationSeconds > 0L) durationSeconds * 1_000L else identity.durationMs
        return Lyric(lrc = lrc, title = title, artist = artist, album = album, durationMs = durationMs)
    }

    private const val MAX_LINES = 5_000
}
