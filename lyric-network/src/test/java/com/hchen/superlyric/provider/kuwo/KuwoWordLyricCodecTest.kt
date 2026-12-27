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

import com.hchen.superlyric.kernel.pipeline.LyricFormat
import com.hchen.superlyric.kernel.pipeline.LyricPipeline
import com.hchen.superlyric.kernel.pipeline.LyricRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.zip.Deflater
import kotlin.random.Random

class KuwoWordLyricCodecTest {
    private val xorKey = "yeelion".toByteArray(StandardCharsets.US_ASCII)

    private fun zlib(data: ByteArray): ByteArray {
        val deflater = Deflater()
        deflater.setInput(data)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(1024)
        while (!deflater.finished()) {
            val count = deflater.deflate(buffer)
            out.write(buffer, 0, count)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun envelope(body: ByteArray, lrcx: Int): ByteArray {
        val header = "TP=content\r\nlrcx=$lrcx\r\n\r\n".toByteArray(StandardCharsets.US_ASCII)
        return header + body
    }

    private fun encodeWord(text: String): ByteArray {
        val raw = text.toByteArray(StandardCharsets.UTF_8)
        val xored = ByteArray(raw.size) { index ->
            (raw[index].toInt() xor xorKey[index % xorKey.size].toInt()).toByte()
        }
        return envelope(zlib(Base64.getEncoder().encode(xored)), lrcx = 1)
    }

    private fun encodePlain(text: String, lrcxLine: Boolean = true): ByteArray {
        val header = if (lrcxLine) {
            "TP=content\r\nlrcx=0\r\n\r\n"
        } else {
            "TP=content\r\n\r\n"
        }
        return header.toByteArray(StandardCharsets.US_ASCII) + zlib(text.toByteArray(StandardCharsets.UTF_8))
    }

    @Test
    fun `word and plain payloads round trip arbitrary unicode text`() {
        val random = Random(20261227)
        val alphabet = listOf("歌", "词", "字", "a", "Z", "1", " ", "\t", "…", "😀", "[", "]", "<", ">")
        repeat(300) { case ->
            val builder = StringBuilder("词")
            repeat(random.nextInt(0, 40)) { builder.append(alphabet[random.nextInt(alphabet.size)]) }
            val text = builder.toString()
            assertEquals(text, KuwoWordLyricCodec.decode(encodeWord(text)), "word case=$case text=$text")
            val plainBody = if (random.nextBoolean()) encodePlain(text) else encodePlain(text, lrcxLine = false)
            assertEquals(text, KuwoWordLyricCodec.decode(plainBody), "plain case=$case text=$text")
        }
    }

    @Test
    fun `header matching is case insensitive and a plain body strips one bom`() {
        val word = encodeWord("歌词正文")
        val lower = String(word, StandardCharsets.ISO_8859_1)
            .replace("TP=content", "tp=content")
            .replace("lrcx=1", "LRCX=1")
            .toByteArray(StandardCharsets.ISO_8859_1)
        assertEquals("歌词正文", KuwoWordLyricCodec.decode(lower))
        assertEquals("hello", KuwoWordLyricCodec.decode(encodePlain("\uFEFFhello")))
        assertNull(KuwoWordLyricCodec.decode(encodePlain("   \n\t ")))
        assertNull(KuwoWordLyricCodec.decode(encodePlain("")))
    }

    @Test
    fun `malformed responses are rejected without throwing`() {
        assertNull(KuwoWordLyricCodec.decode(ByteArray(0)))
        assertNull(KuwoWordLyricCodec.decode("TP=content\r\n".toByteArray(StandardCharsets.US_ASCII)))
        val lfOnly = "TP=content\n\n".toByteArray(StandardCharsets.US_ASCII) + zlib("hello".toByteArray())
        assertNull(KuwoWordLyricCodec.decode(lfOnly))
        val noContent = "TP=none\r\n\r\n".toByteArray(StandardCharsets.US_ASCII) + zlib("hello".toByteArray())
        assertNull(KuwoWordLyricCodec.decode(noContent))
        val garbageBody = "TP=content\r\nlrcx=1\r\n\r\n".toByteArray(StandardCharsets.US_ASCII) +
                ByteArray(64) { 0x7A }
        assertNull(KuwoWordLyricCodec.decode(garbageBody))
        val badBase64 = envelope(zlib("这不是 base64".toByteArray(StandardCharsets.UTF_8)), lrcx = 1)
        assertNull(KuwoWordLyricCodec.decode(badBase64))
        val random = Random(77)
        repeat(400) { case ->
            val bytes = random.nextBytes(random.nextInt(0, 600))
            val decoded = KuwoWordLyricCodec.decode(bytes)
            assertTrue(decoded == null || decoded.isNotBlank(), "case=$case")
        }
    }

    @Test
    fun `decoded lrcx keeps real metadata and word timing through the pipeline`() {
        val fixture = "[kuwo:026]\n" +
                "[ti:测试歌名]\n" +
                "[ar:测试歌手]\n" +
                "[al:测试专辑]\n" +
                "[00:00.000]<500,-500>你<1000,0>好\n" +
                "[00:04.000]<500,-500>再<1500,500>见"
        for (payload in listOf(encodeWord(fixture), encodePlain(fixture))) {
            val text = KuwoWordLyricCodec.decode(payload)
            assertEquals(fixture, text)
            val doc = LyricPipeline.parse(
                LyricRequest(format = LyricFormat.GENERAL, text = text!!, durationMs = 10_000L)
            )
            assertNotNull(doc)
            assertEquals("测试歌名", doc!!.title)
            assertEquals("测试歌手", doc.artist)
            assertEquals("测试专辑", doc.album)
            assertEquals(2, doc.lines.size)
            assertEquals("你好", doc.lines[0].text)
            assertTrue(doc.lines.any { it.hasWords })
        }
    }
}
