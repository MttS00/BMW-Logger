# AUX Logger — experimental v0.7
An optional second, receive-only Bluetooth Classic SPP connection runs alongside ECU USB, Wi-Fi, or a separate Bluetooth adapter. Pair the HC-05 in Android first, then select it under **Sensori ausiliari AUX**. Enable AUX and select the ECU normally. For offline verification enable AUX in simulation (the dashboard quick-simulation button enables it automatically). No real AUX data are mixed with synthetic ECU sessions.

## Data products
- Main CSV and live/replay charts: latest valid AUX values at each ECU sample, including AUX Age (ms). Blank after 500 ms or disconnect; no interpolation and no zero-fill. ECU recording trigger/pause applies.
- Session `.aux.csv`: every received valid AUX packet while recording and not paused, including Android elapsed receipt time, connection number, device sequence and device uptime. Export separately or in session ZIP. Sequence gaps permit packet loss inspection; counters are unsigned 32-bit and can wrap/restart. Timing is receipt-time correlation, not hardware clock synchronisation; serial buffering and radio latency may vary. Native rate target 50 Hz; actual rate depends on firmware and link.
- XDL remains original single-stream ECU packets and matching ADX. AUX channels are NOT available in native TunerPro playback yet. CSV analysis/export preserves AUX.
- Four automatic retry attempts total; AUX failures do not terminate ECU logging. After the fourth failed/disconnected connection restart the session to retry. AUX standalone logging is not yet implemented.

## Wire protocol AUX1
SPP, ASCII line, up to 160 chars, LF or CRLF:
`AUX1,sequence,device_ms,oil_bar,oil_C,fuel_bar,fuel_C,wideband_lambda*HH`
HH = uppercase two-digit hexadecimal XOR of all ASCII bytes before the asterisk. Empty fields denote invalid/not installed. Numeric decimal point, no thousands separators, no exponent. Sequence and device_ms unsigned 32-bit. Pressure 0–10 bar relative; temperature -40–150 C; optional wideband lambda 0.5–2.0. No commands accepted by the reference firmware. XOR is a corruption check, not security authentication.

## Arduino Mega reference
`firmware/AuxLoggerMega/AuxLoggerMega.ino` is an independent bench sketch, not a replacement for the user's existing OLED/SD/alarm firmware. Integrate the sampling/transmit functions into the existing loop, retaining local alarms, display and SD. Fuel disabled by default; wideband left empty until controller-specific calibration. No output/load control is implemented.
- Bosch 026154401F: pin 2 pressure, 3 regulated 5 V, 4 sensor ground, 5 NTC output. Verify the connector view and actual harness.
- A0 oil pressure, A5 oil NTC with existing 2.2 kΩ pull-up; A1 fuel pressure, A6 fuel NTC with nominal 4.6 kΩ pull-up per Bosch. Each pull-up to the same stable 5 V as the ADC reference; measure resistances. Ratio conversion assumes this common reference. Bosch supply spec 4.75–5.25 V; verify under load. Use appropriate automotive electrical protection and sensor ground; not an unprotected vehicle battery connection.
- Serial1 TX1 pin 18 → HC-05 RX via suitable level conversion; RX1 pin 19 optional for module configuration, not used by logger; common ground. Module data-mode baud must match 57600 8N1; module supply and logic ratings vary with breakout. Do not connect vehicle 12 V to logic or ADC inputs.
- Pressure acquisition target 50 Hz, temperature 2 Hz; temperature response is physically slower. Sensor faults/absent values blank. No safety-critical alarm decisions from this prototype.
- Reference: https://www.bosch-motorsport.com/products/sensors/pressure-and-temperature/pressure-sensor-combined-pst-f-1/
- Fuel system installation requires rated components, matching conical sealing seat, leak/pressure testing by qualified personnel. Do not rely on Bluetooth or the phone for engine protection.

## Bench validation checklist
1. Run synthetic ECU+AUX: verify plots/cards, pause/marker, end, main CSV and native AUX export.
2. With Mega on bench, configure UART, pair HC-05, use USB ECU only when appropriate; verify packet sequence/timing with serial terminal.
3. Disconnect AUX while logging ECU; AUX main CSV must become blank, ECU must continue.
4. Verify pressure and temperature with known references; check supply/reference and faults individually before fitting to vehicle.
5. On stationary vehicle test link coexistence, native sample rate, correlation and reconnect. Do not interact while driving.
