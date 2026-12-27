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

import com.hchen.superlyric.kernel.model.LyricDoc
import com.hchen.superlyric.kernel.pipeline.LyricRequest
import com.hchen.superlyric.utils.LyricDiag

/**
 * 解析在线取词载荷，宿主给出的曲目时长把全部歌词行过滤掉时退回不按时长过滤。
 *
 * 缓存只按曲目标识校验，不绑定宿主时长；若时长偏短时整份载荷解析为空，
 * 该载荷仍会被判定可用而反复命中失败。退回后至少保留歌词行，不把可解析载荷变成永久失败。
 */
internal fun parseOnlineLyric(source: String, request: LyricRequest): LyricDoc? {
    LyricDiag.parse(source, request)?.let { return it }
    if (request.durationMs <= 0L) return null
    return LyricDiag.parse(source, request.copy(durationMs = 0L))
}
