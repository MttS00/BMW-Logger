# Changelog

## 0.7.0-beta
- Optional AUX1 SPP reader, separate from ECU transport; merged CSV and independent native-rate AUX CSV, freshness indicator, pause/trigger, simulation.
- Reference Mega sketch and protocol documentation; fuel disabled by default, wideband placeholder; hardware tests pending.
- Fix legacy MS4X 2.9 MAP and barometric scaling to kPa (raw and XDL unchanged; MS43X unchanged).
- 124 Java checks including 20 AUX checks; versionCode 5, existing signing identity.
- TunerPro XDL remains ECU-only; AUX via CSV.


## 0.6.0-beta
- VersionCode 4, same beta signature and package.
- Full validated DS2 packet journal independent of optional RAW, synchronized with CSV pause/trigger; preserves stock selection request and simulation flag.
- Experimental XDL v3 single-stream export on session stop for MS4X 2.9/MS43X001 and eligible imported ADX; exact imported ADX snapshot; archive/ZIP export.
- Windows lab with same synthetic extended packet fixtures and strict older RAW+CSV or journal conversion.
- 100 Java offline checks; Python offline test suite. Native TunerPro and real hardware remain unverified.

## 0.5.1-beta
- VersionCode 3, same package and beta signing certificate.
- Separated navigation and action buttons, larger touch targets.
- Chart touch captures its gesture; vertical page scroll remains available outside the plot.
- Live chart review freezes the rolling window and selects an actual sample; all dashboard cards show that sample until returning live. Recording and pause remain independent. Time axis uses session elapsed seconds.
- New session clears the prior snapshot. Archived plot cursor and replay position are synchronized.
- Added deterministic graph selection/snapshot tests. Physical Android UI and vehicle validation pending.

## 0.5.0-beta
- Same beta signer / package, versionCode 2.
- Offline simulator for ELM and DS2 with mock wire protocol; synthetic source flag.
- Expanded stock DS2 telegram fields and profiles; reduced-list fallback.
- Separate 86-byte legacy v2.9 and 77-byte MS43X001 extended layouts; optional experimental FTDI baud switch.
- Bounded ADX native integer/bitmask decoding; no arbitrary commands.
- Experimental transparent DS2 bridge over SPP/TCP.
- Logging profiles, selection, sample limiter, trigger, pause/resume, markers, metadata, bounded reconnect.
- Custom live dashboard and chart; archive grouping, ZIP/CSV/RAW export, CSV import, compare, replay, stats, heatmap.
- Offline tests on protocol responses, layout validation, real ADX definitions (not bundled), CSV and decimation. Real Android/vehicle tests pending.

## 0.1.0-beta
- USB FTDI, ELM327 Bluetooth SPP/Wi-Fi/experimental BLE.
- Read-only identification and initial DS2 telegram.
- Live dashboard, background acquisition, CSV and RAW.
