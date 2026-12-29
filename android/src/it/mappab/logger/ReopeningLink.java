package it.mappab.logger;

import java.io.Closeable;
import java.io.IOException;

/**
 * Cavo che si riapre dopo un errore della porta. Con questo collegamento LogEngine tratta l'errore di porta
 * come un normale collegamento interrotto: salva la traccia, chiama waitForBusIdle() (dove si attende il ritorno del cavo) e riprova.
 */
final class ReopeningLink implements ByteLink, Closeable {
    interface Port {
        ByteLink open() throws IOException;
        boolean stopRequested();
        void lost(String reason);
        void restored();
    }

    private static final int RETRY_MILLIS = 1000;

    private final Port port;
    private ByteLink inner;

    /** La prima apertura non viene ritentata: un cavo assente all'avvio va segnalato subito. */
    ReopeningLink(Port port) throws IOException {
        this.port = port;
        inner = port.open();
    }

    @Override public void writeByte(int value) throws IOException {
        try {
            current().writeByte(value);
        } catch (IOException e) {
            throw broken(e);
        }
    }

    @Override public int readByte(int timeoutMillis) throws IOException {
        try {
            return current().readByte(timeoutMillis);
        } catch (IOException e) {
            throw broken(e);
        }
    }

    @Override public void sendSlowAddress(int address, int bitMillis) throws IOException {
        try {
            current().sendSlowAddress(address, bitMillis);
        } catch (IOException e) {
            throw broken(e);
        }
    }

    @Override public void waitForBusIdle() throws IOException {
        if (inner != null) {
            try {
                inner.waitForBusIdle();
                return;
            } catch (IOException e) {
                broken(e);
            }
        }
        while (!port.stopRequested()) {
            try {
                inner = port.open();
                inner.waitForBusIdle();
                port.restored();
                return;
            } catch (IOException e) {
                close();
                try {
                    Thread.sleep(RETRY_MILLIS);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private ByteLink current() throws IOException {
        if (inner == null) throw new IOException("Cavo USB non disponibile.");
        return inner;
    }

    private IOException broken(IOException cause) {
        if (inner != null) {
            close();
            port.lost(cause.getMessage());
        }
        return cause;
    }

    @Override public void close() {
        if (inner instanceof Closeable) {
            try {
                ((Closeable) inner).close();
            } catch (IOException ignored) {
                // Il cavo è già perso: non resta nulla da chiudere.
            }
        }
        inner = null;
    }
}
