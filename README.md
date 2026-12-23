# OpenSophia

Passive RF awareness for Android. Uses the Wi-Fi and Bluetooth radios already in
your phone to show nearby networks and BLE devices in real time, classify them,
watch for specific signals, and export what you see. Local-only: no account, no
cloud, no extra hardware.

> A DIY alternative to paid passive-scanner apps. The engine is small; the value
> is the classification data and the watchlist curation — both are yours to extend.

## Build

1. Open the project in **Android Studio** (Ladybug or newer). Let it run a Gradle
   sync — it will download the wrapper and dependencies, and may offer to bump
   plugin versions (fine to accept).
2. Plug in an Android 8.0+ (API 26) device with USB debugging on. The emulator has
   no real radios, so scanning only does something useful on hardware.
3. Run the `app` configuration.

CLI alternative: `gradle wrapper` once (to generate `gradlew`), then
`./gradlew installDebug`.

## How it works

```
WifiScanner ─┐
             ├─► ScanCoordinator ─► Classifier ─► StateFlow<Observation> ─► Compose UI
BleScanner  ─┘                                           │
                                                         └─► WatchDao (Room) ─► alerts
```

- **scan/** — `WifiScanner` (broadcast + throttled `startScan`) and `BleScanner`
  (`BluetoothLeScanner` callback) exposed as coroutine `Flow`s. `ScanCoordinator`
  merges them into one de-duplicated, classified map keyed by `WIFI:<bssid>` /
  `BLE:<mac>`.
- **classify/** — vendor from BLE company id or MAC OUI; category from keyword
  rules over name + vendor. **This is the part worth growing.**
- **data/** — Room-backed watchlist + repository match logic.
- **export/** — CSV, JSON, and an "AI Debrief" plain-text dump (paste into any LLM —
  no API key needed).
- **ui/** — MVVM with a dark phosphor "tactical" Compose theme.

## Permission + platform reality

- **Location is mandatory.** Android requires `ACCESS_FINE_LOCATION` (and location
  services *on*) to return Wi-Fi scan results, and for BLE scanning below Android 12.
- **Wi-Fi scanning is throttled** to ~4 scans / 2 min for foreground apps since
  Android 9. The Wi-Fi list updates on a ~30s heartbeat; BLE is continuous.
- **MAC randomization** means many consumer devices (and Wi-Fi probe requests)
  rotate their address. Watchlist-by-MAC is reliable for fixed infrastructure
  (routers, cameras, fleet gear) and unreliable for phones/wearables. Randomized
  MACs are flagged `RND` in the UI and `randomized_mac` in exports.

## Where to plug in real data

| Seed file | Replace with |
| --- | --- |
| `app/src/main/assets/oui.csv` | drop in the full IEEE OUI registry (`standards-oui.ieee.org/oui/oui.csv`); parsed on first launch over the seed |
| `classify/CompanyIds.kt` | Bluetooth SIG assigned company identifiers |
| `classify/Classifier.kt` `KEYWORD_RULES` | your own curated equipment/vendor rules |

## Roadmap ideas

- Foreground service for background scanning (add `FOREGROUND_SERVICE_LOCATION`).
- Persist the observation log to Room (`ObservationDao` is already stubbed) for a
  historical timeline.
- RSSI-trend / proximity view; signal mapping tied to GPS tracks.
- Asset-based OUI loader + periodic refresh.

## Responsible use

OpenSophia observes wireless information your phone can already see. A vendor or
signal match is **context, not proof** of who owns a device or what it's for. It
doesn't read message contents or locate a transmitter. Scan where it's lawful
where you are, and don't use it to track individuals.
