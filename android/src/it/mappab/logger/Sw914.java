package it.mappab.logger;

import java.util.List;
import java.util.Map;

/** Bosch Motronic M1.7.2 SW914: profili di lettura e canali mostrati dall'app. */
final class Sw914 {
    static final String[] LABELS = { "Unico RC39", "Rapido RC37/38", "Completo (anche originale)",
        "Veloce (anche originale)", "Tutta la RAM" };
    static final String[] PROFILES = { "full", "stream", "complete", "fast", "dump" };

    // Nome mostrato e canale di Signals da cui deriva; l'RPM resta il primo per grafici e analisi.
    private static final String[][] CHANNELS = {
        { "RPM", "rpm_wide" }, { "Velocità km/h", "speed_kmh_prg" }, { "Carico ms", "load_ms_prg" },
        { "Acqua °C", "coolant_c_prg" }, { "Aria °C", "intake_c_prg" }, { "Tensione V", "battery_v" },
        { "Farfalla V", "throttle_v_prg" }, { "Farfalla diretta V", "adc04_v_prg" },
        { "Anticipo °", "ignition_deg_prg" }, { "Iniezione ms", "injection_ms_est" },
        { "Portata aria kg/h", "airflow_kgh_prg" }, { "Lambda V", "lambda_v_prg" },
        { "Debimetro V", "lmm_v_prg" }, { "Ritiro battito", "knock_retard_raw" },
        { "Cilindro battito", "knock_cylinder_raw" }, { "Sensore battito", "knock_sensor_raw" },
        { "Fondo battito A", "knock_noise_a" }, { "Fondo battito B", "knock_noise_b" },
        { "Fondo battito C", "knock_noise_c" }, { "Fondo battito D", "knock_noise_d" },
        { "Integratore lambda", "lambda_int_prg" }, { "Adattamento additivo", "adapt_add_prg" },
        { "Adattamento moltiplicativo", "adapt_mul_prg" }, { "Adattamento spurgo", "purge_adapt_prg" },
        { "Aria minimo kg/h", "idle_air_kgh_prg" }, { "RPM fine", "rpm_prg" } };

    static final String[] NAMES = names();

    private static String[] names() {
        String[] names = new String[CHANNELS.length];
        for (int i = 0; i < names.length; i++) names[i] = CHANNELS[i][0];
        return names;
    }

    static List<Signals.ReadRange> ranges(String profile) {
        return Signals.profile(profile);
    }

    static Double[] convert(Map<Integer, Integer> values) {
        Double[] converted = new Double[CHANNELS.length];
        for (int i = 0; i < converted.length; i++) converted[i] = Signals.converted(CHANNELS[i][1], values);
        return converted;
    }
}
