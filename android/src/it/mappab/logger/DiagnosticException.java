package it.mappab.logger;

/** Errore di protocollo: la sessione va riaperta. */
final class DiagnosticException extends Exception {
    DiagnosticException(String message) {
        super(message);
    }
}
