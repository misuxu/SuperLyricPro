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
package com.hchen.superlyric.provider.tunefreenext;

import androidx.annotation.NonNull;

import com.hchen.processor.HookThis;
import com.hchen.superlyric.provider.base.LyricPlan;
import com.hchen.superlyric.provider.base.MusicProvider;
import com.hchen.superlyric.shared.HostIdentitySource;

/**
 * TuneFreeNext 歌词提供者
 *
 * <p>歌词在 Flutter/Dart 侧，Java 层没有可 Hook 的歌词模型；这里只读取 MediaSession
 * 的媒体 ID 并走在线接口。音源前缀决定在线曲库：wy 网易云、qq QQ 音乐、kw 酷我、qs 汽水。
 */
@HookThis(targetPackage = "com.sayqz.tunefreenext.app")
public class TuneFreeNextProvider extends MusicProvider {
    private static final String TAG = "TuneFreeNextProvider";

    private final TuneFreeNextIdentitySource identity = new TuneFreeNextIdentitySource(TAG);

    @NonNull
    @Override
    protected String getProviderTag() {
        return TAG;
    }

    @NonNull
    @Override
    protected HostIdentitySource createIdentitySource() {
        return identity;
    }

    @NonNull
    @Override
    protected LyricPlan createLyricPlan() {
        return new LyricPlan(null, new TuneFreeNextLyricSource());
    }
}
