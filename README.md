# BMW Logger

Read-only Android app (8.0 or later) for several engine control units, selected under **Configura → Centralina** (configuration → ECU). It combines the MS43 logger 0.7.0-beta (user interface, archive, analysis) with the logging engine for the Motronic M1.7.2 SW914. The app's user interface is in Italian.

Version 0.8.1-beta. The SW914 part was used in the car from a phone on 2026-12-29 (version 0.8.0); the MS43 part of this app has not been tried yet.

| ECU | Connection | Notes |
|---|---|---|
| Siemens MS43 / MS4X | as in the MS43 logger (USB, ELM327, DS2 bridge, simulation) | unchanged from 0.7.0-beta, [MS43 documentation](docs/MS43.md) |
| Bosch Motronic M1.7.2 SW914 | FTDI K+DCAN cable, 9600 8N1, or simulation | «Unico RC39» profile for the RC39 firmware |

## Files of an SW914 session

- `.csv`: named channels, used by the in-app charts;
- `.sw914.csv`: same format as the PC logger, for the LogViewer;
- `.trace.txt`: last bytes exchanged before an interruption.

If the USB cable is lost during a session (with «Riconnessione automatica», automatic reconnection, enabled) the app waits for it, reopens it and continues in the same files. The ECU accepts a new connection only at low engine speed (roughly below 2000 rpm with RC39). To avoid repeated permission prompts, when the cable is first plugged in choose to always open it with BMW Logger. Not yet tried in the car.

The files stay inside the app: export them from **Archivio** (archive). Pause suspends the app `.csv`, not the `.sw914.csv`.

## Build and tests

`android\Build-Apk.ps1` produces `android\build\BMW-Logger.apk`. Tests are in `android\tests` (classes with a `main` method). `PipeMain` is used with the emulation scripts of the [Bosch Motronic M1.7.2 Suite](https://github.com/MttS00/Bosch-Motronic-M1.7.2-Suite).
