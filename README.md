<p align="center">
  <img src="docs/hop-banner.svg" alt="HOP Browser Showcase Banner" width="100%"/>
</p>

<p align="center">
  <img src="docs/hop-icon.svg" alt="HOP Browser Logo" width="100" height="100"/>
</p>

<h1 align="center">HOP Browser</h1>

<p align="center">
  <strong><code>type. hop. done.</code></strong><br/>
  A fast, terminal-speed privacy browser for Android — engineered with <strong>Kotlin &amp; Jetpack Compose</strong>,<br/>
  built-in <strong>Tor + DNS-over-HTTPS Route</strong>, <strong>layered network &amp; cosmetic AdBlock</strong>, and <strong>command-line navigation</strong>.
</p>

<p align="center">
  <a href="https://github.com/krishkumarcodes/Hop/releases/latest">
    <img src="https://img.shields.io/badge/Channel-Latest%20%26%20Stable%20(v3.0.0)-E86A50?style=for-the-badge&labelColor=111113" alt="Latest & Stable v3.0.0"/>
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9336)-2B2B32?style=for-the-badge&labelColor=111113&logo=android&logoColor=F4F2ED" alt="Android 8.0+"/>
  <img src="https://img.shields.io/badge/Package-com.showden.hop-2B2B32?style=for-the-badge&labelColor=111113&logo=kotlin&logoColor=E86A50" alt="Package com.showden.hop"/>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-2B2B32?style=for-the-badge&labelColor=111113" alt="MIT License"/>
  </a>
  <a href="https://github.com/krishkumarcodes">
    <img src="https://img.shields.io/badge/Developer-Showden-2B2B32?style=for-the-badge&labelColor=111113&logo=github&logoColor=F4F2ED" alt="Developer Showden"/>
  </a>
</p>

---

## Latest & Stable Release (`v3.0.0`)

<p align="center">
  <strong>Recommended for all users</strong> — compact R8-shrunk ABI splits (~19 MB each) with Tor, Snowflake, obfs4, DoH, layered AdBlock, and the rebuilt H-hop logo.
</p>

<p align="center">
  <a href="https://github.com/krishkumarcodes/Hop/releases/latest/download/HOP-v3.0.0-arm64-v8a.apk">
    <img src="docs/btn-download-arm64.svg" alt="Download HOP v3.0.0 arm64-v8a Latest & Stable APK" width="380"/>
  </a>
  &nbsp;&nbsp;
  <a href="https://github.com/krishkumarcodes/Hop/releases/latest/download/HOP-v3.0.0-armeabi-v7a.apk">
    <img src="docs/btn-download-armv7.svg" alt="Download HOP v3.0.0 armeabi-v7a Latest & Stable APK" width="380"/>
  </a>
</p>

<p align="center">
  <sub>
    Choose <strong><code>arm64-v8a</code></strong> for virtually all modern 64-bit Android phones, or <strong><code>armeabi-v7a</code></strong> for legacy 32-bit ARM devices.<br/>
    Mirror files inside repo: <a href="APK/HOP-v3.0.0-arm64-v8a.apk"><code>APK/HOP-v3.0.0-arm64-v8a.apk</code></a> · <a href="APK/HOP-v3.0.0-armeabi-v7a.apk"><code>APK/HOP-v3.0.0-armeabi-v7a.apk</code></a>
  </sub>
</p>

### Archived Releases (Older Versions)

| Version | Status | Notes | Download |
| :--- | :--- | :--- | :--- |
| **`v3.0.0`** | **Latest & Stable** | Rebuilt logo, Hop List, Route (DoH & Tor), layered cosmetic AdBlock, ABI splits | [**Latest Release**](https://github.com/krishkumarcodes/Hop/releases/latest) |
| `v2.0.0` | `Archived` | Theme Studio, TickerHost, Split View, Focus Mode, Tab Trail | [![v2.0.0](https://img.shields.io/badge/APK-v2.0.0%20Archived-2B2B32?style=flat&labelColor=18181B)](https://github.com/krishkumarcodes/Hop/releases/download/v2.0.0/HOP-v2.0.0.apk) · [`repo`](APK/HOP-v2.0.0.apk) |
| `v1.0.0` | `Archived` | Initial minimal CLI-inspired WebView browser release | [![v1.0.0](https://img.shields.io/badge/APK-v1.0.0%20Archived-2B2B32?style=flat&labelColor=18181B)](https://github.com/krishkumarcodes/Hop/releases/download/v1.0.0/HOP-v1.apk) · [`repo`](APK/HOP-v1.apk) |

---

## Core Highlights

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>&gt;_ Command-First Prompt &amp; Bangs</h3>
      <p>Navigate URLs, search engines, <strong>24 <code>:colon</code> commands</strong>, and <strong>12 <code>!bang</code> shortcuts</strong> from a single adaptable top or bottom command bar. Swipe horizontally across the bar to switch tabs, tap path breadcrumbs to climb origins, or switch into <strong>Focus Mode</strong> (<code>:focus</code>) with one subtle exit handle.</p>
    </td>
    <td width="50%" valign="top">
      <h3>&#8644; Hop List Gesture &amp; Split Tabs</h3>
      <p>Zero cluttered tab bars. Press, hold, and slide from the tab counter button to open the live <strong>Hop list</strong> with thumbnail previews and smooth horizontal slide transitions. Organize tabs inside <strong>Tab Overview</strong> (<code>cards</code> | <code>list</code>), draggable <strong>Split View</strong> (<code>:split</code>), or hierarchical <strong>Tab Trail</strong> (<code>:trail</code>).</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>&#9737; HOP-Only Route (DoH &amp; Tor)</h3>
      <p>Routes <strong>only HOP WebView traffic</strong> via <code>androidx.webkit.ProxyController</code> without VPN permissions. Choose <strong>Direct</strong>, <strong>Secure DNS (DoH)</strong> (Cloudflare, Quad9, AdGuard), or bundled <strong>Tor</strong> (<code>tor-android</code> + <code>IPtProxy</code> <strong>Snowflake</strong> &amp; <strong>obfs4</strong>) with WebRTC isolation, <strong>New Identity</strong>, and zero silent fallbacks.</p>
    </td>
    <td width="50%" valign="top">
      <h3>&#9783; Layered Shield &amp; Diagnostics</h3>
      <p>Off-main-thread <strong>EasyList + EasyPrivacy</strong> network blocking paired with <strong>cosmetic CSS hiding</strong> (<code>##</code> &amp; <code>#@#</code> exceptions). Hardens WebView with HTTPS-first, third-party cookie blocking, Referer stripping, WebGL &amp; Canvas protection, top blocked domain stats, and broken-page diagnostics.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>&#9638; Start Page+ &amp; Wallpaper Crop</h3>
      <p>Customize your start terminal with 6 vector/ASCII hero modes, personalized greeting, inline quick notes, reorderable sections, foldered <strong>Speed Dials</strong> (<code>icons</code> | <code>list</code> | <code>tiles</code>), and Photo Picker wallpapers with interactive <strong>crop, zoom, blur &amp; dim controls</strong>.</p>
    </td>
    <td width="50%" valign="top">
      <h3>&#9673; Theme Engine, Library &amp; QR</h3>
      <p>12 curated palettes (Ink, Paper, AMOLED, Nord Frost, Oxide Red, etc.), a contrast-verified hex seed generator, square controls, custom fonts (<code>Space Grotesk</code>, <code>JetBrains Mono</code>, <code>Lora</code>), <strong>Reader Mode + TTS</strong>, <strong>Userscripts</strong>, HTML/JSON backups, Biometric lock, and <strong>CameraX + ZXing QR</strong>.</p>
    </td>
  </tr>
</table>

---

## Architecture & Package Layout

<p align="center">
  <img src="docs/hop-architecture.svg" alt="HOP Browser Architecture Diagram" width="100%"/>
</p>

```text
app/src/main/java/com/showden/hop/
├── HopApplication.kt       # Database, Preferences, AdBlock & Route initialization
├── MainActivity.kt         # Single-activity Compose host, Focus Mode, Biometric & Photo Picker
├── browser/                # WebViewPool, client hardening, thumbnail capture & JS hooks
├── data/
│   ├── backup/             # Netscape HTML & full JSON import/export
│   ├── db/                 # Room v3 schema, DAOs & migrations (MIGRATION_1_2, MIGRATION_2_3)
│   └── prefs/              # DataStore settings & Route/Theme/UI enums
├── domain/
│   ├── commands/           # CommandParser (:commands, !bangs, URL breadcrumbs)
│   └── userscripts/        # Pattern matcher & injection scheduler
├── downloads/              # Foreground DownloadService & progress flow
├── privacy/                # Off-main-thread EasyList/EasyPrivacy + cosmetic CSS engine
├── route/                  # RouteManager, SecureDnsProxyServer (DoH), TorRouteController (IPtProxy)
└── ui/                     # HopViewModel, Theme/Color/Type, Icons & modular Compose components
```

---

## Commands & Search Bangs Reference

<details>
<summary><strong>Expand all 24 Colon Commands &amp; 12 Search Bangs</strong></summary>

<br/>

| Command | Action | Command | Action |
| :--- | :--- | :--- | :--- |
| `:new` | Open new tab | `:route` / `:tor` / `:dns` | Open Route settings (Direct / DoH / Tor) |
| `:private` | Open private tab | `:studio` | Open Theme Customizer |
| `:close` | Close active tab | `:theme <name>` | Switch between the 12 built-in themes |
| `:tabs` | Open Tab Overview (`cards` / `list`) | `:stats` | Open `stats.today` &amp; top blocked domains |
| `:split` | Toggle Split View | `:qr` | Generate QR code for current page |
| `:focus` | Toggle Focus Mode | `:scan` | Launch CameraX QR scanner |
| `:trail` | View tab parent-child tree | `:find <text>` | Find text inside current page |
| `:hist` / `:bm` / `:dl` | History / Bookmarks / Downloads | `:read` / `:desk` / `:dark` | Reader Mode / Desktop UA / Force Dark |
| `:clear` | Clear selected browsing data | `:share` / `:pdf` / `:help` | Share URL / Export PDF / Command Help |

**Built-in Bangs:** `!g` Google · `!d` DuckDuckGo · `!b` Brave · `!s` Startpage · `!q` Qwant · `!e` Ecosia · `!m` Mojeek · `!ma` Marginalia · `!w` Wikipedia · `!wiki` Wiktionary · `!yt` YouTube · `!gh` GitHub

</details>

---

## Building from Source

```bash
# 1. Clone the repository
git clone https://github.com/krishkumarcodes/Hop.git
cd Hop

# 2. Run pure-JVM unit tests
./gradlew :app:testDebugUnitTest --tests "com.showden.hop.HopUnitTest"

# 3. Build compact ABI-split APKs (arm64-v8a & armeabi-v7a)
./gradlew :app:assembleDebug
```

Build outputs are generated inside `app/build/outputs/apk/debug/`.

---

## Changelog & Documentation

- Complete release & verification log: [`APK/CHANGELOG.md`](APK/CHANGELOG.md)
- Contributing guidelines: [`CONTRIBUTING.md`](CONTRIBUTING.md)
- Security reporting policy: [`SECURITY.md`](SECURITY.md)

---

## Developer & License

Created, architected, and maintained by **Showden** ([@krishkumarcodes](https://github.com/krishkumarcodes))  
Contact: [`krishkumarcodes@gmail.com`](mailto:krishkumarcodes@gmail.com)  
Licensed under the [**MIT License**](LICENSE).

<p align="center">
  <img src="docs/hop-footer.svg" alt="HOP Browser Footer" width="100%"/>
</p>
