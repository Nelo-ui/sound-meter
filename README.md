# Sound Meter

Plug-and-play Android noise meter (dB SPL). Install, grant microphone permission, measure.

## Build

```bash
gradle assembleDebug        # installable APK: app/build/outputs/apk/debug/
gradle assembleRelease      # unsigned release APK
```

Requirements: JDK 17, Android SDK 34 (`local.properties` or `ANDROID_HOME`).

Push to GitHub and the included workflow (`.github/workflows/build.yml`) produces debug + release APKs as downloadable artifacts on every push.

## Architecture

| Component | Responsibility |
|---|---|
| `MainActivity` | Lifecycle-bound `AudioRecord` loop, RMS → dB conversion, min/avg/max stats |
| `EmaFilter` | Exponential moving average smoothing of raw dB samples |
| `NoiseBarView` | Custom view rendering green/yellow/red level zones with a needle |

## Calibration

`0 dBFS` maps to ~100 dB SPL (`CALIBRATION_OFFSET` in `MainActivity.kt`). Phone microphones are uncalibrated; adjust the constant against a physical SPL meter for accuracy.

## Requirements

- minSdk 26 / targetSdk 34
- `RECORD_AUDIO` requested at runtime on first launch
