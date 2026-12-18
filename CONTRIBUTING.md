# Contributing to HOP Browser

Thank you for your interest in contributing to **HOP Browser** (`com.showden.hop`).

## Development Setup

- **JDK:** Java 11+ (Java 17 recommended for AGP 9.x)
- **Android SDK:** Compile SDK 36, Min SDK 26
- **Architecture:** Clean MVVM with Jetpack Compose, Room (`v3`), DataStore Preferences, and Kotlin Coroutines/Flow

```bash
git clone https://github.com/krishkumarcodes/Hop.git
cd Hop
./gradlew :app:testDebugUnitTest --tests "com.showden.hop.HopUnitTest"
./gradlew :app:assembleDebug
```

## Project Conventions

1. **Privacy & Route Honesty:**
   - Route layers (`Direct`, `DoH`, `Tor`) apply exclusively to HOP's WebViews via `androidx.webkit.ProxyController`.
   - Never add silent fallback to `Direct` when `DoH` or `Tor` is selected.
   - Never introduce VPN claims, telemetry SDKs, or analytics trackers.
2. **UI & Design Language:**
   - Use shared primitives from `ui/components/HopUiComponents.kt` (`HopSheet`, `HopDialog`, `HopTopBar`, `HopChip`, `HopButton`, `HopSquareSwitch`).
   - Respect user-selected typography (`MONO`, `GROTESK`, `SERIF`) for UI copy and reserve monospace for URLs, counters, codes, and ASCII hero banners.
   - Preserve 48dp minimum touch targets and accessibility `contentDescription` labels.
3. **Pull Requests:**
   - Keep changes focused and modular.
   - Run `:app:testDebugUnitTest --tests "com.showden.hop.HopUnitTest"` and `:app:assembleDebug` before opening a PR.
   - Include a clear description of behavioral changes and screenshots for UI updates.

## Contact

- **Developer:** Showden ([@krishkumarcodes](https://github.com/krishkumarcodes))
- **Email:** `krishkumarcodes@gmail.com`
