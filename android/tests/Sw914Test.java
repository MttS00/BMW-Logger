package it.mappab.logger;

import java.io.StringWriter;
import java.util.Map;

/** Ogni profilo SW914 contro il simulatore: campioni, colonne e conversioni. */
public final class Sw914Test {
    public static void main(String[] args) throws Exception {
        for (final String profile : Sw914.PROFILES) {
            final int[] count = { 0 };
            final Double[][] last = new Double[1][];
            LogEngine engine = new LogEngine(new LogEngine.Listener() {
                @Override public void message(String text) { }
                @Override public void sessionStarted() { }
                @Override public void connectionLost() {
                    throw new AssertionError(profile + ": collegamento perso");
                }
                @Override public void sample(Map<Integer, Integer> values, int samples, long millis) {
                    count[0] = samples;
                    last[0] = Sw914.convert(values);
                }
            });
            engine.stream = profile.equals("stream") || profile.equals("full");
            engine.stoppedThrottle = profile.equals("full");
            StringWriter csv = new StringWriter();
            boolean completed = engine.run(new Sw914Simulator(profile.equals("stream") ? 19 : 26),
                    Sw914.ranges(profile), false, 3, 0, csv, new StringWriter());
            check(completed && count[0] == 3, profile + ": campioni " + count[0]);
            check(last[0].length == Sw914.NAMES.length, profile + ": colonne");
            check(last[0][0] != null && last[0][0] >= 800, profile + ": RPM " + last[0][0]);
            check(csv.toString().split("\n").length == 4, profile + ": righe CSV");
            System.out.println("OK " + profile + " RPM=" + last[0][0]);
        }
        reopening(false);
        reopening(true);
    }

    /** Il cavo si perde a metà sessione (in scrittura o nella pulizia) e torna dopo un tentativo a vuoto. */
    private static void reopening(final boolean failOnIdle) throws Exception {
        final int[] opened = { 0 }, lost = { 0 }, restored = { 0 }, count = { 0 }, session = { 0 };
        ReopeningLink link = new ReopeningLink(new ReopeningLink.Port() {
            @Override public ByteLink open() throws java.io.IOException {
                opened[0]++;
                if (opened[0] == 2) throw new java.io.IOException("cavo assente");
                return opened[0] == 1 ? new Unplugged(failOnIdle) : new Sw914Simulator(26);
            }
            @Override public boolean stopRequested() { return false; }
            @Override public void lost(String reason) { lost[0]++; }
            @Override public void restored() { restored[0]++; }
        });
        LogEngine engine = new LogEngine(new LogEngine.Listener() {
            @Override public void message(String text) { }
            @Override public void sessionStarted() { session[0]++; }
            @Override public void connectionLost() { }
            @Override public void sample(Map<Integer, Integer> values, int samples, long millis) { count[0] = samples; }
        });
        engine.stream = true;
        boolean completed = engine.run(link, Sw914.ranges("full"), false, 40, 5, new StringWriter(), new StringWriter());
        check(completed && count[0] == 40 && session[0] == 2, "riapertura: " + count[0] + " campioni, sessioni " + session[0]);
        check(opened[0] == 3 && lost[0] == 1 && restored[0] == 1, "riapertura: aperture " + opened[0]);
        System.out.println("OK riapertura cavo" + (failOnIdle ? " (errore nella pulizia)" : " (errore in scrittura)"));
    }

    /** Simulatore che smette di funzionare dopo un certo numero di byte trasmessi. */
    private static final class Unplugged implements ByteLink {
        private final ByteLink inner = new Sw914Simulator(26);
        private final boolean failOnIdle;
        private int written;

        Unplugged(boolean failOnIdle) { this.failOnIdle = failOnIdle; }

        @Override public void writeByte(int value) throws java.io.IOException {
            if (++written > 80 && !failOnIdle) throw new java.io.IOException("cavo perso");
            inner.writeByte(value);
        }
        @Override public int readByte(int timeoutMillis) throws java.io.IOException {
            return written > 80 && failOnIdle ? -1 : inner.readByte(timeoutMillis);
        }
        @Override public void sendSlowAddress(int address, int bitMillis) throws java.io.IOException {
            inner.sendSlowAddress(address, bitMillis);
        }
        @Override public void waitForBusIdle() throws java.io.IOException {
            throw new java.io.IOException("Comunicazione con il cavo interrotta.");
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
