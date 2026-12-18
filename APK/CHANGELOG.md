# HOP Browser Changelog

## [4.0.0] - 2026-12-18 (Latest & Stable)

### Added, Hardened & Fixed
- **Chromium-Parity Security, SSL & Transport Architecture (`SecurityHardening`, `WebViewPool`, `network_security_config.xml`):**
  - Enforced `MIXED_CONTENT_NEVER_ALLOW` by default, strict `network_security_config.xml` blocking cleartext traffic except local `127.0.0.1` / `localhost` DoH/Tor proxies, `android:allowBackup="false"`, and `ConnectionSpec.RESTRICTED_TLS` + `MODERN_TLS` on OkHttp clients.
  - Added **Strict HTTPS-Only Gate** (`strict_https_only`) with per-host `proceed once over http` interstitial warnings (`HttpsOnlyWarning`).
  - Added live **X.509 TLS Certificate Inspector** (`SslCertDetails`: Subject CN, Issuer Org, Valid Till, SHA-256 fingerprint) inside `SiteShieldDialog`.
  - Upgraded to `androidx.webkit:webkit:1.15.0` enabling **Back-Forward Cache (`BACK_FORWARD_CACHE`)**, **Passkeys / WebAuthn (`WEB_AUTHENTICATION`)**, **`X-Requested-With` header stripping (`REQUESTED_WITH_HEADER_ALLOW_LIST`)**, **Tab Audio Muting (`MUTE_AUDIO`)**, and startup **Safe Browsing** pre-initialization.
  - Added **`Sec-GPC: 1` (Global Privacy Control)** headers & JS property, **Anti-Fingerprint Hardware Clamp** (blocking `navigator.getBattery()` and clamping `hardwareConcurrency`/`deviceMemory`), and configurable **WebRTC IP Leak Blocker**.
  - Added zero-trust `intent://` and incoming `ACTION_VIEW` URI sanitization (`SecurityHardening.sanitizeExternalIntent`) paired with `ExternalAppConfirmDialog` before leaving the browser sandbox.
- **UI Upgrade, Aegis Posture Audit & New Commands:**
  - Added **Live Aegis Security & Route Posture Card** (`0–100` score + `FORTRESS` / `HARDENED` / `STANDARD` grade) on `StartPage` and an interactive **Security Audit Header** in Privacy Settings with 9 new security toggles.
  - Added **1-Tap Private Session Panic Shred** (`:shred` / `:panic`, Menu sheet danger action, Tab Overview chip), **Tab Audio Mute** (`:mute` / `:m`, BottomBar mute indicator, Menu tile, Tab Overview badge), and `:security` / `:sec` / `:ssl` quick jump.
- **Stability, Crash Fixes & Accessibility Compliance:**
  - Eliminated busy-wait `Thread.sleep(25)` CPU spin in `SecureDnsProxyServer` using structured suspend bidirectional socket relays with guaranteed socket cleanup and port validation (`1..65535`).
  - Replaced `RouteManager` transient executor scope with `ContextCompat.getMainExecutor`, fixed popup `tempWebView` leaks with timeout cleanup in `WebViewPool`, guarded `PrintManager` & missing system WebView providers (`WebViewUnavailable`), fixed `BottomBar` Hop List windowing beyond 10 tabs, fixed Reader Mode composition side-effect cleanup, and enforced `>= 48.dp` interactive touch targets across controls.
- **Android 9 to Android 16 Platform Support & Packaging:**
  - Updated `minSdk = 28` (Android 9.0 Pie), `targetSdk = 36`, `compileSdk = 36.1` (Android 16), `android:enableOnBackInvokedCallback="true"`, `versionCode = 5`, `versionName = "4.0.0"`.
  - Built **64-bit (`HOP-v4.0.0-arm64-v8a.apk`)** and **Universal (`HOP-v4.0.0-universal.apk`)** APKs.

---

## [3.0.0] - 2026-12-13 (Archived)

### Added, Redesigned & Fixed
- **Rebuilt Brand Logo Everywhere (`ic_launcher`, `HopLogoMark`, `docs/`):**
  - Designed a bold geometric **H-hop monogram** (`#F4F2ED` pillars bridged by a leaping `#E86A50` diagonal ribbon & apex block) across adaptive launcher foreground/background/monochrome vectors, circular & square density mipmap PNGs, in-app `HopLogoMark`, and README brand assets.
- **Unified Design Language & Shared Primitives (`HopUiComponents`):**
  - Standardized sheets (`HopSheet`), dialogs (`HopDialog`), top bars (`HopTopBar`), text fields (`HopTextField`), chips (`HopChip`), buttons (`HopButton`), checkboxes (`HopSquareCheckbox`), and square toggle switches (`HopSquareSwitch`, replacing all pill switches across Settings, Theme Studio, AdBlock, Privacy, and Userscripts).
  - Respected user typography selection (`MONO` / `GROTESK` / `SERIF`) for UI copy while reserving monospace strictly for addresses, counters, tags, code, and ASCII hero banners.
  - Added single subtle `"exit focus"` handle inside Focus Mode and `BackHandler` support to exit cleanly.
- **Tab Rail & Sessions Removed + New `Hop list`:**
  - Removed the persistent Tab Rail (`TabRail`, `TabRailLayoutEngine`), `Sessions` workspace snapshots (`SessionsSheet`, `SessionEntity`, `SessionDao`, `:sessions`), and horizontal tab-bar chrome in favor of a cleaner command bar.
  - Added press-hold-and-drag **Hop list** directly from the bottom/top command bar's tab counter button, displaying open tabs with live thumbnail previews (`StartPageMiniPreview` or captured WebView thumbnail) that select on release.
  - Added horizontal slide transitions when switching between tabs.
- **Redesigned `StartPage`, `SpeedDialSheet`, `TabOverviewScreen` & `MenuSheet`:**
  - Rebuilt `StartPage` with optional Photo Picker wallpaper + interactive `WallpaperCropDialog` (zoom/drag crop + adjustable blur + dim scrim, saved to app files dir), user-named greetings, 6 vector/ASCII hero modes (`sunset`, `starfield`, `rain`, `mountains`, `orbit`, `off`) with static power-saver fallback, and toggleable/reorderable blocks (`search`, `speed dial`, `recent tabs`, `history`, `notes`, `stats.today`).
  - Rebuilt `SpeedDialSheet` with folder assignment, icon choices (auto favicon, glyph, letter, or custom uploaded image), and background/icon color swatches, supporting `icons`, `list`, and `tiles` layouts plus drag/arrow reordering.
  - Simplified `TabOverviewScreen` to `cards` and `list` modes (`ps` migrated cleanly to `list`) with search, filter chips (`all`, `pinned`, `private`, `grouped`), swipe-to-close with undo ticker, multi-select batch actions, and recently closed tabs drawer.
  - Reorganized `MenuSheet` cleanly into Page & Tools, Library & Privacy, and App & Customize sections with inline Route status card and open-tab counter badge.
- **QR Code Sharing & CameraX Scanner (`QrScreens`):**
  - Implemented ZXing QR code generation (`:qr`) and CameraX + ZXing QR code scanning (`:scan`) with camera runtime permission handling.
- **HOP-Only Route Layer (`Direct` / `Secure DNS DoH` / `Tor`):**
  - Added `RouteManager`, `SecureDnsProxyServer` (local HTTP `CONNECT`/forward proxy backed by `okhttp-dnsoverhttps` supporting `Cloudflare`, `Quad9`, and `AdGuard`), and `TorRouteController` (`tor-android` 0.4.8.16 + `IPtProxy` 5.10.0 bridges: `none`, `snowflake`, `obfs4`) applied exclusively to HOP WebViews via `androidx.webkit.ProxyController`.
  - Enforced strict route honesty: never calls `ProxyConfig.addDirect()`, never silently falls back to Direct on proxy failure, blocks WebRTC under Tor, and verifies route exit/bootstrap before reporting connected. Added `:route` / `:tor` / `:dns` commands, live route badge in the command bar, `New Tor Identity` (`SIGNAL NEWNYM`), and clear error recovery (`retry` / `switch to direct`).
- **Layered Network & Cosmetic AdBlock + Diagnostics (`AdBlockEngine`, `DiagnosticsAndLicensesScreen`):**
  - Extended `AdBlockMatcher` with `##` global/domain cosmetic CSS hiding rules and `#@#` cosmetic exceptions injected on page start alongside EasyList/EasyPrivacy network interception, persisted `blocked_domains` telemetry (Room `v3` via `MIGRATION_2_3`), per-tab blocked request counts, top blocked domains in `StatsDetailScreen`, and a broken-page diagnostic log (`SiteShieldDialog` -> `report broken page` & `Diagnostics` screen).
- **Packaging (`arm64-v8a` & `armeabi-v7a` Split APKs):**
  - Updated `versionCode` to `4` and `versionName` to `"3.0.0"`, configured ABI splits (`HOP-v3.0.0-arm64-v8a.apk` ~18.6 MB and `HOP-v3.0.0-armeabi-v7a.apk` ~19.2 MB) with compressed JNI packaging and R8 optimization while archiving `HOP-v1.apk` and `HOP-v2.0.0.apk`.

### Verification & Test Status
- **Build & Compilation:**
  - `compile_applet` (Kotlin/Compose debug build): **Passed**
  - `./gradlew :app:assembleDebug`: **Passed** (`HOP-v3.0.0-arm64-v8a.apk` & `HOP-v3.0.0-armeabi-v7a.apk` packaged in `/APK/`)
- **Automated Tests & Static Audits:**
  - `./gradlew :app:testDebugUnitTest --tests "com.showden.hop.HopUnitTest"`: **Passed (8/8)** — verifies 12 search bangs, v3 colon commands (including `:route`, `:tor`, `:dns`, `:scan`, and removed `:sessions` fallback), breadcrumb/host parsing, `AdBlockMatcher` network + cosmetic `##`/`#@#` rules & allowlists, Route/UI preference enums, userscript matching, Netscape HTML bookmark round-trip, and 12 curated themes + contrast-enforced generator.
  - Static grep audit confirmed zero `android.widget.Toast` usages, zero `Switch(` pill components, zero removed Sessions/TabRail symbols in `app/src/main`, and zero disallowed VPN strings.
  - `./gradlew :app:testDebugUnitTest` (full suite including `ExampleRobolectricTest`): not run in this container because Robolectric requires online Android SDK 36 artifact download from Maven Central.
- **Runtime / Device Verification:**
  - Interactive Compose UI flows, CameraX QR scanning, Photo Picker wallpaper cropping, WebView rendering, live DoH/Tor/Snowflake/obfs4 bootstrap, and on-device installation were **not executed** because no Android emulator or ADB connection is available in this environment.

---

## [2.0.0] - 2026-12-12 (Archived)

### Added & Changed
- **Unified Terminal Design System & Themes (`Theme Studio`):**
  - Expanded built-in theme palette to 12 curated themes (`Ink`, `Paper`, `AMOLED`, `Amber Ash`, `Rose Clay`, `Deep Navy`, `Mono Grey`, `Nord Frost`, `Sepia Desk`, `Plum Night`, `Cobalt`, `Oxide Red`) with strict hairline contrast and zero neon/green accents.
  - Added full custom theme generation from any hex seed (`generateFullThemeFromSeed`), wallpaper color extraction (`extractWallpaperSeedHex`), custom theme CRUD (save, rename, delete, JSON export/import), and live interactive preview card inside `ThemeStudioScreen`.
  - Added configurable corner radius (`0–8dp`), UI density (`compact`/`cozy`/`comfortable`), typography (`MONO`/`GROTESK`/`SERIF`) & font size, icon stroke scaling, bar position (`top`/`bottom`), rail thickness, ticker edge (`top`/`bottom`), animation speed (respecting system `ANIMATOR_DURATION_SCALE == 0f`), and optional site `<meta name="theme-color">` accent tinting.
- **Ticker System (Zero Android `Toast`s):**
  - Replaced all Android `Toast` notifications across the app with a queued, non-stacking `TickerHost` featuring hairline countdown indicators, swipe-to-dismiss, and undo/action buttons.
- **Tab Rail (`TabRail` & `TabRailLayoutEngine`):**
  - Adaptive compact tab rail supporting 1–60+ tabs with smooth scrub preview + haptic ticks, flick-up-to-close with undo, long-press context menu, double-tap actions, group gaps/labels, dashed private tabs, and `index/total` counter.
- **Command Bar, Breadcrumbs & Focus Mode:**
  - Added top/bottom `BottomBar` placement, morphing scrolled pill, tappable URL path breadcrumbs (`parseBreadcrumbs`), long-press URL actions, customizable swipe gestures, and an above-IME quick-key row in `CommandOverlay`.
  - Added `Focus Mode` (`:focus`), vertical tree `Tab Trail` (`:trail`), customizable/reorderable `QuickActionsSheet`, `LinkPeekSheet`, and `MiniDock` (downloads, shared `TextToSpeech` playback controls, split view controls).
  - Added stacked `Split View` (`:split`) with a draggable pane divider and support for two concurrent WebViews.
- **Start Page+, Tab Overview, Sessions & Real Stats:**
  - Upgraded `StartPage` with Photo Picker wallpaper support + adjustable dim scrim, configurable greeting modes, inline block reordering persisted to preferences, and clickable `stats.today`.
  - Upgraded `TabOverviewScreen` with 3 view modes (`stack | grid | ps`), multi-select batch actions (`pin`, `group`, `close`), collapsible recently closed tabs drawer, and `Sessions` workspace snapshots (`:sessions` save/replace/append/delete).
  - Added Room v2 schema (`MIGRATION_1_2`) tracking `sessions`, `custom_themes`, and real measured `daily_stats` (`trackersBlocked`, `pagesLoaded`, `activeSeconds`, plus clearly labeled `(est.)` saved data estimate) surfaced in `StatsDetailScreen` (`:stats`).
  - Added non-blocking `<550ms` `BootLineOverlay` (`hop_`), skippable 4-step `GestureTutorialOverlay` (replayable in Settings), and searchable `[section]` `SettingsScreen`.
- **Versioning & Packaging:**
  - Updated `versionCode` to `2` and `versionName` to `"2.0.0"` using the existing `debugConfig` signing key so `HOP-v2.0.0.apk` installs as an in-place update over `HOP-v1.apk`.

### Verification & Test Status
- **Build & Compilation:**
  - `compile_applet` (Kotlin/Compose debug build): **Passed**
  - `./gradlew :app:assembleDebug`: **Passed** (`HOP-v2.0.0.apk` copied from `app/build/outputs/apk/debug/app-debug.apk`, `HOP-v1.apk` left untouched)
  - `./gradlew :app:minifyReleaseWithR8`: **Passed** (R8 shrinking/compilation succeeded)
- **Automated Tests:**
  - `./gradlew :app:testDebugUnitTest --tests "com.showden.hop.HopUnitTest"`: **Passed (7/7)** — verifies 12 search bangs, v1+v2 colon commands, breadcrumb parsing, userscript matching, Netscape HTML bookmark round-trip, 12 curated themes + contrast-enforced custom theme generator, and `TabRailLayoutEngine` across 1/5/30/60 tabs.
  - `./gradlew :app:testDebugUnitTest` (full suite including `ExampleRobolectricTest`): `ExampleRobolectricTest` could not run offline in this build container because Robolectric attempted to download the Android SDK 36 artifact from Maven Central (`MavenArtifactFetcher` `IOException`).
- **Toast Audit:**
  - Verified zero `Toast` usages remain in `app/src/main`.
- **Runtime / Device Verification:**
  - Interactive UI flows, WebView rendering, Photo Picker, split-screen touch gestures, and on-device update installation over `HOP-v1.apk` were **not executed** in this environment because no Android emulator or ADB connection is available.

---

## [1.0.0] (Archived)

- Initial HOP (`hop_`) minimal CLI-style System WebView browser release preserved at `/APK/HOP-v1.apk`.
