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
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
