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
import com.hchen.superlyric.kernel.outcome.LyricOutcome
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

class QishuiLyricSourcePropertyTest {
    private val identity = TrackIdentity("TuneFreeNext", "tunefree:qs:7284443920741058562", "污染歌词行", "污染歌手", 253_000L)

    private val validKrc = "[14950,3530]<0,290,0>你<290,280,0>真\n[20990,2290]<0,330,0>并<480,330,0>不"

    private fun randomString(random: Random): String {
        val pool = "歌词行测试 abcXYZ0123[]<>,:(){}!\\t\\n"
        return buildString { repeat(random.nextInt(0, 80)) { append(pool[random.nextInt(pool.length)]) } }
    }

    @Test
    fun `invalid track statuses are unsupported even when lyric content is present`() {
        val random = Random(1000005)
        for (status in listOf(1000005, 1000091)) {
            repeat(20) { case ->
                val content = if (case % 2 == 0) validKrc else randomString(random)
                val payload = JSONObject()
                    .put("status_code", status)
                    .put("lyric", JSONObject().put("content", content))
                    .put("seo_track", JSONObject().put("track", JSONObject().put("name", "真实歌名")))
                assertFalse(QishuiLyricPayload.hasLyrics(payload), "status=$status case=$case")
                assertNull(QishuiLyricPayload.parse(payload, identity), "status=$status case=$case")
                val outcome = QishuiApiSource.failureFor(payload)
                assertTrue(outcome is LyricOutcome.Unsupported, "status=$status case=$case outcome=$outcome")
            }
        }
    }

    @Test
    fun `only status zero is left for success parsing and other statuses stay retryable`() {
        val random = Random(42)
        val statuses = listOf(0, 1000005, 1000091, 1000062, -1, 1, Int.MAX_VALUE, Int.MIN_VALUE) +
                List(50) { random.nextInt() }
        for ((index, status) in statuses.withIndex()) {
            val payload = JSONObject().put("status_code", status)
            val outcome = QishuiApiSource.failureFor(payload)
            when (status) {
                1000005, 1000091 -> assertTrue(
                    outcome is LyricOutcome.Unsupported, "index=$index status=$status outcome=$outcome"
                )

                0 -> assertNull(outcome, "index=$index")
                else -> assertTrue(
                    outcome is LyricOutcome.TransientFailure, "index=$index status=$status outcome=$outcome"
                )
            }
        }
        assertNull(QishuiApiSource.failureFor(JSONObject()))
    }

    @Test
    fun `cacheable qishui payloads always parse into non-empty lyric documents`() {
        val random = Random(20261227)
        val contentPool = listOf(
            "", " ", "\\n\\t", "不是歌词", "{\"status\":0}",
            "[00:01.00]普通LRC", "[00:01.00]第一行\\n[00:02.00]第二行",
            validKrc, "[99:59.999]尾行", "[1000:00.000]超长时间",
            "[00:00]没有时长", "[999999999999999999999]x",
        ) + List(30) { randomString(random) }
        repeat(400) { case ->
            val status = listOf(0, 0, 0, 1000005, 1000091, random.nextInt(-5, 50))[random.nextInt(6)]
            val content = contentPool[random.nextInt(contentPool.size)]
            val payload = JSONObject()
                .put("status_code", status)
                .put("lyric", JSONObject().put("content", content))
            val contentTrimmed = content.trim()
            val expected = status == 0 && contentTrimmed.isNotEmpty() &&
                    LyricPipeline.parse(LyricRequest(format = LyricFormat.GENERAL, text = contentTrimmed)) != null
            val hasLyrics = QishuiLyricPayload.hasLyrics(payload)
            assertEquals(expected, hasLyrics, "case=$case status=$status content=${content.take(80)}")
            if (hasLyrics) {
                assertNotNull(QishuiLyricPayload.parse(payload, identity), "case=$case")
                assertNull(QishuiApiSource.failureFor(payload), "case=$case")
            }
        }
    }
}
