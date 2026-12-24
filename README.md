<div align="center">

<img src="screenshots/01_folders_home.jpg" width="120" style="border-radius: 20px;" alt="M Player" />

# 🎬 M Player

### *Next-Gen Pure Java + C/JNI All-Codec Video Player & Network Stream Hub for Android*

[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(ARM64)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/madh3swaran/M-Player/releases)
[![Language](https://img.shields.io/badge/Pure%20Java%20%2B%20C%2FJNI-Zero%20Kotlin-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://github.com/madh3swaran/M-Player)
[![Engine](https://img.shields.io/badge/Engine-LibVLC%20%2B%20MediaCodec-FF8800?style=for-the-badge&logo=vlcmediaplayer&logoColor=white)](https://www.videolan.org/)
[![Release](https://img.shields.io/badge/Build-5-4F8BFF?style=for-the-badge&logo=github&logoColor=white)](https://github.com/madh3swaran/M-Player/releases)
[![Telegram](https://img.shields.io/badge/Telegram-Updates%20Channel-26A5E4?style=for-the-badge&logo=telegram&logoColor=white)](https://t.me/+P4u9eSIGmFoxZTk1)

</div>

---

## 📸 Interface Showcase

<div align="center">
<table>
  <tr>
    <td align="center" width="33%">
      <img src="screenshots/01_folders_home.jpg" width="240" alt="Folder Browser" /><br/>
      <b>Smart Folder Browser</b><br/>
      <sub>Grid / List • S/M/L Cards • Instant Search</sub>
    </td>
    <td align="center" width="33%">
      <img src="screenshots/02_settings_hub.jpg" width="240" alt="Settings Hub" /><br/>
      <b>Expressive Settings Hub</b><br/>
      <sub>Themes • Codec • Audio • Dev Profile</sub>
    </td>
    <td align="center" width="33%">
      <img src="screenshots/03_stream_download.jpg" width="240" alt="Stream & Download" /><br/>
      <b>Stream &amp; Download Hub</b><br/>
      <sub>YouTube • Social • HLS/DASH • IPTV</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="screenshots/04_player_portrait.jpg" width="240" alt="Portrait Player" /><br/>
      <b>Portrait Auto-Fit Player</b><br/>
      <sub>HW/SW Toggle • Speed • Bottom Lock/Rotate</sub>
    </td>
    <td align="center" width="33%">
      <img src="screenshots/05_player_tools_expanded.jpg" width="240" alt="Expanded Tools" /><br/>
      <b>Expandable Pro Toolbar</b><br/>
      <sub>Audio • Subtitles • Screenshot • Enhance</sub>
    </td>
    <td align="center" width="33%">
      <img src="screenshots/06_player_landscape.jpg" width="240" alt="Landscape Player" /><br/>
      <b>Landscape Fullscreen</b><br/>
      <sub>One-Row Auto-Expanded HUD • 4K60 Ready</sub>
    </td>
  </tr>
</table>
</div>

---

## ⚡ Core Architecture & Capabilities

<table>
  <tr>
    <td>🎥 <b>Universal All-Codec Engine</b></td>
    <td>Powered by <b>LibVLC</b> + custom <b>C/JNI</b> native layer (<code>libavpnative.so</code>). Plays <b>4K 60fps</b>, HEVC (H.265), AV1, VP9, MKV, MP4, FLV, AVI, TS, MOV &amp; more with instant <b>HW / SW</b> switching and full-viewport SW surface scaling.</td>
  </tr>
  <tr>
    <td>⏩ <b>Zero-Freeze Seek &amp; Pop Preview</b></td>
    <td>Direct <code>MediaStore</code> file-path resolution for random-access seeking, smooth <code>1.5x</code>–<code>4.0x</code> playback, 10s skip without stalls, and a live <b>thumbnail pop preview</b> while scrubbing or skipping.</td>
  </tr>
  <tr>
    <td>🌐 <b>Multi-Tier Stream &amp; Download</b></td>
    <td>Stream or download from <b>YouTube, TikTok, X/Twitter, Reddit, Vimeo, Dailymotion</b>, <b>HLS (<code>.m3u8</code>)</b>, <b>DASH (<code>.mpd</code>)</b>, <b>IPTV (<code>.m3u</code>)</b> &amp; <b>RTSP/RTMP</b> with custom <code>User-Agent</code>, <code>Referer</code>, and buffer profiles.</td>
  </tr>
  <tr>
    <td>🗂️ <b>Media Library &amp; File Actions</b></td>
    <td>Icon-based <b>List / Grid</b> switcher, <b>S / M / L</b> folder sizing, and a docked bottom action bar on long-press for <b>Play, Move, Copy, Rename, Share, Delete</b> (Scoped Storage ready), &amp; <b>Info</b>.</td>
  </tr>
  <tr>
    <td>🎛️ <b>Pro Video, Codec &amp; Audio</b></td>
    <td><b>Aspect Ratio, Speed (0.25x–4.0x), Video Enhance</b> (<i>Vivid HDR, Cinema Crisp, Bright Boost</i>), <b>Resume Prompt, Seek Step, Orientation, Deinterlacing, Frame Skip, Subtitle Encoding, Equalizer Presets, OpenSL ES / AudioTrack, SPDIF, Audio Sync</b> &amp; <b>200% Volume Boost</b>.</td>
  </tr>
  <tr>
    <td>🎨 <b>Material 3 Expressive Themes</b></td>
    <td>Switch built-in themes (<i>Classic, Cartoon/Anime, Christmas</i>) or create, edit, and delete custom themes with corner radius &amp; outline controls.</td>
  </tr>
  <tr>
    <td>🔄 <b>Auto GitHub &amp; Telegram Updates</b></td>
    <td>Built-in release checker against GitHub Releases with in-app APK download/install and Telegram channel alerts.</td>
  </tr>
</table>

---

## 🛠️ Tech Stack & Project Layout

```text
M-Player-Source/
├── AndroidManifest.xml       # Scoped storage, FileProvider & orientation config
├── build_apk.sh              # On-device ARM64 build (clang + aapt2 + javac + d8 + apksigner)
├── jni/avp_native.c          # Native C/JNI bridge (libavpnative.so)
├── lib/arm64-v8a/            # LibVLC + native ARM64 shared libraries
├── src/com/mady/mplayer/     # Pure Java source (zero Kotlin)
│   ├── MainActivity.java     # Folder & video browser, grid/list, docked file ops
│   ├── PlayerActivity.java   # LibVLC player, HW/SW scaling, gestures, seek pop preview
│   ├── StreamHubActivity.java# Stream & download UI + IPTV channel picker
│   ├── StreamDownloadHelper.java # Multi-tier URL resolver & DownloadManager
│   ├── SettingsActivity.java # Unified settings, dev card & updater
│   └── ThemeManager.java     # Material 3 theming & custom theme builder
├── res/                      # Expressive Material 3 layouts & vector/PNG assets
├── assets/                   # Fonts (Waltograph / Disney) & license metadata
└── screenshots/              # App UI showcase captures
```

---

## 🔨 Building from Source

Designed to compile **purely in Java + C/JNI** (zero Kotlin, zero Gradle overhead) using Android SDK build tools (`aapt2`, `javac`, `d8`, `apksigner`) and `aarch64-linux-android-clang`:

```bash
bash build_apk.sh
```

---

## 📥 Releases & Updates

- **GitHub Releases:** [github.com/madh3swaran/M-Player/releases](https://github.com/madh3swaran/M-Player/releases)
- **Telegram Updates Channel:** [Join Telegram](https://t.me/+P4u9eSIGmFoxZTk1)

---

<div align="center">

### 👨‍💻 Designed & Crafted by **Mady**

[![GitHub](https://img.shields.io/badge/GitHub-madh3swaran-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/madh3swaran)
[![Telegram](https://img.shields.io/badge/Telegram-madh3swaran-26A5E4?style=for-the-badge&logo=telegram&logoColor=white)](https://t.me/+P4u9eSIGmFoxZTk1)

</div>
