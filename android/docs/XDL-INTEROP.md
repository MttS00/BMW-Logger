# XDL interoperability · 0.6.0-beta (experimental)
## Capture
Every accepted, CSV-recorded DS2 sample is written to the session's ASCII **.frames.csv** journal (elapsed_ms, request_hex, response_hex, setup_hex, simulation_flag). It stores the complete validated reply including header and XOR, the exact request, and the stock selection telegram when applicable. It is independent of the optional chronological RAW trace. Pause and trigger gating apply equally to CSV and packet journal. ELM's sequential PID replies are not a DS2 stream and do not produce this journal. Imported ADX bytes are saved alongside the session, not redistributed with the app.

On orderly stop the app generates an experimental XDL for the 77-byte MS43X001 or 86-byte legacy 2.9 extended monitor. Imported ADX must have a unique DATAREPLY packet (ID hash DAA83ACD), zero payload offset, matching body length and exact packet layout. Other layouts keep the journal but no XDL. Stock telegrams are not claimed XDL-compatible. If export fails, source recordings remain. Incomplete sessions can be converted on PC from the journal; preserve original CSV to check count. New files are grouped by session; ZIP export is available once stopped.

## Observed container and limits
Public reference: https://github.com/Dante383/csv2xdl (bench_sniff1.xdl, GPL-3.0 repository; reference inspected, not copied/redistributed). Original native sample: 4074 bytes, 95-byte header, 23 records of 173 bytes (12 prefix + 161 data), monotonic millisecond timestamps. It contains one DATAREPLY stream with the same hash used by the public MS4X extended ADX definitions.
- Header version 3 at 0, first-record offset at 4, observed file length + 1 at 8, 16-byte SYSTEMTIME at 12, 8 zero bytes, record count at 36, stream count at 40, ID hash at 44, fixed 18-byte command name field, observed flags 8 and two payload sizes, observed trailing length 18 and 18 FF bytes.
- Record prefix: absolute next-record file offset (not relative to record); relative millisecond timestamp; observed 4 zero bytes for this one stream. Last offset equals file size in the native sample.
- The MS4X legacy ADX DATAREPLY packet uses body length 83, packet size 82, offset 0; MS43X001 body length 74, packet size 73, offset 0. XDL includes only this packet data, excluding DS2 framing and XOR. The journal includes full bytes.
- Header flags and trailing metadata remain **unverified**; initial native playback of synthetic data is now user-confirmed (see validation below). The code creates a provisional single-stream header from observed fields rather than copying the original file's opaque bytes, date or ECU data. This is not a full XDL specification.
- The XDL clock starts at the first saved sample, retaining inter-sample gaps including pause. 32-bit file/timestamp limits checked, invalid checksum/mixed layout/time/count rejected. XDL metadata lacks trustworthy SIM provenance: app names simulated sessions -sim, journal and CSV contain numeric flag; keep session ZIP/metadata intact.
- A native log may use other stream identifiers, packet descriptors, extra metadata or trailer. Never interpret XDL with a different ADX.
- Compare generated XDL to the native XDL and TunerPro CSV before relying on values for tuning. Do not mix simulated with real logs.

## Post-release validation — 2026-12-24
- User confirmed successful opening and playback of the generated synthetic XDL in TunerPro RT, followed by agreement of the displayed values and recording duration with the supplied reference.
- Suggested test procedure: SIM-MS43X001 with its matching ADX, comparing RPM, ignition advance, coolant temperature and approximately 11.95 s of recorded data (240 samples). The user's confirmation did not explicitly identify the tested filename or ADX revision; independent confirmation of both extended layouts is still pending.
- Status: **user-confirmed synthetic playback and numerical consistency**, not a vehicle capture, independent measurement or complete XDL specification. TunerPro version and individual measured values were not supplied.
- Remaining tests: actual Android acquisition via USB K+DCAN and compatible wireless interfaces, exported XDL vs session CSV/packet journal with matching ADX, timing under load, and TunerPro XDF/ADX map tracing. No tuning decisions should rely on synthetic data.

## Windows
See [Windows laboratory](https://github.com/MttS00/Siemens-MS43-Suite/tree/main/tools/android-logger/windows-lab). It serves synthetic extended replies via a virtual COM pair and includes strict prior RAW+CSV conversion and journal conversion. The native virtual COM/ADX acquisition workflow is not yet validated. For user-confirmed synthetic XDL playback see the preceding section. The driver and TunerPro are not bundled. No actual ECU is required for these software tests.
References:
- https://www.ms4x.net/index.php/Logger_Definition_Files
- https://www.ms4x.net/wiki/MS43X_Custom_Firmware
- https://www.ms4x.net/wiki/TunerPro_Data_Logging
