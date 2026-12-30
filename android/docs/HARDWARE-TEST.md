# MS43 Logger 0.6.0 Beta test procedure — E46 M54B25

This procedure was written for the MS43 logger and applies to the MS43 part of BMW Logger. Button and screen names are quoted as they appear in the Italian user interface.

## Phase 1, without the vehicle

1. Install the APK over the previous beta (same package and certificate). BMW Logger uses a different package, so it installs alongside the MS43 logger.
2. Logger > **Prova simulazione MS43X**. Check the SIM state, varying RPM, chart and sample rate.
3. During the simulation, drag a finger on the chart horizontally and slightly vertically: the page must not scroll while the finger is on the chart. After release, scroll from outside the chart down to the dashboard: the cards must stay on the same sample marked **STORICO** (history). Wait a few seconds and check that REC/samples keep advancing; change the parameter in the chart menu and check that the selected sample does not change. Press **Torna live**: chart and dashboard must return to current data.
   - Try **Pausa/Riprendi** (pause/resume): it suspends only the CSV recording, not browsing. Try the marker, stop, browsing the last samples and opening **Archivio**. Check that a new start does not keep the previous history.
   - Check button spacing in portrait and landscape, light and dark theme.
4. Log analysis: choose a parameter, touch the chart and check that the cursor, the replay and its indicator stay in sync; adjust zoom and position; replay and heatmap.
5. Export the session ZIP and CSV; import the CSV again. `simulation_flag=1` keeps the simulated marking.
6. Under **Configura** select Simulation, standard DS2 or ELM, profile, Hz limit and RPM threshold. Also try an imported CSV (TunerPro).
7. If the MS43X001 or v2.9 M54B25 ADX is available, import it and try the matching layout in simulation. The report lists accepted and discarded channels.

### XDL test without the vehicle

- MS43X simulation: record a few seconds, pause, resume, stop. In the archive export the ZIP and the experimental XDL; check the CSV and `.frames.csv` (same number of samples, `simulation_flag=1`).
- Open in TunerPro RT with the MS43X001 ADX, play it back and compare RPM and relative time with the CSV. Repeat for MS4X 2.9 with the matching ADX; report opening errors and differences, and do not derive maps from synthetic data.
- The Windows lab can generate a native XDL through a virtual COM pair; see the [MS43 suite](https://github.com/MttS00/Siemens-MS43-Suite). Send the XDL, the CSV exported by TunerPro and the exact ADX. Keep the SIM names for synthetic data.
- Stock DS2: journal available, XDL not provided. ELM: CSV and optional RAW, no DS2 journal.

## Phase 2, when the vehicle is available

- Run the first tests with the vehicle stationary, in a ventilated area or on a bench, with a single tester connected.
- USB: FTDI K+DCAN, ignition on, standard DS2 protocol, declared firmware 430056 (or the one actually installed), essential profile, RAW enabled, 9600 baud.
- If the ID is not recognized, export the RAW: no unknown address will be attempted. If the list is rejected, the logger tries at most a reduced list of eight channels.
- Compare RPM, temperature, MAF and voltage with an independent reference instrument, at idle and at a steady 1500/2000 RPM. Do not consider the data fit for tuning before this confirmation.
- Then: ELM Classic, Wi-Fi (adapter IP/port), BLE. PIDs are limited to the support declared by the ECU.
- Screen-off test for 2–5 minutes; check files and notifications when reopening. Disconnection test with the vehicle stationary.
- Use MS4X 2.9 or MS43X001 only after confirming the firmware. First try at 9600. 125 kbaud is optional and experimental; try it with ignition on and engine off, because some firmware limits the baud change to engine stopped. The app tries to restore the baud rate on the same connection. If it does not answer, stop and cycle the ignition with the vehicle stationary. Do not enable the patch from the logger.
- Bluetooth/Wi-Fi DS2 bridge: check the specifications of the chosen device, K-line 9600 8E1 and transparent transport, not ELM. Some commercial devices use their own framing and need a dedicated driver.

## What to report after the test

Phone model, Android version, USB VID/PID or wireless adapter, protocol, ECU version, profile, rate, message, RAW + CSV + events, observed behaviour. Remove VIN, serial numbers and identifying data before publishing on GitHub.

## Meaning of the data

- The OBD channels in one row come from sequential requests, not simultaneous ones. The Hz field is the average rate of recorded CSV rows, pauses included.
- Missing parameters stay empty; they are not zero.
- OBD load % is distinct from MS43 load in mg/stroke. The AFR target is not a real wideband value. The VE index does not identify the active HRT map.
- RPM thresholds start a single recording; after triggering it continues until pause/stop even if RPM drops. RAW stays active before the trigger and during pause if enabled.
- Charts and comparisons are exploration tools; comparing two maps requires a test under controlled conditions. Replay scrolls the retained samples at an illustrative speed and is not synchronized with the vehicle in real time.
