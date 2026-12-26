# MN Mp3 Edit

Offline, ad-free, zero-permission Android MP3 & audio editor built with **Kotlin**, **Jetpack Compose**, and **FFmpegKit Audio (16 KB aligned)**, featuring **MN Music Player** display themes and a zero-background-battery architecture.

## Features
- **Trim + Effects:** Precision timeline drag handles & timestamp fields, fade in/out, volume boost, playback speed, 5-band EQ, ID3 metadata editor, and undo/redo.
- **Lossless Trim:** Instant cut preserving exact source format and audio quality without re-encoding.
- **Merge / Add Songs:** Join multiple MP3/audio tracks together, reorder tracks, and apply optional smooth crossfade transitions.
- **Split:** Cut a track into two separate audio files at any timestamp.
- **Converter:** Convert single or batch audio files between MP3 (128/192/256/320 kbps), WAV, M4A, OGG, and FLAC.
- **Effects:** Noise reduction (`afftdn`), EBU R128 loudness normalization (`loudnorm`), reverse, and loop.
- **Metadata & Cover Art:** Edit Title, Artist, Album, Year, and embedded album cover art in place.
- **Display Themes:** 7 MN Music Player dark themes (Neon Night, AMOLED Black, Ocean Blue, Royal Purple, Sunset Gold, Emerald, Rose Gold).

## Privacy, Security & Battery
- **100% Offline & Zero Permissions:** No `INTERNET`, `ACCESS_NETWORK_STATE`, storage, wake-lock, or background-service permissions. Files open and save strictly through Android's Storage Access Framework (`SAF`).
- **Automated Manifest Gate:** `verifyDebugZeroPermissions` and `verifyReleaseZeroPermissions` fail the Gradle build if any network, ad, or forbidden permission enters the merged manifest.
- **0% Background Battery:** No background services or wake locks; preview playback and position polling pause automatically on `ON_PAUSE` / `ON_STOP`.

## License & Attribution
Licensed under **GPL-3.0** (see [LICENSE](LICENSE)). Adapted from [Samovarsky/MaterialTrim](https://github.com/Samovarsky/MaterialTrim) with audio-only focus, MN Music Player theming, `executeWithArguments` hardening, and lifecycle battery optimizations.
