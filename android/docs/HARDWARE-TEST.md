# Collaudo MS43 Logger 0.6.0 Beta — E46 M54B25

Prima fase, senza vettura
1. Installare l'APK sopra la beta precedente (stesso package e certificato).
2. Logger > Prova simulazione MS43X. Controllare stato SIM, RPM variabile, grafico e frequenza.
3. Durante la simulazione, trascinare il dito sul grafico in orizzontale e leggermente in verticale: la pagina non deve scorrere mentre il dito è sul grafico. Al rilascio, scorrere fuori dal grafico fino alla dashboard: i riquadri devono restare sullo stesso campione indicato da STORICO. Attendere alcuni secondi e verificare che REC/campioni continuino ad avanzare; cambiare parametro nel menu del grafico e controllare che il campione selezionato non cambi. Premere Torna live: grafico e dashboard devono ritornare ai dati correnti.
   - Provare Pausa/Riprendi: sospende solo la registrazione CSV, non la consultazione. Provare Marker, arresto, consultazione degli ultimi campioni e apertura Archivio. Verificare che un nuovo avvio non conservi lo storico precedente.
   - Verificare la spaziatura dei pulsanti in modalità verticale e orizzontale, tema chiaro e scuro.
4. Analisi log: scegliere un parametro, toccare il grafico e verificare che il cursore, il replay e il suo indicatore si sincronizzino; regolare zoom e posizione; replay e heatmap.
5. Esportare la sessione ZIP e CSV; importare nuovamente CSV. simulation_flag=1 conserva l'indicazione simulata.
6. In Configura selezionare Simulazione, DS2 standard o ELM, profilo, limite Hz e soglia RPM. Provare anche CSV importato (TunerPro).
7. Se si dispone dell'ADX MS43X001 oppure v2.9 M54B25, importarlo; provare il layout corrispondente in simulazione. Il report indica i canali accettati e scartati.

Collaudo XDL senza vettura
- Simulazione MS43X, registra alcuni secondi, pausa, riprendi, termina. Archivio: esporta ZIP e XDL sperimentale; controlla CSV e .frames.csv (stesso numero di campioni, simulation_flag=1).
- Apri in TunerPro RT con ADX MS43X001, riproduci e confronta RPM e tempo relativo con CSV. Ripeti per MS4X 2.9, con ADX corrispondente; segnala errori di apertura e divergenze, non ricavare mappe dai dati sintetici.
- Il laboratorio Windows può generare un XDL nativo tramite coppia COM virtuale; consulta windows-lab/README.md. Invia XDL, CSV esportato da TunerPro e ADX esatto. Mantieni i nomi SIM per i dati sintetici.
- DS2 stock: journal disponibile, XDL non previsto. ELM: CSV e RAW opzionale, non journal DS2.

Seconda fase, quando disponibile la vettura
- Eseguire i primi test a vettura ferma, in ambiente ventilato o su banco, con un solo tester collegato.
- USB: K+DCAN FTDI, quadro acceso, protocollo DS2 standard, firmware dichiarato 430056 (o quello effettivamente installato), profilo essenziale, RAW attivo, 9600 baud.
- Se ID non riconosciuto, esportare RAW: non verrà tentato un indirizzo sconosciuto. Se lista rifiutata, il logger tenta al massimo una lista ridotta di otto canali.
- Confrontare RPM, temperatura, MAF e tensione con uno strumento di riferimento indipendente; al minimo e a 1500/2000 RPM stabili. Non considerare i dati idonei alla mappatura prima della conferma.
- Successivamente: ELM Classic, Wi-Fi (IP/porta dell'adattatore), BLE. PID limitati al supporto dichiarato dalla ECU.
- Test accesso con schermo spento 2–5 min, verificare file e notifiche alla riapertura. Test disconnessione a vettura ferma.
- Solo dopo conferma del firmware, usare MS4X 2.9 o MS43X001. Prima prova a 9600. 125 kbaud è opzionale e sperimentale; provare a quadro acceso motore spento, poiché alcuni firmware limitano il cambio baud ad engine stopped. L'app prova a ripristinare il baud sullo stesso collegamento. Se non risponde, terminare e ripetere ciclo quadro a vettura ferma. Non abilitare la patch dal logger.
- Bridge DS2 Bluetooth/Wi-Fi: verificare specifiche del dispositivo scelto, K-line 9600 8E1 e trasporto trasparente, non ELM. Alcuni dispositivi commerciali usano un framing proprio e necessitano un driver dedicato.

## Cosa riportare dopo il collaudo
Modello telefono, Android, VID/PID USB o adattatore wireless, protocollo, versione ECU, profilo, frequenza, messaggio, RAW + CSV + eventi, comportamento osservato. Rimuovere VIN/seriali e dati identificativi prima di una pubblicazione GitHub.

## Significato dei dati
- I canali OBD in una riga sono ottenuti in richieste sequenziali, non simultanee. Il campo Hz indica la frequenza media di righe CSV registrate, includendo eventuali pause.
- I parametri non presenti restano vuoti; non equivalgono a zero.
- Il carico OBD % è distinto dal carico MS43 mg/ciclo. L'AFR target non è un valore wideband reale. L'indice VE non identifica automaticamente la mappa HRT attiva.
- Le soglie RPM avviano una sola registrazione; dopo l'innesco continua fino a pausa/stop, anche se RPM scende. Il RAW rimane attivo prima del trigger e durante la pausa se abilitato.
- Grafici e confronti sono strumenti di esplorazione; per comparare due mappe occorre un test a condizioni controllate. Replay scorre i campioni mantenuti a velocità illustrativa, non è sincronizzato in tempo reale con la vettura.
