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
package com.hchen.superlyric.provider.netease

import org.json.JSONObject
import java.util.Locale

/**
 * 网易云新版歌词的信用行使用 JSON 行表示（{"t":0,"c":[{"tx":"作词: "},...]}），
 * 其后才是普通 LRC 行。通用解析器只认有序的 LRC，因此先把 JSON 行转换成带时间戳的
 * LRC 行，再按开始时间重排；无法识别的行原样保留，避免吞掉正常歌词。
 */
internal object NeteaseLyricText {
    private val TIMESTAMP = Regex("""^\s*\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")

    fun normalize(raw: String): String {
        if (raw.isEmpty() || !raw.contains('{')) return raw
        val lines = ArrayList<String>()
        for (line in raw.lineSequence()) {
            val trimmed = line.trim()
            if (!trimmed.startsWith("{")) {
                lines += line
                continue
            }
            lines += jsonLineToLrc(trimmed) ?: line
        }

        // 信用行在前、正文行在后，且中间可能夹着片尾的 OP/版权行；通用库要求按时间升序。
        val headers = ArrayList<String>()
        val timed = ArrayList<Pair<Long, String>>()
        for (line in lines) {
            val startMs = startMsOf(line)
            if (startMs == null) headers += line else timed += startMs to line
        }
        return (headers + timed.sortedBy { it.first }.map { it.second }).joinToString("\n")
    }

    private fun startMsOf(line: String): Long? {
        val match = TIMESTAMP.find(line) ?: return null
        val minutes = match.groupValues[1].toLongOrNull() ?: return null
        val seconds = match.groupValues[2].toLongOrNull() ?: return null
        val fraction = when (val value = match.groupValues[3]) {
            "" -> 0L
            else -> when (value.length) {
                1 -> value.toLongOrNull()?.times(100)
                2 -> value.toLongOrNull()?.times(10)
                else -> value.take(3).toLongOrNull()
            } ?: return null
        }
        return minutes * 60_000L + seconds * 1_000L + fraction
    }

    private fun jsonLineToLrc(line: String): String? {
        val obj = runCatching { JSONObject(line) }.getOrNull() ?: return null
        val startMs = obj.optLong("t", -1L)
        if (startMs < 0L) return null
        val cells = obj.optJSONArray("c") ?: return null
        val text = buildString {
            for (index in 0 until cells.length()) {
                cells.optJSONObject(index)?.optString("tx", "")?.let(::append)
            }
        }.trim()
        if (text.isEmpty()) return null

        val minutes = startMs / 60_000L
        val seconds = (startMs % 60_000L) / 1_000L
        val millis = startMs % 1_000L
        return String.format(Locale.ROOT, "[%02d:%02d.%03d]%s", minutes, seconds, millis, text)
    }
}
