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
package com.hchen.superlyric.network

import com.hchen.superlyric.kernel.pipeline.LyricFormat
import com.hchen.superlyric.kernel.pipeline.LyricPipeline
import com.hchen.superlyric.kernel.pipeline.LyricRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class OnlineLyricFallbackPropertyTest {
    @Test
    fun `duration filter never turns a parseable online payload into a failure`() {
        val random = Random(20261227)
        val fragments = listOf(
            "", "[00:01.00]早行", "[05:00.000]远行", "[00:12.34]十二秒", "[1000:00.00]过界",
            "no timestamp", "[00:00]零", "[99:59.999]尾", "[00:01.00]第一行\n[05:00.000]第二行",
            "[14950,3530]<0,290,0>你<290,280,0>真", "[20990,2290]<0,330,0>并",
            "[00:01.00]副歌\n[1000:00.00]坏行", "[03:00.000]三分钟", "[06:30.000]六分半",
        )
        val durations = listOf(0L, 1L, 1_000L, 60_000L, 253_000L, 600_000L, Long.MAX_VALUE)
        repeat(500) { case ->
            val text = List(random.nextInt(0, 4)) { fragments[random.nextInt(fragments.size)] }
                .joinToString("\n")
            val duration = durations[random.nextInt(durations.size)]
            val format = if (random.nextBoolean()) LyricFormat.GENERAL else LyricFormat.AUTO
            val request = LyricRequest(format = format, text = text, durationMs = duration)
            val unfiltered = LyricPipeline.parse(request.copy(durationMs = 0L))
            val parsed = parseOnlineLyric("Test", request)
            assertEquals(
                unfiltered != null,
                parsed != null,
                "case=$case duration=$duration format=$format text=$text",
            )
            if (parsed != null) {
                assertTrue(parsed.lines.isNotEmpty(), "case=$case duration=$duration text=$text")
            }
        }
    }

    @Test
    fun `short host duration falls back instead of failing the parse`() {
        val text = "[03:00.000]第一句\n[04:00.000]第二句"
        val strict = LyricRequest(format = LyricFormat.GENERAL, text = text, durationMs = 1_000L)
        assertNull(LyricPipeline.parse(strict), "1s 时长应把 3 分钟后的行全部过滤掉")
        val parsed = parseOnlineLyric("Test", strict)
        assertNotNull(parsed, "过滤后为空时应退回不按时长过滤")
        assertEquals(listOf("第一句", "第二句"), parsed!!.lines.map { it.text })
        assertTrue(parsed.lines.zipWithNext().all { (a, b) -> a.startMs <= b.startMs })
    }
}
