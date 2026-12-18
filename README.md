<p align="center">
  <img src="docs/hop-banner.svg" alt="HOP Browser Showcase Banner" width="100%"/>
</p>

<p align="center">
  <img src="docs/hop-icon.svg" alt="HOP Browser Logo" width="100" height="100"/>
</p>

<h1 align="center">HOP Browser</h1>

<p align="center">
  <strong><code>type. hop. done.</code></strong><br/>
  A fast, terminal-speed privacy browser for <strong>Android 9–16</strong> — engineered with <strong>Kotlin &amp; Jetpack Compose</strong>,<br/>
  <strong>Chromium-grade TLS &amp; mixed-content hardening</strong>, built-in <strong>Tor + DoH Route</strong>, and <strong>command-line navigation</strong>.
</p>

<p align="center">
  <a href="https://github.com/krishkumarcodes/Hop/releases/latest">
    <img src="https://img.shields.io/badge/Channel-Latest%20%26%20Stable%20(v4.0.0)-E86A50?style=for-the-badge&labelColor=111113" alt="Latest & Stable v4.0.0"/>
  </a>
  <img src="https://img.shields.io/badge/Android-9.0%E2%80%9316%20(API%2028%E2%80%9336)-2B2B32?style=for-the-badge&labelColor=111113&logo=android&logoColor=F4F2ED" alt="Android 9.0–16"/>
  <img src="https://img.shields.io/badge/Package-com.showden.hop-2B2B32?style=for-the-badge&labelColor=111113&logo=kotlin&logoColor=E86A50" alt="Package com.showden.hop"/>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-2B2B32?style=for-the-badge&labelColor=111113" alt="MIT License"/>
  </a>
  <a href="https://github.com/krishkumarcodes">
    <img src="https://img.shields.io/badge/Developer-Showden-2B2B32?style=for-the-badge&labelColor=111113&logo=github&logoColor=F4F2ED" alt="Developer Showden"/>
  </a>
</p>

---

## Latest & Stable Release (`v4.0.0`)

<p align="center">
  <strong>Recommended for all Android 9–16 devices</strong> — hardened Chromium WebKit 1.15 security architecture, live X.509 certificate inspector, Aegis posture audit, Strict HTTPS-Only &amp; WebRTC leak protection, Tor + Snowflake/obfs4, and compact R8 packaging.
</p>

<p align="center">
  <a href="https://github.com/krishkumarcodes/Hop/releases/latest/download/HOP-v4.0.0-arm64-v8a.apk">
    <img src="docs/btn-download-arm64.svg" alt="Download HOP v4.0.0 64-bit arm64-v8a Latest & Stable APK" width="380"/>
  </a>
  &nbsp;&nbsp;
  <a href="https://github.com/krishkumarcodes/Hop/releases/latest/download/HOP-v4.0.0-universal.apk">
    <img src="docs/btn-download-universal.svg" alt="Download HOP v4.0.0 Universal Latest & Stable APK" width="380"/>
  </a>
</p>

<p align="center">
  <sub>
    Choose <strong><code>arm64-v8a</code></strong> for modern 64-bit Android phones (~26 MB), or <strong><code>Universal</code></strong> for 32-bit/x86 &amp; multi-ABI compatibility (~56 MB).<br/>
    Mirror files inside repo: <a href="APK/HOP-v4.0.0-arm64-v8a.apk"><code>APK/HOP-v4.0.0-arm64-v8a.apk</code></a> · <a href="APK/HOP-v4.0.0-universal.apk"><code>APK/HOP-v4.0.0-universal.apk</code></a>
  </sub>
</p>

### Archived Releases (Older Versions)

| Version | Status | Notes | Download |
| :--- | :--- | :--- | :--- |
| **`v4.0.0`** | **Latest & Stable** | Android 9–16, Chromium TLS/X.509 inspector, Aegis audit, Sec-GPC, BFCache, WebAuthn, `arm64-v8a` + `Universal` | [**Latest Release**](https://github.com/krishkumarcodes/Hop/releases/latest) |
| `v3.0.0` | `Archived` | Rebuilt logo, Hop List, Route (DoH & Tor), layered cosmetic AdBlock | [![v3.0.0-64](https://img.shields.io/badge/arm64-v3.0.0-2B2B32?style=flat&labelColor=18181B)](https://github.com/krishkumarcodes/Hop/releases/download/v3.0.0/HOP-v3.0.0-arm64-v8a.apk) [![v3.0.0-32](https://img.shields.io/badge/armv7-v3.0.0-2B2B32?style=flat&labelColor=18181B)](https://github.com/krishkumarcodes/Hop/releases/download/v3.0.0/HOP-v3.0.0-armeabi-v7a.apk) |
| `v2.0.0` | `Archived` | Theme Studio, TickerHost, Split View, Focus Mode, Tab Trail | [![v2.0.0](https://img.shields.io/badge/APK-v2.0.0%20Archived-2B2B32?style=flat&labelColor=18181B)](https://github.com/krishkumarcodes/Hop/releases/download/v2.0.0/HOP-v2.0.0.apk) |
| `v1.0.0` | `Archived` | Initial minimal CLI-inspired WebView browser release | [![v1.0.0](https://img.shields.io/badge/APK-v1.0.0%20Archived-2B2B32?style=flat&labelColor=18181B)](https://github.com/krishkumarcodes/Hop/releases/download/v1.0.0/HOP-v1.apk) |

---

## What's New in `v4.0.0` ("Aegis & Terminal")

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>&#128737; Chromium TLS, X.509 &amp; Mixed-Content Lock</h3>
      <p>Enforces <strong><code>MIXED_CONTENT_NEVER_ALLOW</code></strong>, OS-level <code>network_security_config</code> cleartext blocking (exempting only local proxy loopback), OkHttp <code>RESTRICTED_TLS</code>, <strong>Strict HTTPS-Only</strong> warning gates, and a live <strong>X.509 Certificate Inspector</strong> (Subject, Issuer, Valid To, SHA-256) inside the Shield sheet.</p>
    </td>
    <td width="50%" valign="top">
      <h3>&#9881; Privacy Headers, Anti-Fingerprint &amp; WebRTC</h3>
      <p>Sends <strong><code>Sec-GPC: 1</code></strong> Global Privacy Control, strips <strong><code>X-Requested-With</code></strong> app headers via WebKit 1.15 allow-lists, clamps hardware concurrency/battery fingerprinting, and blocks <strong>WebRTC IP leaks</strong> plus unsafe <code>intent://</code> jumps behind a confirmation prompt.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>&#9737; Aegis Security Posture &amp; Panic Shred</h3>
      <p>Live <strong><code>aegis // 0–100</code></strong> security score card on Start Page and Privacy Settings. Includes 1-tap <strong>Private Session Panic Shred</strong> (<code>:shred</code>), native <strong>Tab Audio Mute</strong> (<code>:mute</code>), <strong>Back-Forward Cache</strong>, and <strong>Passkeys / WebAuthn</strong>.</p>
    </td>
    <td width="50%" valign="top">
      <h3>&#9889; Crash Fixes &amp; Android 9–16 Compatibility</h3>
      <p>Eliminated DoH relay busy-wait thread spins, leaked popup WebViews, unsafe print/WebView engine crashes, and Hop List >10 tab indexing issues while adopting <strong>Android 16 (API 36)</strong> predictive back &amp; >=48dp touch accessibility.</p>
    </td>
  </tr>
</table>

---

## Core Highlights

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>&gt;_ Command-First Prompt &amp; Bangs</h3>
      <p>Navigate URLs, search engines, <strong>27 <code>:colon</code> commands</strong> (including <code>:security</code>, <code>:mute</code>, <code>:shred</code>), and <strong>12 <code>!bang</code> shortcuts</strong> from an adaptable top or bottom command bar. Swipe horizontally across the bar to switch tabs or switch into <strong>Focus Mode</strong> (<code>:focus</code>).</p>
    </td>
    <td width="50%" valign="top">
      <h3>&#8644; Hop List Gesture &amp; Split Tabs</h3>
      <p>Press, hold, and slide from the tab counter button to open the live <strong>Hop list</strong> centered on your active tab with thumbnail previews. Organize tabs in <strong>Tab Overview</strong> (<code>cards</code> | <code>list</code>), draggable <strong>Split View</strong> (<code>:split</code>), or hierarchical <strong>Tab Trail</strong> (<code>:trail</code>).</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>&#9737; HOP-Only Route (DoH &amp; Tor)</h3>
      <p>Routes <strong>only HOP WebView traffic</strong> via <code>androidx.webkit.ProxyController</code> without VPN permissions. Choose <strong>Direct</strong>, <strong>Secure DNS (DoH)</strong> (Cloudflare, Quad9, AdGuard), or bundled <strong>Tor</strong> (<code>tor-android</code> + <code>IPtProxy</code> <strong>Snowflake</strong> &amp; <strong>obfs4</strong>) with strict zero-fallback enforcement.</p>
    </td>
    <td width="50%" valign="top">
      <h3>&#9638; Start Page+, AdBlock &amp; Theme Engine</h3>
      <p>12 curated palettes, hex seed theme generator, square UI switches, Photo Picker wallpaper cropper, 6 vector hero modes, <strong>EasyList + cosmetic CSS</strong> blocking, <strong>Reader Mode + TTS</strong>, <strong>Userscripts</strong>, Biometric lock, and <strong>CameraX + ZXing QR</strong>.</p>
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
├── HopApplication.kt       # Hardened OkHttp TLS, Safe Browsing init, AdBlock & Route setup
├── MainActivity.kt         # Single-activity Compose host, Predictive Back, Intent & External Gate
├── browser/                # SecurityHardening (TLS/X.509/Intent), WebViewPool (BFCache/GPC/Mute)
├── data/
│   ├── backup/             # Netscape HTML & full JSON import/export
│   ├── db/                 # Room v3 schema, DAOs & migrations (MIGRATION_1_2, MIGRATION_2_3)
│   └── prefs/              # DataStore settings & Security/Route/Theme/UI enums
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
<summary><strong>Expand all 27 Colon Commands &amp; 12 Search Bangs</strong></summary>

<br/>

| Command | Action | Command | Action |
| :--- | :--- | :--- | :--- |
| `:new` | Open new tab | `:security` / `:sec` | Open Aegis TLS &amp; Security Audit |
| `:private` | Open private tab | `:mute` / `:m` | Mute or unmute active tab audio |
| `:shred` / `:panic` | Shred all private tabs &amp; data | `:route` / `:tor` / `:dns` | Open Route settings (Direct / DoH / Tor) |
| `:close` | Close active tab | `:studio` | Open Theme Customizer |
| `:tabs` | Open Tab Overview (`cards` / `list`) | `:theme <name>` | Switch between the 12 built-in themes |
| `:split` | Toggle Split View | `:stats` | Open `stats.today` &amp; top blocked domains |
| `:focus` | Toggle Focus Mode | `:qr` / `:scan` | Generate QR / Launch CameraX QR scanner |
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
./gradlew :app:testDebugUnitTest --tests "com.showden.hop.ExampleUnitTest"

# 3. Build 64-bit & Universal APKs (Android 9–16)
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
