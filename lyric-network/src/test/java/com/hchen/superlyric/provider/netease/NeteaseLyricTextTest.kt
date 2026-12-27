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

import com.hchen.superlyric.kernel.pipeline.LyricFormat
import com.hchen.superlyric.kernel.pipeline.LyricPipeline
import com.hchen.superlyric.kernel.pipeline.LyricRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NeteaseLyricTextTest {
    private val hybrid = """
        {"t":0,"c":[{"tx":"作词: "},{"tx":"朱添泽"}]}
        {"t":1000,"c":[{"tx":"作曲: "},{"tx":"朱添泽"}]}
        [03:45.57]OP：嗨库文化
        [00:14.32]我不知道这样过了多少个日夜
        [00:21.20]每到凌晨对你的思念不停歇
    """.trimIndent()

    @Test
    fun `json credit lines become timestamped lrc lines`() {
        val normalized = NeteaseLyricText.normalize(hybrid)

        assertFalse(normalized.contains("{\"t\""))
        assertTrue(normalized.contains("[00:00.000]作词: 朱添泽"))
        assertTrue(normalized.contains("[00:01.000]作曲: 朱添泽"))
        assertTrue(normalized.contains("[00:14.32]我不知道这样过了多少个日夜"))
    }

    @Test
    fun `normalized hybrid lyric parses into ordered lines`() {
        val doc = LyricPipeline.parse(
            LyricRequest(
                format = LyricFormat.GENERAL,
                text = NeteaseLyricText.normalize(hybrid),
            )
        )

        assertNotNull(doc)
        assertEquals("作词: 朱添泽", doc!!.lines.first().text)
        assertEquals(0L, doc.lines.first().startMs)
        assertTrue(doc.lines.any { it.text == "我不知道这样过了多少个日夜" && it.startMs == 14_320L })
        assertTrue(doc.lines.zipWithNext().all { (a, b) -> a.startMs <= b.startMs })
    }

    @Test
    fun `plain lrc and unknown text are left intact`() {
        assertEquals("[00:01.00]Hello\n[00:02.00]World", NeteaseLyricText.normalize("[00:01.00]Hello\n[00:02.00]World"))
        assertEquals("not json", NeteaseLyricText.normalize("not json"))
        assertEquals("{broken", NeteaseLyricText.normalize("{broken"))
    }
}
