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
package com.hchen.superlyric.provider.tunefreenext

import com.hchen.superlyric.kernel.catalog.CatalogId
import com.hchen.superlyric.kernel.catalog.LyricCatalog
import com.hchen.superlyric.kernel.identity.TrackIdentity
import com.hchen.superlyric.kernel.orchestrate.LyricSource
import com.hchen.superlyric.kernel.outcome.LyricOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class TuneFreeNextLyricSourceTest {
    private class FakeSource : LyricSource {
        override val sourceName = "fake"
        var starts = 0
        var cancels = 0
        var startedIdentity: TrackIdentity? = null

        override fun start(identity: TrackIdentity, session: LyricSource.Session) {
            starts++
            startedIdentity = identity
        }

        override fun cancel() {
            cancels++
        }
    }

    private class Fixture {
        val netease = FakeSource()
        val qq = FakeSource()
        val kuwo = FakeSource()
        val qishui = FakeSource()
        val source = TuneFreeNextLyricSource(netease, qq, kuwo, qishui)
    }

    private fun identity(catalog: LyricCatalog?): TrackIdentity = TrackIdentity(
        source = "test",
        stableId = "tunefree:test:1",
        title = "title",
        artist = "artist",
        durationMs = 1_000L,
        catalogId = catalog?.let { CatalogId(it, "1") },
    )

    private fun assertOnly(expected: FakeSource, fixture: Fixture, catalog: LyricCatalog) {
        val track = identity(catalog)
        fixture.source.start(track, LyricSource.Session { })
        assertEquals(1, expected.starts)
        assertEquals(track, expected.startedIdentity)
        for (fake in listOf(fixture.netease, fixture.qq, fixture.kuwo, fixture.qishui)) {
            if (fake !== expected) assertEquals(0, fake.starts)
        }
    }

    @Test
    fun `netease catalog dispatches only to the netease source`() {
        val fixture = Fixture()
        assertOnly(fixture.netease, fixture, LyricCatalog.NETEASE)
    }

    @Test
    fun `qq catalog dispatches only to the qq source`() {
        val fixture = Fixture()
        assertOnly(fixture.qq, fixture, LyricCatalog.QQ)
    }

    @Test
    fun `kuwo catalog dispatches only to the kuwo source`() {
        val fixture = Fixture()
        assertOnly(fixture.kuwo, fixture, LyricCatalog.KUWO)
    }

    @Test
    fun `qishui catalog dispatches only to the qishui source`() {
        val fixture = Fixture()
        assertOnly(fixture.qishui, fixture, LyricCatalog.QISHUI)
    }

    @Test
    fun `unknown catalog is unsupported without touching a source`() {
        val fixture = Fixture()
        val outcomes = mutableListOf<LyricOutcome>()
        fixture.source.start(identity(null), LyricSource.Session { outcomes += it })

        for (fake in listOf(fixture.netease, fixture.qq, fixture.kuwo, fixture.qishui)) {
            assertEquals(0, fake.starts)
        }
        assertEquals(1, outcomes.size)
        assertTrue(outcomes.single() is LyricOutcome.Unsupported)
    }

    @Test
    fun `start and cancel invalidate all sources before a new fetch`() {
        val fixture = Fixture()
        fixture.source.start(identity(LyricCatalog.KUWO), LyricSource.Session { })
        assertEquals(1, fixture.kuwo.starts)
        assertEquals(0, fixture.qishui.starts)
        for (fake in listOf(fixture.netease, fixture.qq, fixture.kuwo, fixture.qishui)) {
            assertEquals(1, fake.cancels)
        }

        fixture.source.cancel()
        for (fake in listOf(fixture.netease, fixture.qq, fixture.kuwo, fixture.qishui)) {
            assertEquals(2, fake.cancels)
        }
    }

    @Test
    fun `host title and artist survive dispatch and blank title gets a stable fallback`() {
        val random = Random(20261227)
        val catalogs = listOf(
            LyricCatalog.NETEASE,
            LyricCatalog.QQ,
            LyricCatalog.KUWO,
            LyricCatalog.QISHUI,
        )
        val pool = "歌词行文字测试 abcXYZ0123!@#\\t\\n[]{}:/"
        repeat(300) { case ->
            val catalog = catalogs[random.nextInt(catalogs.size)]
            fun text() = buildString {
                repeat(random.nextInt(0, 41)) { append(pool[random.nextInt(pool.length)]) }
            }
            val track = TrackIdentity(
                source = "TuneFreeNext",
                stableId = "tunefree:test:" + case,
                title = text(),
                artist = text(),
                durationMs = random.nextLong(0L, 600_000L),
                catalogId = CatalogId(catalog, "id-" + case),
            )
            val fixture = Fixture()
            fixture.source.start(track, LyricSource.Session { })
            val expected = when (catalog) {
                LyricCatalog.NETEASE -> fixture.netease
                LyricCatalog.QQ -> fixture.qq
                LyricCatalog.KUWO -> fixture.kuwo
                LyricCatalog.QISHUI -> fixture.qishui
                else -> error("unexpected catalog $catalog")
            }
            assertEquals(1, expected.starts, "case $case catalog=$catalog")
            val started = expected.startedIdentity
            val expectedTitle = track.title.ifBlank { track.stableId ?: "TuneFreeNext" }
            assertEquals(track.copy(title = expectedTitle), started, "case $case catalog=$catalog")
            assertTrue(started?.title?.isNotBlank() == true, "case $case")
            assertEquals(track.artist, started?.artist, "case $case")
            for (fake in listOf(fixture.netease, fixture.qq, fixture.kuwo, fixture.qishui)) {
                if (fake !== expected) assertEquals(0, fake.starts, "case $case catalog=$catalog")
            }
        }
    }

    @Test
    fun `catalogs without a tunefree source are unsupported and never dispatched`() {
        val supported = setOf(
            LyricCatalog.NETEASE,
            LyricCatalog.QQ,
            LyricCatalog.KUWO,
            LyricCatalog.QISHUI,
        )
        val unsupported = LyricCatalog.values().filter { it !in supported }
        assertTrue(unsupported.isNotEmpty())
        for (catalog in unsupported) {
            val fixture = Fixture()
            val outcomes = mutableListOf<LyricOutcome>()
            val track = identity(catalog).copy(title = "当前歌词行", artist = "歌手")
            fixture.source.start(track, LyricSource.Session { outcomes += it })
            for (fake in listOf(fixture.netease, fixture.qq, fixture.kuwo, fixture.qishui)) {
                assertEquals(0, fake.starts, "catalog=$catalog")
            }
            assertEquals(1, outcomes.size, "catalog=$catalog")
            assertTrue(outcomes.single() is LyricOutcome.Unsupported, "catalog=$catalog")
        }
    }
}
