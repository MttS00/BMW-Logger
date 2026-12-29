# Offline validation · 0.6.0-beta

- Android build: successful, package it.mappab25.logger, versionCode 4, min SDK 26, target SDK 34.
- Android signing: verified v2/v3. Certificate SHA-256 matches v0.1.0-beta and v0.5.0-beta exactly.
- 10 baseline checks, 41 additional pure Java checks (including two reference ADX files), 19 graph selection checks: 70 total. Additional 30 XDL checks: 100 Java checks total.
- Stock simulator: identification, fragmented DS2 reply/echo, telegram setup and 27 decoded field layout.
- Extended: 86-byte legacy big-endian and 77-byte MS43X little-endian, RPM/gear masking, incorrect length and checksum rejection.
- ELM simulator: AT identification, supported PID bitmap, RPM and target equivalence ratio decoding.
- Importer: direct math/bitmask decoding, unsupported expressions ignored, DTD blocked, non-0B-B0 monitor request rejected. Reference v2.9 ADX: 94 channels, 40 excluded; reference MS43X001 ADX: 89 channels, 42 excluded.
- CSV: missing data, duration, semicolon decimal comma, simulation flag, exact full-row stats, bounded decimation, final sample retained, heatmap counts.
- Graph selection: exact sample selection, visible range clamping, duplicate timestamps, empty spans, synchronized missing values, immutable row-list snapshot, refresh isolation, return live and reset for a new session. Gesture interception and layout require an actual Android test.
- XDL tests: packet journal validation, fixed stream hash/size, exact payload bytes, timestamps/offsets/count, wrong layout/CRC/request/timestamp and count mismatch rejected; actual ADX stream metadata checked. Independent Python inspector accepted the native reference (23 samples, 161-byte payload) and generated 240-sample 73/82-byte demos; no native TunerPro test. Python suite covers mock serial echo/fragmentation, journal conversion, strict earlier RAW+CSV correspondence; no native TunerPro playback or COM driver tested.
- No physical Android device, emulator, diagnostic adapter or ECU was exercised. The APK and protocol/data code are checked offline, not field-validated.
