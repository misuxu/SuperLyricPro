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

import com.hchen.superlyric.kernel.identity.TrackIdentity
import com.hchen.superlyric.kernel.pipeline.LyricFormat
import com.hchen.superlyric.kernel.pipeline.LyricPipeline
import com.hchen.superlyric.kernel.pipeline.LyricRequest
import org.json.JSONObject

/**
 * 汽水音乐 seo_track 接口返回的 JSON 转换。
 *
 * lyric.content 是 KRC 形态的逐字歌词（[行起点,行时长]&lt;字偏移,字时长,?&gt;文本），
 * 通用解析管线可识别；seo_track.track 提供真实歌名、歌手、毫秒时长，用于覆盖被宿主
 * 歌词行污染的标题。
 */
internal object QishuiLyricPayload {
    data class Lyric(
        val content: String,
        val title: String,
        val artist: String,
        val durationMs: Long,
    )

    fun hasLyrics(payload: JSONObject): Boolean {
        if (payload.optInt("status_code", 0) != 0) return false
        val content = payload.optJSONObject("lyric")?.optString("content", "")?.trim().orEmpty()
        if (content.isEmpty()) return false
        // 只有管线真的解析出行才算可用：空白或没有时间轴的内容写盘后会永久命中失败
        return LyricPipeline.parse(LyricRequest(format = LyricFormat.GENERAL, text = content)) != null
    }

    fun parse(payload: JSONObject, identity: TrackIdentity): Lyric? {
        if (payload.optInt("status_code", 0) != 0) return null
        val content = payload.optJSONObject("lyric")?.optString("content", "")?.trim().orEmpty()
        if (content.isEmpty()) return null

        val track = payload.optJSONObject("seo_track")?.optJSONObject("track")
        val title = track?.optString("name", "")?.trim().orEmpty().ifEmpty { identity.title }
        val artists = track?.optJSONArray("artists")?.let { array ->
            buildList {
                for (index in 0 until array.length()) {
                    val name = array.optJSONObject(index)?.optString("name", "")?.trim().orEmpty()
                    if (name.isNotEmpty()) add(name)
                }
            }.joinToString("/")
        }.orEmpty().ifEmpty { identity.artist }
        val durationMs = track?.optLong("duration", 0L)?.takeIf { it > 0L } ?: identity.durationMs
        return Lyric(content = content, title = title, artist = artists, durationMs = durationMs)
    }
}
