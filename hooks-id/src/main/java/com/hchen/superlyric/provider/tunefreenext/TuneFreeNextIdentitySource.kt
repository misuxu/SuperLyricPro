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

import android.media.MediaMetadata
import com.hchen.superlyric.identity.BaseIdentitySource
import com.hchen.superlyric.kernel.catalog.CatalogId
import com.hchen.superlyric.kernel.catalog.CatalogIds
import com.hchen.superlyric.kernel.catalog.LyricCatalog
import com.hchen.superlyric.kernel.identity.TrackIdentity
import com.hchen.superlyric.shared.HostTrackFacts
import com.hchen.superlyric.shared.hostString

/**
 * TuneFreeNext 宿主身份：曲目标识在 MediaMetadata 的 mediaId 中，带音源前缀。
 *
 * TuneFreeNext 开启蓝牙歌词时会把当前歌词行写进 title，因此识别只依赖 mediaId：
 * wy: 后接网易云数字歌曲 ID，qq: 后接 QQ 音乐 songMID。没有前缀的 mediaId 仍作为
 * 稳定标识保留，但不会被在线来源直查。
 */
class TuneFreeNextIdentitySource(private val providerTag: String) : BaseIdentitySource() {
    override fun install() = Unit

    override fun current(metadata: MediaMetadata): TrackIdentity = current(
        metadata.hostString(MediaMetadata.METADATA_KEY_MEDIA_ID).trim(),
        metadata.hostString(MediaMetadata.METADATA_KEY_TITLE),
        metadata.hostString(MediaMetadata.METADATA_KEY_ARTIST),
        metadata.getLong(MediaMetadata.METADATA_KEY_DURATION),
    )

    internal fun current(mediaId: String, title: String, artist: String, durationMs: Long): TrackIdentity {
        val rawId = mediaId.trim()
        val identity = TrackIdentity(
            source = providerTag,
            stableId = TrackIdentity.stableId(NAMESPACE, rawId),
            title = title,
            artist = artist,
            durationMs = durationMs,
            catalogId = catalogIdOf(rawId),
        )
        update(HostTrackFacts(identity))
        return identity
    }

    internal companion object {
        private const val NAMESPACE = "tunefree"

        fun catalogIdOf(mediaId: String): CatalogId? {
            val rawId = mediaId.trim()
            val separator = rawId.indexOf(':')
            if (separator <= 0 || separator == rawId.lastIndex) return null
            val prefix = rawId.substring(0, separator).lowercase()
            val value = rawId.substring(separator + 1).trim()
            return when (prefix) {
                "wy" -> CatalogIds.neteaseSongId(value)
                    ?.let { CatalogId(LyricCatalog.NETEASE, it.toString()) }

                "qq" -> CatalogIds.qqMid(value)
                    ?.let { CatalogId(LyricCatalog.QQ, it) }

                "kw" -> CatalogIds.kuwoRid(value)
                    ?.let { CatalogId(LyricCatalog.KUWO, it.toString()) }

                "qs" -> CatalogIds.qishuiTrackId(value)
                    ?.let { CatalogId(LyricCatalog.QISHUI, it) }

                else -> null
            }
        }
    }
}
