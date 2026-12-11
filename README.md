# Sound Meter

Professional plug-and-play Android noise meter (dB SPL, IEC 61672 A-weighting). Install, grant microphone permission, measure.

**Latest installable APK:** `dist/app-debug.apk` — direct link: `https://github.com/Nelo-ui/sound-meter/raw/main/dist/app-debug.apk`

## Features

- Z-weighted and **A-weighted** SPL (FFT + IEC 61672 curve), 1/1-octave spectrum (31 Hz – 16 kHz)
- **Fast/Slow** time weighting (125 ms / 1 s) and **Leq** (energetic equivalent level)
- Calibration offset ±20 dB persisted across sessions
- **Foreground service** for background measurement with live notification
- **Session history** (Room) with CSV export
- Unit tests for the DSP core; CI runs build + tests + lint on every push
- Signed release APK + GitHub Release on every `v*` tag

## Build

```bash
gradle assembleDebug assembleRelease testDebugUnitTest lintDebug
```

Requirements: JDK 17, Android SDK 34. CI generates a per-build signing keystore for the release APK.

## Architecture

| Component | Responsibility |
|---|---|
| `Fft` / `AWeighting` / `SignalProcessor` / `Acoustics` | Pure, unit-tested DSP core: FFT, IEC weighting, octave bands, Leq, time weighting |
| `MeterEngine` | Reference-counted singleton audio loop (44.1 kHz, 2048-sample frames) shared by UI and service |
| `MeterService` | Foreground service (microphone type) for background measurement + live notification |
| `MainActivity` / `SpectrumView` / `NoiseBarView` | Dark Material 3 UI: SPL, spectrum, controls, calibration |
| `HistoryActivity` + `data/` | Room persistence and CSV export |

## Calibration

`0 dBFS` maps to ~100 dB SPL (`CAL_BASE_DB` in `SignalProcessor.kt`). Phone microphones are uncalibrated; use the in-app calibration slider against a physical SPL meter for accuracy.

## Requirements

- minSdk 26 / targetSdk 34
- `RECORD_AUDIO` (runtime) and `POST_NOTIFICATIONS` (Android 13+, for background mode)
