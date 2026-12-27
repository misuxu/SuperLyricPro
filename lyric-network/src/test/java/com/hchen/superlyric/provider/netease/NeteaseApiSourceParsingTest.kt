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
import org.json.JSONObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class NeteaseApiSourceParsingTest {
    private fun channel(text: String): JSONObject = JSONObject().put("lyric", text)

    private fun parse(text: String) = LyricPipeline.parse(LyricRequest(format = LyricFormat.GENERAL, text = text))

    @Test
    fun `unusable yrc shell or junk falls back to a valid lrc channel`() {
        val lrc = "[00:01.00]第一句\n[00:02.00]第二句"
        for (yrc in listOf("", "   ", "{\"t\":0,\"c\":[]}", "not a timed line", "{\"t\":-1}")) {
            val payload = JSONObject()
                .put("yrc", channel(yrc))
                .put("lrc", channel(lrc))
            assertTrue(NeteaseApiSource.hasMainLyricChannel(payload), "yrc=$yrc")
            val selected = NeteaseApiSource.mainLyricText(payload)
            assertNotNull(selected, "yrc=$yrc")
            val doc = parse(selected!!)
            assertNotNull(doc, "yrc=$yrc")
            assertEquals(listOf("第一句", "第二句"), doc!!.lines.map { it.text }, "yrc=$yrc")
        }
    }

    @Test
    fun `parseable yrc wins and unavailable channels are rejected`() {
        val withYrc = JSONObject()
            .put("yrc", channel("[00:05.00]逐字优先"))
            .put("lrc", channel("[00:01.00]普通歌词"))
        assertEquals(NeteaseLyricText.normalize("[00:05.00]逐字优先"), NeteaseApiSource.mainLyricText(withYrc))

        val none = JSONObject()
            .put("yrc", channel("   "))
            .put("lrc", channel("没有时间轴"))
        assertFalse(NeteaseApiSource.hasMainLyricChannel(none))
        assertNull(NeteaseApiSource.mainLyricText(none))

        val translationOnly = JSONObject().put("ytlrc", channel("[00:01.00]译文"))
        assertFalse(NeteaseApiSource.hasMainLyricChannel(translationOnly))
    }

    @Test
    fun `selected netease channel is always normalized and parseable`() {
        val random = Random(20261227)
        val fragments = listOf(
            "", "   ", "[00:01.00]第一句", "[00:02.5]第二句", "[03:45.57]OP：嗨库文化",
            "[00:14.32]我不知道这样过了多少个日夜", "[1000:00.00]过界", "[00:00.000]零",
            "{\"t\":0,\"c\":[{\"tx\":\"作词: \"},{\"tx\":\"朱添泽\"}]}",
            "{\"t\":1000,\"c\":[{\"tx\":\"作曲: \"},{\"tx\":\"x\"}]}",
            "{\"t\":0,\"c\":[]}", "{\"t\":-1,\"c\":[{\"tx\":\"bad\"}]}", "{broken",
            "{\"t\":5000,\"c\":[{\"tx\":\"\"}]}", "not json",
        )
        fun randomText(): String {
            val count = random.nextInt(0, 7)
            return List(count) { fragments[random.nextInt(fragments.size)] }.joinToString("\n")
        }
        repeat(400) { case ->
            val yrcRaw = randomText()
            val lrcRaw = randomText()
            val payload = JSONObject()
                .put("yrc", channel(yrcRaw))
                .put("lrc", channel(lrcRaw))
            val yrcNorm = NeteaseLyricText.normalize(yrcRaw)
            val lrcNorm = NeteaseLyricText.normalize(lrcRaw)
            val yrcOk = yrcNorm.isNotBlank() && parse(yrcNorm) != null
            val lrcOk = lrcNorm.isNotBlank() && parse(lrcNorm) != null
            val selected = NeteaseApiSource.mainLyricText(payload)
            assertEquals(
                yrcOk || lrcOk,
                NeteaseApiSource.hasMainLyricChannel(payload),
                "case=$case yrc=$yrcRaw lrc=$lrcRaw",
            )
            when {
                yrcOk -> assertEquals(yrcNorm, selected, "case=$case yrc=$yrcRaw lrc=$lrcRaw")
                lrcOk -> assertEquals(lrcNorm, selected, "case=$case yrc=$yrcRaw lrc=$lrcRaw")
                else -> assertNull(selected, "case=$case yrc=$yrcRaw lrc=$lrcRaw")
            }
            if (selected != null) assertNotNull(parse(selected), "case=$case selected=$selected")
        }
    }
}
