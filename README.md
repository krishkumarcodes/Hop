<p align="center">
  <img src="docs/hop-banner.svg" alt="HOP Browser — Aegis & Terminal Showcase Banner" width="100%"/>
</p>

<p align="center">
  <img src="docs/hop-icon.svg" alt="HOP Browser Logo" width="96" height="96"/>
</p>

<h1 align="center">HOP Browser</h1>

<p align="center">
  <strong><code>type. hop. done.</code></strong><br/>
  A fast, terminal-speed privacy browser for <strong>Android 9–16</strong> — designed in <strong>Kotlin &amp; Jetpack Compose</strong><br/>
  with <strong>Chromium-grade TLS &amp; X.509 inspection</strong>, <strong>Aegis posture auditing</strong>, built-in <strong>Tor + DoH Route</strong>, and <strong>command-first navigation</strong>.
</p>

<p align="center">
  <a href="https://github.com/krishkumarcodes/Hop/releases/latest">
    <img src="https://img.shields.io/badge/Channel-Latest%20%26%20Stable%20(v4.0.0)-E86A50?style=for-the-badge&labelColor=111113" alt="Latest & Stable v4.0.0"/>
  </a>
  <img src="https://img.shields.io/badge/Android-9.0%E2%80%9316%20(API%2028%E2%80%9336)-222226?style=for-the-badge&labelColor=111113&logo=android&logoColor=F4F2ED" alt="Android 9.0–16"/>
  <img src="https://img.shields.io/badge/Package-com.showden.hop-222226?style=for-the-badge&labelColor=111113&logo=kotlin&logoColor=E86A50" alt="Package com.showden.hop"/>
  <a href="https://github.com/krishkumarcodes/Hop/stargazers">
    <img src="https://img.shields.io/github/stars/krishkumarcodes/Hop?style=for-the-badge&label=Stars&color=D99B4E&labelColor=111113&logo=github&logoColor=F4F2ED" alt="GitHub Stars"/>
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-222226?style=for-the-badge&labelColor=111113" alt="MIT License"/>
  </a>
</p>

<p align="center">
  <code>
    <a href="#-latest--stable-release-v400">download</a> ·
    <a href="#-ui--theme-system">ui &amp; themes</a> ·
    <a href="#-aegis-security--chromium-tls">security &amp; ssl</a> ·
    <a href="#-hop-only-route-doh--tor">route</a> ·
    <a href="#-architecture--package-layout">architecture</a> ·
    <a href="#-commands--search-bangs">commands</a> ·
    <a href="#-enjoying-hop-support-the-project">★ star</a>
  </code>
</p>

---

## `>` Latest & Stable Release (`v4.0.0` · Aegis & Terminal)

<p align="center">
  <strong>Recommended for all Android 9 through Android 16 devices</strong> — featuring Chromium WebKit 1.15 hardening, live X.509 certificate &amp; SHA-256 inspector, <code>aegis // 0–100</code> posture audit, Strict HTTPS-Only &amp; WebRTC leak protection, bundled Tor + Snowflake/obfs4, and compact R8 packaging.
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
    <strong>Which APK should I install?</strong> Pick <code>arm64-v8a</code> (~26 MB) for virtually all modern 64-bit Android phones, or <code>Universal</code> (~56 MB) for 32-bit, x86, or mixed-ABI devices.<br/>
    In-repo mirrors: <a href="APK/HOP-v4.0.0-arm64-v8a.apk"><code>APK/HOP-v4.0.0-arm64-v8a.apk</code></a> · <a href="APK/HOP-v4.0.0-universal.apk"><code>APK/HOP-v4.0.0-universal.apk</code></a>
  </sub>
</p>

<details>
<summary><strong>Archived Releases (Older Versions)</strong></summary>

<br/>

| Version | Status | Summary | Download |
| :--- | :--- | :--- | :--- |
| **`v4.0.0`** | **Latest & Stable** | Android 9–16, Chromium TLS/X.509 inspector, Aegis audit, Sec-GPC, BFCache, WebAuthn, `arm64-v8a` + `Universal` | [**Latest Release**](https://github.com/krishkumarcodes/Hop/releases/latest) |
| `v3.0.0` | `Archived` | Rebuilt logo, Hop List, Route (DoH & Tor), layered cosmetic AdBlock | [![v3.0.0-64](https://img.shields.io/badge/arm64-v3.0.0-222226?style=flat&labelColor=111113)](https://github.com/krishkumarcodes/Hop/releases/download/v3.0.0/HOP-v3.0.0-arm64-v8a.apk) [![v3.0.0-32](https://img.shields.io/badge/armv7-v3.0.0-222226?style=flat&labelColor=111113)](https://github.com/krishkumarcodes/Hop/releases/download/v3.0.0/HOP-v3.0.0-armeabi-v7a.apk) |
| `v2.0.0` | `Archived` | Theme Studio, TickerHost, Split View, Focus Mode, Tab Trail | [![v2.0.0](https://img.shields.io/badge/APK-v2.0.0%20Archived-222226?style=flat&labelColor=111113)](https://github.com/krishkumarcodes/Hop/releases/download/v2.0.0/HOP-v2.0.0.apk) |
| `v1.0.0` | `Archived` | Initial minimal CLI-inspired WebView browser release | [![v1.0.0](https://img.shields.io/badge/APK-v1.0.0%20Archived-222226?style=flat&labelColor=111113)](https://github.com/krishkumarcodes/Hop/releases/download/v1.0.0/HOP-v1.apk) |

</details>

---

## `>` UI & Theme System

<p align="center">
  <img src="docs/hop-ui-showcase.svg" alt="HOP Browser UI & 12-Theme Terminal System" width="100%"/>
</p>

HOP trades bloated chrome for a **warm obsidian terminal interface** (`#111113` canvas · `#18181B` cards · `#2A2A2F` hairline dividers · `#E86A50` terracotta coral accent · **zero neon, zero filler**):

<table>
  <tr>
    <td width="50%" valign="top">
      <h3><code>&gt;_</code> Terminal Surfaces &amp; Ergonomics</h3>
      <ul>
        <li><strong>Command-First Bar:</strong> Dock at top or bottom, swipe horizontally to switch tabs, or hold the tab counter to glide through the live <strong>Hop List</strong>.</li>
        <li><strong>Focused Layouts:</strong> Draggable <strong>Split View</strong> (<code>:split</code>), distraction-free <strong>Focus Mode</strong> (<code>:focus</code>), hierarchical <strong>Tab Trail</strong> (<code>:trail</code>), and <code>48dp+</code> touch ergonomics.</li>
        <li><strong>Live Telemetry Cards:</strong> Inline <code>aegis // 0–100</code> posture gauge, <code>stats.today</code> tracker counter, and contour vector hero banners.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3><code>&#9638;</code> Theme Studio &amp; 12 Curated Palettes</h3>
      <ul>
        <li><strong>12 Distinct Palettes:</strong> Switch instantly with <code>:theme &lt;name&gt;</code> between <code>ink</code>, <code>paper</code>, <code>amoled</code>, <code>amber</code>, <code>rose</code>, <code>navy</code>, <code>mono</code>, <code>nord</code>, <code>sepia</code>, <code>plum</code>, <code>cobalt</code>, and <code>oxide</code>.</li>
        <li><strong>Custom Hex Seed Engine:</strong> Generates WCAG-checked dark or light terminal palettes from any seed hex or Android Photo Picker wallpaper crop.</li>
        <li><strong>Tunable Geometry:</strong> Adjust corner radius (<code>0dp–8dp</code>), density (<code>compact</code> | <code>cozy</code> | <code>relaxed</code>), fonts, and per-site accent tinting.</li>
      </ul>
    </td>
  </tr>
</table>

---

## `>` Aegis Security & Chromium TLS

HOP `v4.0.0` layers Chromium WebKit hardening, strict OS network policies, and transparent certificate inspection into a single auditable posture:

| Security Layer | Mechanism in HOP `v4.0.0` | Protection Provided |
| :--- | :--- | :--- |
| **Transport & TLS Lock** | `MIXED_CONTENT_NEVER_ALLOW` + `network_security_config.xml` + `OkHttp RESTRICTED_TLS` | Blocks insecure HTTP subresources on HTTPS pages and OS cleartext leaks (loopback proxy only). |
| **Strict HTTPS-Only Gate** | Pre-navigation scheme upgrader + per-host `Proceed Once` override | Intercepts plaintext HTTP navigations with a clear warning gate before packets leave the device. |
| **X.509 Cert Inspector** | Live `SslCertificate` chain reader inside `SiteShieldDialog` | Displays Subject CN, Issuer, Validity window, and verified **SHA-256 fingerprint** in-sheet. |
| **Privacy & Header Strip** | `Sec-GPC: 1` + WebKit `1.15` `REQUESTED_WITH_HEADER_ALLOW_LIST` | Advertises Global Privacy Control and strips `X-Requested-With` app identity from third-party hosts. |
| **Fingerprint & WebRTC** | Hardware concurrency / battery clamp + WebRTC IP leak guard | Reduces browser entropy and prevents local/VPN IP discovery through WebRTC ICE candidates. |
| **External Intent Sandbox** | Scheme allowlist (`http/https/about/hop`) + `ExternalAppConfirmDialog` | Prevents silent `intent://` or deep-link hijacking without explicit user confirmation. |
| **Private Panic & Audit** | 1-tap `:shred` + `aegis // 0–100` posture card + `allowBackup="false"` | Wipes private tabs/storage/cache immediately, blocks ADB/cloud backups, and audits hardening live. |

---

## `>` HOP-Only Route (`DoH` & `Tor`) & AdBlock

- **App-Scoped Routing (No VPN Permission Required):** Uses `androidx.webkit.ProxyController` so only HOP WebView traffic enters your chosen privacy route while other device apps stay untouched.
- **Route Modes:** Switch anytime via `:route` between **Direct**, **Secure DNS over HTTPS** (Cloudflare, Quad9, AdGuard), and bundled **Tor** (`tor-android` + `IPtProxy` **Snowflake** & **obfs4** bridges) with strict zero-fallback enforcement.
- **Off-Main-Thread AdBlock:** Layered **EasyList + EasyPrivacy** network blocking paired with cosmetic CSS element hiding, allowlists, **Reader Mode + TTS**, **Tab Audio Mute** (`:mute`), **Back-Forward Cache**, **Passkeys / WebAuthn**, **Userscripts**, **Biometric Lock**, and **CameraX + ZXing QR**.

---

## `>` Architecture & Package Layout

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

## `>` Commands & Search Bangs

<details>
<summary><strong>Expand all 27 Colon Commands &amp; 12 Search Bangs</strong></summary>

<br/>

| Command | Action | Command | Action |
| :--- | :--- | :--- | :--- |
| `:new` | Open new tab | `:security` / `:sec` | Open Aegis TLS &amp; Security Audit |
| `:private` | Open private tab | `:mute` / `:m` | Mute or unmute active tab audio |
| `:shred` / `:panic` | Shred all private tabs &amp; data | `:route` / `:tor` / `:dns` | Open Route settings (Direct / DoH / Tor) |
| `:close` | Close active tab | `:studio` | Open Theme Studio |
| `:tabs` | Open Tab Overview (`cards` / `list`) | `:theme <name>` | Switch between the 12 built-in themes |
| `:split` | Toggle Split View | `:stats` | Open `stats.today` &amp; top blocked domains |
| `:focus` | Toggle Focus Mode | `:qr` / `:scan` | Generate QR / Launch CameraX QR scanner |
| `:trail` | View tab parent-child tree | `:find <text>` | Find text inside current page |
| `:hist` / `:bm` / `:dl` | History / Bookmarks / Downloads | `:read` / `:desk` / `:dark` | Reader Mode / Desktop UA / Force Dark |
| `:clear` | Clear selected browsing data | `:share` / `:pdf` / `:help` | Share URL / Export PDF / Command Help |

**Built-in Bangs:** `!g` Google · `!d` DuckDuckGo · `!b` Brave · `!s` Startpage · `!q` Qwant · `!e` Ecosia · `!m` Mojeek · `!ma` Marginalia · `!w` Wikipedia · `!wiki` Wiktionary · `!yt` YouTube · `!gh` GitHub

</details>

---

## `>` Building from Source

```bash
# 1. Clone the repository
git clone https://github.com/krishkumarcodes/Hop.git
cd Hop

# 2. Run pure-JVM unit tests (verified on Android 9–16 toolchain)
./gradlew :app:testDebugUnitTest --tests "com.showden.hop.HopUnitTest"

# 3. Build 64-bit & Universal APKs (app/build/outputs/apk/debug/)
./gradlew :app:assembleDebug
```

- Release history & verification log: [`APK/CHANGELOG.md`](APK/CHANGELOG.md)
- Contributing guidelines: [`CONTRIBUTING.md`](CONTRIBUTING.md)
- Security disclosure policy: [`SECURITY.md`](SECURITY.md)

---

## `>` Enjoying HOP? Support the Project

> **If HOP keeps your browsing fast, private, and distraction-free — or sparked an idea for your own setup — consider giving this repository a Star (`★`)!**
>
> Every star helps independent Android & privacy enthusiasts discover open-source tools, encourages ongoing security & Chromium-hardening releases, and lets others know the project is worth trying.

<p align="center">
  <a href="https://github.com/krishkumarcodes/Hop/stargazers">
    <img src="docs/btn-star-repo.svg" alt="Star HOP Browser on GitHub" width="440"/>
  </a>
</p>

<p align="center">
  <sub>
    Have a feature idea, UI polish suggestion, or bug report? <a href="https://github.com/krishkumarcodes/Hop/issues"><strong>Open an issue</strong></a> or check <a href="CONTRIBUTING.md"><strong>CONTRIBUTING.md</strong></a> to ship a pull request.
  </sub>
</p>

---

## `>` Developer & License

Concept, UI design, and architecture by **Showden** ([@krishkumarcodes](https://github.com/krishkumarcodes)) · [`krishkumarcodes@gmail.com`](mailto:krishkumarcodes@gmail.com)  
Released under the [**MIT License**](LICENSE).

<p align="center">
  <img src="docs/hop-footer.svg" alt="HOP Browser Footer" width="100%"/>
</p>
