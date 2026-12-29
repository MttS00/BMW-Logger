# First real USB logging validation

A stationary cold-start test confirmed real acquisition through the USB interface. This is a preliminary hardware validation, not a complete vehicle or calibration validation.

- 276 samples, 39 populated measurement channels; simulation disabled throughout.
- 48.324 s between first and last sample; median interval 170 ms (~5.88 Hz); average 5.69 Hz.
- Monotonic timestamps; typical intervals 167–179 ms. One 1.702 s gap coincided with engine startup; underlying cause remains unverified.
- The channel layout is consistent with the legacy Extended Logging profile. Exact firmware and link configuration require session metadata.

## Open issue: legacy CSV pressure units

The legacy profile uses the ADX hPa conversion factor `0.082921489`, but CSV/display labels currently designate MAP and atmospheric pressure as kPa. The legacy engineering values must be multiplied by 0.1 for kPa. The MS43X profile must retain its own existing conversion. Raw payloads should remain unchanged. Add regression tests for both profiles and review display/export consistency before the next release.

## Next validation

- Inspect complete session metadata, raw frames, event and frame CSV files.
- Replay the real session XDL against its matching ADX in TunerPro RT.
- Test warm idle, longer stationary acquisition, loss/recovery of USB connection, and safely acquired driving data.
- Check charging voltage independently if the logger reports unusual supply voltage.

No raw vehicle log or identifiers are included here.
