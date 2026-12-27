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
import org.json.JSONArray
import org.json.JSONObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import kotlin.random.Random

class KuwoLyricPayloadPropertyTest {
    private val identity = TrackIdentity("TuneFreeNext", "tunefree:kw:317511307", "污染歌词行", "污染歌手", 0L)

    private val timePool = listOf(
        "0", "0.0", "1", "1.5", "12.34", "3599.999", "5999.99",
        "-1", "-0.0001", "abc", "", "NaN", "Infinity", "1e309", "9.9999999", "99999999999999999999",
    )
    private val textPool = listOf(
        "第一句", "Hello", "", "   ", "  有效  ", "含\\n换行", "[00:01.00]自带头", "尾行\\t",
    )

    private fun randomPayload(random: Random): JSONObject {
        val payload = JSONObject()
        if (random.nextBoolean()) payload.put("status", 200)
        val data = JSONObject()
        if (random.nextInt(4) != 0) {
            val list = JSONArray()
            repeat(random.nextInt(0, 12)) {
                when (random.nextInt(8)) {
                    0 -> list.put("not an object")
                    1 -> list.put(JSONObject.NULL)
                    else -> list.put(
                        JSONObject()
                            .put("time", timePool[random.nextInt(timePool.size)])
                            .put("lineLyric", textPool[random.nextInt(textPool.size)])
                    )
                }
            }
            data.put("lrclist", list)
        }
        if (random.nextInt(10) == 0) data.put("lrclist", "oops")
        if (random.nextBoolean()) {
            data.put(
                "songinfo",
                JSONObject()
                    .put("songName", if (random.nextBoolean()) "真实歌名" else "")
                    .put("artist", "真实歌手")
                    .put("album", "专辑")
                    .put("duration", listOf(0, 180, 253)[random.nextInt(3)]),
            )
        }
        payload.put("data", data)
        return payload
    }

    @Test
    fun `cacheability agrees with parse and the built lrc is always parseable`() {
        val random = Random(20261227)
        repeat(500) { case ->
            val payload = randomPayload(random)
            val hasLyrics = KuwoLyricPayload.hasLyrics(payload)
            val lyric = KuwoLyricPayload.parse(payload, identity)
            assertEquals(hasLyrics, lyric != null, "case=$case payload=$payload")
            if (lyric != null) {
                assertNotNull(KuwoLyricPayload.parse(payload, identity), "case=$case")
                val traces = ArrayList<String>()
                val doc = LyricPipeline.parseDetailed(
                    LyricRequest(format = LyricFormat.GENERAL, text = lyric.lrc),
                    onTrace = { trace ->
                        traces += "${trace.parserId}:${trace.accepted}:${trace.reason}:${trace.lineCount}"
                    },
                )
                assertNotNull(
                    doc,
                    "case=$case lrc=${lyric.lrc.take(200)} traces=$traces payload=$payload",
                )
            }
        }
    }

    @Test
    fun `valid lines are sorted and invalid entries never make a payload cacheable`() {
        val random = Random(777)
        val lyric = KuwoLyricPayload.parse(
            JSONObject(
                "{\"status\":200,\"data\":{\"lrclist\":[" +
                        "{\"lineLyric\":\"第二句\",\"time\":\"12.34\"}," +
                        "{\"lineLyric\":\"\",\"time\":\"2.0\"}," +
                        "{\"lineLyric\":\"\",\"time\":\"3.0\"}," +
                        "{\"lineLyric\":\"坏时间\",\"time\":\"-1\"}," +
                        "{\"lineLyric\":\"第一句\",\"time\":\"1.5\"}]}}"
            ),
            identity,
        )
        assertNotNull(lyric)
        assertEquals("[00:01.500]第一句\n[00:12.340]第二句", lyric!!.lrc)
        val times = mutableListOf<Double>()
        repeat(100) { times += random.nextInt(0, 600_000) / 100.0 }
        times.sort()
        val list = JSONArray()
        for ((index, time) in times.withIndex()) {
            list.put(JSONObject().put("time", time.toString()).put("lineLyric", "行$index"))
        }
        val payload = JSONObject().put("status", 200).put("data", JSONObject().put("lrclist", list))
        val parsed = KuwoLyricPayload.parse(payload, identity)
        assertNotNull(parsed)
        val starts = Regex("""\[(\d{2}):(\d{2})\.(\d{3})]""")
            .findAll(parsed!!.lrc)
            .map { it.groupValues[1].toLong() * 60_000L + it.groupValues[2].toLong() * 1_000L + it.groupValues[3].toLong() }
            .toList()
        assertEquals(100, starts.size)
        assertEquals(starts.sorted(), starts)
    }

    @Test
    fun `dirty line text cannot inject timestamps or split an entry`() {
        val lyric = KuwoLyricPayload.parse(
            JSONObject(
                "{\"status\":200,\"data\":{\"lrclist\":[" +
                        "{\"lineLyric\":\"[00:01.00]自带头\",\"time\":\"12.34\"}," +
                        "{\"lineLyric\":\"第一行\\n第二行\",\"time\":\"20\"}," +
                        "{\"lineLyric\":\"尾行[00:30.00]\",\"time\":\"25\"}]}}",
            ),
            identity,
        )
        assertNotNull(lyric)
        assertEquals(
            "[00:12.340]自带头\n[00:20.000]第一行 第二行\n[00:25.000]尾行",
            lyric!!.lrc,
        )
        val doc = LyricPipeline.parse(LyricRequest(format = LyricFormat.GENERAL, text = lyric.lrc))
        assertNotNull(doc)
        assertEquals(listOf("自带头", "第一行 第二行", "尾行"), doc!!.lines.map { it.text })
    }
}
