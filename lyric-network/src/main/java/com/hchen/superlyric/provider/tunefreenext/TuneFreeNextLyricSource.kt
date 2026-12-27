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

import com.hchen.superlyric.kernel.catalog.LyricCatalog
import com.hchen.superlyric.kernel.identity.TrackIdentity
import com.hchen.superlyric.kernel.orchestrate.LyricSource
import com.hchen.superlyric.kernel.outcome.LyricOutcome
import com.hchen.superlyric.provider.kuwo.KuwoApiSource
import com.hchen.superlyric.provider.netease.NeteaseApiSource
import com.hchen.superlyric.provider.qishui.QishuiApiSource
import com.hchen.superlyric.provider.qq.QQApiSource

/**
 * TuneFreeNext 的在线取词：按 mediaId 的音源前缀直查对应曲库。
 *
 * 标题会被当前歌词行覆盖，不能用于检索；因此只解析 wy:/qq:/kw:/qs: 标识，
 * 其他音源返回 Unsupported，不下发纯音乐占位。
 */
class TuneFreeNextLyricSource internal constructor(
    private val netease: LyricSource,
    private val qq: LyricSource,
    private val kuwo: LyricSource,
    private val qishui: LyricSource,
) : LyricSource {
    constructor() : this(NeteaseApiSource(), QQApiSource(), KuwoApiSource(), QishuiApiSource())

    override val sourceName: String = "TuneFreeNext"

    override fun start(identity: TrackIdentity, session: LyricSource.Session) {
        cancel()
        val source = when (identity.catalogId?.catalog) {
            LyricCatalog.NETEASE -> netease
            LyricCatalog.QQ -> qq
            LyricCatalog.KUWO -> kuwo
            LyricCatalog.QISHUI -> qishui
            else -> {
                session.deliver(LyricOutcome.Unsupported("tunefree: unsupported catalog"))
                return
            }
        }
        // 发布层要求 title 非空白，否则整份歌词会被丢弃；宿主未提供标题时用稳定标识兜底。
        source.start(identity.copy(title = identity.title.ifBlank { identity.stableId ?: sourceName }), session)
    }

    override fun cancel() {
        netease.cancel()
        qq.cancel()
        kuwo.cancel()
        qishui.cancel()
    }
}
