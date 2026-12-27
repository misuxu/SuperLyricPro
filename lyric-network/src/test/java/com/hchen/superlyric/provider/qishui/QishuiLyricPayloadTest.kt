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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class QishuiLyricPayloadTest {
    private val payload = """
        {"status_code":0,"lyric":{"content":"[14950,3530]<0,290,0>你<290,280,0>真<680,290,0>的<970,280,0>懂<1320,190,0>唯<1510,180,0>一<2920,290,0>的<3210,140,0>定<3350,180,0>义\n[20990,2290]<0,330,0>并<480,330,0>不<840,190,0>简<1030,180,0>单<1560,330,0>如<1920,190,0>呼<2110,180,0>吸"},"seo_track":{"track":{"id":"7284443920741058562","name":"唯一","duration":253735,"artists":[{"name":"G.E.M. 邓紫棋"}]}}}
    """.trimIndent()

    private val identity = TrackIdentity(
        "TuneFreeNext",
        "tunefree:qs:7284443920741058562",
        "被歌词行污染的标题",
        "被改写的歌手",
        253_000L,
    )

    @Test
    fun `qishui payload keeps clean metadata and parses krc word timing`() {
        val json = JSONObject(payload)
        assertTrue(QishuiLyricPayload.hasLyrics(json))

        val lyric = QishuiLyricPayload.parse(json, identity)
        assertNotNull(lyric)
        assertEquals("唯一", lyric!!.title)
        assertEquals("G.E.M. 邓紫棋", lyric.artist)
        assertEquals(253_735L, lyric.durationMs)

        val doc = LyricPipeline.parse(
            LyricRequest(
                format = LyricFormat.GENERAL,
                text = lyric.content,
                title = lyric.title,
                artist = lyric.artist,
                durationMs = lyric.durationMs,
            )
        )
        assertNotNull(doc)
        assertEquals(listOf("你真的懂唯一的定义", "并不简单如呼吸"), doc!!.lines.map { it.text })
        assertEquals(14_950L, doc.lines.first().startMs)
        assertTrue(doc.lines.first().hasWords)
        assertEquals(9, doc.lines.first().words.size)
        assertEquals("你", doc.lines.first().words.first().text)
    }

    @Test
    fun `qishui error payload without lyric is rejected`() {
        val error = JSONObject("{\"status_code\":1000062,\"status_info\":{\"status_msg\":\"risk\"}}")
        assertFalse(QishuiLyricPayload.hasLyrics(error))
        assertNull(QishuiLyricPayload.parse(error, identity))
        assertFalse(QishuiLyricPayload.hasLyrics(JSONObject("{\"status_code\":0,\"lyric\":{\"content\":\"\"}}")))
    }
}
