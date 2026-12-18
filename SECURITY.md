# Security Policy

## Supported Versions

| Version | Channel | Supported |
| :--- | :--- | :--- |
| `v3.0.0` | **Latest & Stable** | Yes |
| `v2.0.0` | Archived | No |
| `v1.0.0` | Archived | No |

## Threat Model Highlights

- **HOP-Only Routing:** `RouteManager`, `SecureDnsProxyServer`, and `TorRouteController` isolate proxy configuration to HOP WebViews via `androidx.webkit.ProxyController` without requesting Android VPN permissions.
- **No Silent Fallback:** When `Secure DNS (DoH)` or `Tor` fails to start or loses its local proxy listener, WebViews do not silently revert to direct routing.
- **No Telemetry or Remote Crash Uploads:** All browsing history, bookmarks, speed dials, blocked domain statistics, and diagnostic logs remain strictly on-device.

## Reporting a Vulnerability

Please **do not** open a public GitHub issue for security-sensitive bugs (such as proxy bypasses, Tor/WebRTC leaks, WebView intent/URI validation flaws, or local data exposure).

Instead, email **Showden** directly at **[krishkumarcodes@gmail.com](mailto:krishkumarcodes@gmail.com)** with:

1. Affected app version (`v3.0.0`) and device Android version
2. Clear reproduction steps or proof-of-concept
3. Expected vs. actual security behavior

Reports are acknowledged promptly and patched in the next stable release.
