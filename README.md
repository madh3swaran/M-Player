# M Player (Build 1)

**M Player** (`com.mady.mplayer`) is an all-codec Android video player built in **Pure Java + C/JNI (Zero Kotlin)**, inspired by Nova Player's gesture HUD and powered by `aos-AVP` / `LibVLC` / `FFmpeg`.

## Features
- **All-Codec Playback:** MKV, MP4, AVI, TS, FLV, WebM, MOV, WMV, H.264, H.265/HEVC, AV1 (`dav1d`), VP8/VP9, AC3, EAC3, DTS, TrueHD, AAC, FLAC, Opus, and ASS/SSA/SRT subtitles.
- **HW / SW Decoder Toggle:** Switch hardware (`MediaCodec`) and software (`FFmpeg`/`dav1d`) decoding live from the top player bar.
- **MX Gestures & One UI Sliders:** Swipe left for Brightness, right for Volume (One UI vertical capsules), horizontal swipe to seek, double-tap ±10s skip.
- **Video Enhance & Audio Correction:** Real-time LibVLC contrast/saturation/brightness filters (`Vivid HDR`, `Cinema Crisp`, `Bright Boost`) and Audio Sync delay (`-500ms` to `+500ms`).
- **Inbuilt Screenshot:** Captures live video frames via `PixelCopy` to `Pictures/MPlayer/`.
- **Themes & Custom Theme Creator:** `Classic`, `Cartoon / Anime`, `Christmas`, plus a built-in Custom Theme Creator & Editor.
- **Folder-Wise Browser:** Fast folder-grouped video browser with search and smooth transitions.

## Building from Source (Android / Termux / Linux)
Prerequisites: `clang` (NDK), `aapt2`, `javac` (JDK 8+), `d8`, `apksigner`, `python3`, and `libvlc-all-3.6.0.aar` (`classes.jar` + `arm64-v8a` `.so` libs).

```bash
bash build_apk.sh
```

## Developer
- **Mady** — [GitHub](https://github.com/madh3swaran) | [Telegram](https://t.me/madh3swaran)

## Credits & Licenses
- Special thanks to **Nova Video Player (`aos-AVP` 6.6.16)** (Apache License 2.0, see `assets/LICENSE.txt`).
- Powered by **LibVLC Android** (`LGPL-2.1+`), **FFmpeg**, **dav1d** (`BSD-2-Clause`), and **libass** (`ISC`).
