<div align="center">

<!-- Hi-Tech Animated Wave Header -->
<img src="https://capsule-render.vercel.app/api?type=waving&color=0:0B1221,55:172554,100:38BDF8&height=210&section=header&text=M%20Player&fontSize=52&fontColor=FFFFFF&animation=fadeIn&desc=All-Codec%20Video%20Studio%20%E2%80%A2%20Pure%20Java%20%2B%20C%2FJNI&descAlignY=72&descSize=15" width="100%" alt="M Player Header" />

<!-- Animated Typing Telemetry -->
<a href="https://github.com/madh3swaran/M-Player/releases">
  <img src="https://readme-typing-svg.demolab.com?font=JetBrains+Mono&weight=600&size=15&duration=3000&pause=900&color=38BDF8&center=true&vCenter=true&multiline=false&width=640&height=36&lines=4K+60fps+All-Codec+Engine+%E2%80%A2+Auto+HW%2FSW+Fallback;Floating+Capsule+HUD+%E2%80%A2+Zero-Freeze+Seek+%26+Pop+Preview;YouTube+%E2%80%A2+HLS+(.m3u8)+%E2%80%A2+DASH+(.mpd)+%E2%80%A2+IPTV+(.m3u)" alt="M Player Capabilities" />
</a>

<br/>

<!-- Live Stars, Downloads & Release Telemetry -->
[![GitHub Stars](https://img.shields.io/github/stars/madh3swaran/M-Player?style=for-the-badge&logo=github&color=38BDF8&labelColor=0F172A)](https://github.com/madh3swaran/M-Player/stargazers)
[![Total Downloads](https://img.shields.io/github/downloads/madh3swaran/M-Player/total?style=for-the-badge&logo=android&color=22C55E&labelColor=0F172A)](https://github.com/madh3swaran/M-Player/releases)
[![Latest Release](https://img.shields.io/github/v/release/madh3swaran/M-Player?style=for-the-badge&label=Latest&color=6366F1&labelColor=0F172A)](https://github.com/madh3swaran/M-Player/releases/latest)
[![Platform](https://img.shields.io/badge/Android-7.0%2B%20ARM64-3DDC84?style=for-the-badge&logo=android&logoColor=white&labelColor=0F172A)](https://github.com/madh3swaran/M-Player/releases)
[![Engine](https://img.shields.io/badge/LibVLC%20%2B%20JNI-Zero%20Kotlin-F59E0B?style=for-the-badge&logo=vlcmediaplayer&logoColor=white&labelColor=0F172A)](https://github.com/madh3swaran/M-Player)

<br/>

**[⬇️ Download Latest APK](https://github.com/madh3swaran/M-Player/releases/latest) &nbsp;•&nbsp; [📢 Telegram Updates](https://t.me/+P4u9eSIGmFoxZTk1) &nbsp;•&nbsp; [⭐ Star on GitHub](https://github.com/madh3swaran/M-Player)**

</div>

---

### ⚡ Why M Player?

M Player is engineered from the ground up in **pure Java + C/JNI** (zero Kotlin, zero Gradle bloat) with a custom **floating capsule UI** designed to feel distinct, fast, and fluid across **phones, tablets, and landscape displays**.

- **🎬 Universal All-Codec Engine** — Plays **4K 60fps**, **HEVC (H.265)**, **AV1**, **VP9**, **MKV**, **MP4**, **TS**, **FLV**, **AVI**, **MOV**, **WMV**, and **WebM** with automatic **HW → SW fallback** so exotic profiles never stall.
- **⏩ Flawless Seek & Replay** — Direct `MediaStore` path + `FileDescriptor` fallback, instant timeline scrubbing with **live thumbnail pop preview**, smooth `0.25x–4.0x` speed, and seamless replay after end-of-file.
- **🛸 Signature Floating Capsule UI** — Glassmorphic floating header, pill-shaped bottom view/action docks, and a compact cockpit player HUD instead of generic flat bars.
- **🌐 Stream & Download Hub** — Stream or download from **YouTube, TikTok, X/Twitter, Reddit, Vimeo**, **HLS (`.m3u8`)**, **DASH (`.mpd`)**, **IPTV (`.m3u`)**, and **RTSP/RTMP** with custom `User-Agent`, `Referer`, and buffer profiles.
- **🎛️ Pro Audio & Video Controls** — **OpenSL ES / AudioTrack**, 5-band Equalizer presets, **SPDIF** passthrough, **200% Volume Boost**, Audio Sync, **Vivid HDR / Cinema Crisp / Bright Boost** video enhance, and Material 3 custom themes.
- **⬇️ Bottom-Sheet In-App Updater** — Checks GitHub Releases, displays **exact APK download size**, and downloads/installs directly from a sleek bottom sheet.

---

### 📸 Visual Tour *(Mobile • Tablet • Landscape)*

<div align="center">

<img src="screenshots/01_folders_home.jpg" width="240" alt="Smart Folder Browser" />
<img src="screenshots/04_player_portrait.jpg" width="240" alt="Portrait Player HUD" />
<img src="screenshots/03_stream_download.jpg" width="240" alt="Stream and Download Hub" />

<br/>

<img src="screenshots/05_player_tools_expanded.jpg" width="240" alt="Expandable Pro Toolbar" />
<img src="screenshots/02_settings_hub.jpg" width="240" alt="Settings and Dev Hub" />

<br/>

<img src="screenshots/06_player_landscape.jpg" width="640" alt="Landscape Fullscreen Player" />

</div>

---

<details>
<summary><b>🛠️ Architecture & Build Pipeline (Tap to Expand)</b></summary>

```text
m-player/
├── AndroidManifest.xml            # Build 6 (versionCode 18), Scoped Storage, FileProvider
├── build_apk.sh                   # On-device ARM64 build (clang + aapt2 + javac + d8 + apksigner)
├── jni/avp_native.c               # Native C/JNI bridge (libavpnative.so)
├── lib/arm64-v8a/                 # LibVLC + native ARM64 shared libraries
├── src/com/mady/mplayer/          # Pure Java source (zero Kotlin)
│   ├── MainActivity.java          # Floating capsule browser, grid/list, docked file ops
│   ├── PlayerActivity.java        # LibVLC + MediaCodec/SW auto-fallback, seek pop preview
│   ├── StreamHubActivity.java     # Stream & download UI + IPTV channel picker
│   ├── StreamDownloadHelper.java  # Multi-tier URL resolver & DownloadManager
│   ├── SettingsActivity.java      # Unified settings & bottom GitHub-synced Dev card
│   ├── UpdateChecker.java         # Bottom-sheet GitHub updater with APK size readout
│   └── ThemeManager.java          # Material 3 theming & custom theme builder
└── res/                           # Round integrated M-Play vector icon & adaptive layouts
```

```bash
bash build_apk.sh
```

</details>

---

<div align="center">

<a href="https://github.com/madh3swaran">
  <img src="https://github.com/madh3swaran.png?size=110" width="76" style="border-radius: 50%;" alt="Mady" />
</a>

### Crafted by **Mady**

[![GitHub](https://img.shields.io/badge/GitHub-madh3swaran-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/madh3swaran)
[![Telegram](https://img.shields.io/badge/Telegram-Updates%20Channel-26A5E4?style=for-the-badge&logo=telegram&logoColor=white)](https://t.me/+P4u9eSIGmFoxZTk1)

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:38BDF8,50:172554,100:0B1221&height=100&section=footer" width="100%" alt="M Player Footer" />

</div>
