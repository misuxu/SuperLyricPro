/*
 * This file is part of SuperLyric.
 *
 * SuperLyric is free software: you can redistribute it and/or modify it under the terms of the GNU
 * General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * SuperLyric is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with SuperLyric. If not,
 * see <https://www.gnu.org/licenses/>.
 *
 * Copyright (C) 2025-2026 HChenX
 */
package com.hchen.superlyric.provider.kuwo

import com.hchen.superlyric.kernel.decode.DecodeException
import com.hchen.superlyric.kernel.decode.Zlib
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * 酷我移动端逐字歌词响应解码
 *
 * 响应由 ASCII 头部和空行后的 zlib 流组成；lrcx=1 的解压结果是带密钥的 Base64，
 * lrcx=0 的解压结果直接就是文本。头部不是 TP=content 时没有可用歌词。
 */
internal object KuwoWordLyricCodec {
    private const val HEADER_LIMIT = 512
    private val XOR_KEY = "yeelion".toByteArray(StandardCharsets.US_ASCII)

    fun decode(response: ByteArray): String? {
        val bodyStart = findBodyStart(response) ?: return null
        val header = String(response, 0, bodyStart, StandardCharsets.US_ASCII)
        val lines = header.split(Regex("\r?\n")).filter { it.isNotEmpty() }
        if (!lines.firstOrNull().orEmpty().equals("TP=content", ignoreCase = true)) return null
        val wordEncoded = lines.any {
            it.equals("lrcx=1", ignoreCase = true)
        }
        val inflated = try {
            Zlib.inflateToString(response.copyOfRange(bodyStart, response.size))
        } catch (_: DecodeException) {
            return null
        }
        val text = if (!wordEncoded) {
            inflated
        } else {
            val compact = inflated.filterNot { it.isWhitespace() }
            val decoded = runCatching { Base64.getDecoder().decode(compact) }.getOrNull()
                ?: return null
            for (index in decoded.indices) {
                decoded[index] = (decoded[index].toInt() xor XOR_KEY[index % XOR_KEY.size].toInt()).toByte()
            }
            String(decoded, StandardCharsets.UTF_8)
        }
        return text.removePrefix("\uFEFF").takeIf { it.isNotBlank() }
    }

    private fun findBodyStart(response: ByteArray): Int? {
        val limit = minOf(response.size - 3, HEADER_LIMIT)
        var index = 0
        while (index < limit) {
            if (response[index] == '\r'.code.toByte() &&
                response[index + 1] == '\n'.code.toByte() &&
                response[index + 2] == '\r'.code.toByte() &&
                response[index + 3] == '\n'.code.toByte()
            ) {
                return index + 4
            }
            index++
        }
        return null
    }
}
