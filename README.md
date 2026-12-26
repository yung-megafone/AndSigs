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
- **ui/** — MVVM with a dark phosphor "tactical" Compose theme. The **Scope** list sorts by recency / strongest / weakest; the **Graph** tab samples one signal's RSSI over time (baseline over the last 10s or whole trace), with CSV export, for attenuation testing.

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

## Release builds (signed APK in CI)

`.github/workflows/release.yml` builds `assembleRelease` on any `v*` tag (or manual
run) and uploads the APK; tagged builds also attach it to a GitHub Release. Without
signing secrets it falls back to the debug key, so it still produces an installable
APK. To sign with your own key:

```bash
# 1. Generate a keystore (keep it + the passwords private; never commit them)
keytool -genkeypair -v -keystore release.jks -alias opensophia \
  -keyalg RSA -keysize 2048 -validity 10000

# 2. Base64-encode it (Linux: -w0; macOS: `base64 release.jks`)
base64 -w0 release.jks > release.jks.b64

# 3. Add the four secrets to the repo
gh secret set RELEASE_KEYSTORE_BASE64 -R yung-megafone/OpenSophia < release.jks.b64
gh secret set RELEASE_STORE_PASSWORD  -R yung-megafone/OpenSophia
gh secret set RELEASE_KEY_ALIAS       -R yung-megafone/OpenSophia   # e.g. opensophia
gh secret set RELEASE_KEY_PASSWORD    -R yung-megafone/OpenSophia
```

Then push a tag (`git tag v0.1.0 && git push origin v0.1.0`) to cut a signed release.

## Measuring attenuation (enclosure testing)

The **Graph** tab turns the phone into a crude dB meter for one signal:

1. Start scanning and pick your target from the dropdown — a specific signal (e.g. your
   router), or **Strongest signal (auto)** to follow whatever is loudest right now.
2. With it in the open, tap **Set baseline** — it captures the mean of the current trace.
3. Put the transmitter in the enclosure (or the phone, depending on your setup) and
   wait for the reading to settle. The banner shows `baseline → now = N dB attenuation`.

A microwave oven cavity is a ~2.4 GHz Faraday cage, so expect a large drop on Wi-Fi/BLE.
Remember Wi-Fi RSSI is OS-throttled to ~every 30s — read the settled value, not the first
sample. Readings are relative (phone-antenna dependent), fine for before/after comparison,
not calibrated field strength.

## Responsible use

OpenSophia observes wireless information your phone can already see. A vendor or
signal match is **context, not proof** of who owns a device or what it's for. It
doesn't read message contents or locate a transmitter. Scan where it's lawful
where you are, and don't use it to track individuals.
