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

class KuwoLyricPayloadTest {
    private val payload = """
        {"status":200,"data":{"lrclist":[
          {"lineLyric":"第二句","time":"12.34"},
          {"lineLyric":"第一句","time":"1.5"},
          {"lineLyric":"","time":"2.0"}
        ],"songinfo":{"songName":"测试歌曲","artist":"测试歌手","album":"测试专辑","duration":200}}}
    """.trimIndent()

    private val identity = TrackIdentity("TuneFreeNext", "tunefree:kw:317511307", "标题", "歌手", 166_000L)

    @Test
    fun `kuwo payload keeps clean metadata and converts timed lines to sorted lrc`() {
        val json = JSONObject(payload)
        assertTrue(KuwoLyricPayload.hasLyrics(json))

        val lyric = KuwoLyricPayload.parse(json, identity)
        assertNotNull(lyric)
        assertEquals("测试歌曲", lyric!!.title)
        assertEquals("测试歌手", lyric.artist)
        assertEquals("测试专辑", lyric.album)
        assertEquals(200_000L, lyric.durationMs)
        assertTrue(lyric.lrc.contains("[00:01.500]第一句"))
        assertTrue(lyric.lrc.contains("[00:12.340]第二句"))
        assertTrue(lyric.lrc.indexOf("第一句") < lyric.lrc.indexOf("第二句"))

        val doc = LyricPipeline.parse(
            LyricRequest(
                format = LyricFormat.GENERAL,
                text = lyric.lrc,
                title = lyric.title,
                artist = lyric.artist,
                durationMs = lyric.durationMs,
            )
        )
        assertNotNull(doc)
        assertEquals(listOf("第一句", "第二句"), doc!!.lines.map { it.text })
        assertEquals(1_500L, doc.lines.first().startMs)
        assertEquals(12_340L, doc.lines.last().startMs)
    }

    @Test
    fun `kuwo payload without lyrics is rejected`() {
        val empty = JSONObject("{\"status\":200,\"data\":{\"lrclist\":[]}}")
        assertFalse(KuwoLyricPayload.hasLyrics(empty))
        assertNull(KuwoLyricPayload.parse(empty, identity))
        assertNull(KuwoLyricPayload.parse(JSONObject("{\"status\":301,\"data\":null}"), identity))
    }
}
