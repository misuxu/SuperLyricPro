# SuperLyricPro

[简体中文](README.md) | English

SuperLyricPro is a derivative LSPosed lyrics module based on upstream [SuperLyric](https://github.com/HChenX/SuperLyric), maintained by [misuxu](https://github.com/misuxu). It keeps the upstream hook and online lyric acquisition paths and adds a TuneFreeNext provider plus the Pro release workflow.

- Project: https://github.com/misuxu/SuperLyricPro
- Upstream: https://github.com/HChenX/SuperLyric
- Default branch: <code>pro</code> (development and releases); <code>master</code> mirrors upstream only
- Application ID: <code>com.misuxu.superlyricpro</code>
- Current version: <code>4.2-pro.2</code> (based on upstream 4.2; fixes TuneFreeNext lyric and cache edge cases, see the [build log](docs/tunefreenext/build-log.md))
- Upstream sync and conflict policy: [docs/upstream-sync.md](docs/upstream-sync.md)

## Relationship with upstream

- <code>master</code> only mirrors upstream; Pro development, versioning and releases live on the default branch <code>pro</code>.
- Upstream GPL license, author credit and contributors are preserved. SuperLyric API remains [HChenX/SuperLyricApi](https://github.com/HChenX/SuperLyricApi).
- Pro identity (application ID, signing key, version, app name, README/About links) belongs to this project. Upstream sync keeps Pro identity and takes upstream features/tests. See [docs/superlyricpro.md](docs/superlyricpro.md).

## Features

- Acquires lyrics through host hooks or online endpoints, choosing the path per app.
- Publishes lyrics to 4.0 clients through the super_lyric.v4 frame interface and keeps the 3.x super_lyric interface.
- Playback state and progress come from the system MediaSession; the module publishes full lyrics only.
- TuneFreeNext: looks up four online catalogs directly by <code>mediaId</code> (NetEase / QQ / Kuwo / Qishui) without relying on the title that Bluetooth lyrics overwrite.

## Supported apps

| App | Package | Mode |
| :--- | :--- | :--- |
| Apple Music | com.apple.android.music | Hook |
| BoDian Music | cn.wenyu.bodian | Hook + Kugou fallback |
| Kugou Music | com.kugou.android | Hook |
| Kugou Music Lite | com.kugou.android.lite | Hook |
| Kuwo Music | cn.kuwo.player | Hook + Kugou fallback |
| Kuwo Music Car | cn.kuwo.kwmusiccar | Hook + Kugou fallback |
| Migu Music | cmccwm.mobilemusic | Hook + Kugou fallback |
| Mi Music | com.miui.player | Hook |
| NetEase Cloud Music | com.netease.cloudmusic | Network |
| Poweramp | com.maxmpz.audioplayer | Hook (local LRC / lyric cache) + Kugou fallback |
| QQ Music | com.tencent.qqmusic | Hook |
| Salt Music | com.salt.music | Hook + Kugou fallback |
| Soda Music | com.luna.music | Hook + Kugou fallback |
| TuneFreeNext | com.sayqz.tunefreenext.app | Network (direct ID lookup: wy / qq / kw / qs) |
| Spotify | com.spotify.music | Network |
| Flamingo | No fixed package | Native API |
| [Cone Player](https://coneplayer.trantor.ink) | ink.trantor.coneplayer | Native API |
| [BreezyMusic](https://github.com/BlueEve04/BreezyMusic) | com.breezy.music | Native API |

## Acquisition modes

- Hook: reads the host's internal lyric model without network access.
- Hook + Kugou fallback: reads the host lyric first; if the hook misses or times out, searches the Kugou library by title, artist, and duration.
- Network: uses host media information and online endpoints, with local caching.
- Native API: the host integrates SuperLyric API directly.

TuneFreeNext catalog mapping and endpoints: [docs/tunefreenext/README.md](docs/tunefreenext/README.md) (Chinese).

## Install and releases

- Release APK: [release/](release/); checksums: [release/SHA256SUMS.txt](release/SHA256SUMS.txt).
- Pro uses <code>com.misuxu.superlyricpro</code>, separate from upstream <code>com.hchen.superlyric</code>. Uninstall or disable the old package before installing Pro so both modules do not publish at the same time.
- Enable SuperLyricPro in LSPosed, select <code>system</code> and the music apps you need (TuneFreeNext must be selected; add others as needed), then reboot.
- Signing, versioning, migration and build notes: [docs/superlyricpro.md](docs/superlyricpro.md).
- Verification status: NetEase and QQ were verified on-device with a pre-Pro debug build; Kuwo and Qishui passed live endpoint and unit tests; the Pro build has not been installed on a device yet. See [docs/tunefreenext/verification.md](docs/tunefreenext/verification.md).

## Documentation

- [docs/superlyricpro.md](docs/superlyricpro.md): Pro identity, signing, versions, build and migration
- [docs/tunefreenext/README.md](docs/tunefreenext/README.md): TuneFreeNext four-catalog provider
- [docs/tunefreenext/verification.md](docs/tunefreenext/verification.md): verification record
- [docs/tunefreenext/build-log.md](docs/tunefreenext/build-log.md): build and test log
- [docs/tunefreenext/superlyric-api-integration.md](docs/tunefreenext/superlyric-api-integration.md): SuperLyricApi integration guide for TuneFreeNext authors
- [docs/upstream-sync.md](docs/upstream-sync.md): upstream sync workflow and conflict handling

## API project

[SuperLyricApi](https://github.com/HChenX/SuperLyricApi)

## Notice

- Based on [HChenX/SuperLyric](https://github.com/HChenX/SuperLyric), licensed under GPLv3; upstream copyright belongs to HChenX and contributors.
- Use of this module is at the user's own risk; this project is not responsible for other derivative projects.
- Credit the original author and this project when using code from this repository.
