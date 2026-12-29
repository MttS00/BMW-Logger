# BMW Logger

App Android (8.0 o successivo) di sola lettura per più centraline, scelte in **Configura → Centralina**. Unisce il logger MS43 0.7.0-beta (grafica, archivio, analisi) e il motore di lettura della Motronic M1.7.2 SW914.

Versione 0.8.0-beta. La parte SW914 è stata usata in vettura dal telefono il 29/12/2026; la parte MS43 di questa versione non è ancora stata provata.

| Centralina | Collegamento | Note |
|---|---|---|
| Siemens MS43 / MS4X | come nel logger MS43 (USB, ELM327, bridge DS2, simulazione) | invariato rispetto a 0.7.0-beta, [documentazione MS43](docs/MS43.md) |
| Bosch Motronic M1.7.2 SW914 | cavo K+DCAN FTDI, 9600 8N1, oppure simulazione | profilo «Unico RC39» per il firmware RC39 |

## File di una sessione SW914

- `.csv`: canali con nome, usato dai grafici dell'app;
- `.sw914.csv`: stesso formato del logger per PC, per il LogViewer;
- `.trace.txt`: ultimi byte scambiati prima di un'interruzione.

Se il cavo USB si perde durante una sessione (con «Riconnessione automatica» attiva) l'app attende che torni, lo riapre e continua negli stessi file. La centralina accetta un nuovo collegamento solo a regimi bassi (indicativamente sotto 2000 giri). Per non ripetere la richiesta di permesso, al primo inserimento del cavo scegliere di aprirlo sempre con BMW Logger. Da provare in vettura.

I file restano nell'app: si esportano da **Archivio**. La pausa sospende il `.csv` dell'app, non il `.sw914.csv`.

## Compilazione e test

`android\Build-Apk.ps1` produce `android\build\BMW-Logger.apk`. I test sono in `android\tests` (classi con `main`). `PipeMain` si usa con gli script di emulazione del progetto [Bosch Motronic M1.7.2 Suite](https://github.com/MttS00/Bosch-Motronic-M1.7.2-Suite).
