package it.mappab.logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A display-only snapshot. Acquisition and CSV writing are independent. */
final class GraphSelection {
    private List<LogData.Row> rows = Collections.emptyList();
    private int selected = -1;

    List<LogData.Row> rows() { return rows; }
    int index() { return selected; }
    boolean reviewing() { return selected >= 0; }
    LogData.Row sample() { return reviewing() ? rows.get(selected) : null; }

    void update(List<LogData.Row> incoming) {
        if (!reviewing()) rows = Collections.unmodifiableList(new ArrayList<>(incoming));
    }
    void select(int index) {
        if (index >= 0 && index < rows.size()) selected = index;
    }
    void resume() { selected = -1; }
    void reset() { selected = -1; rows = Collections.emptyList(); }

    /** Choose an actual sample within the visible domain, not an interpolated value. */
    static int nearest(List<LogData.Row> rows, double from, double to, double requested) {
        if (!Double.isFinite(requested) || from > to) return -1;
        double target = Math.max(from, Math.min(to, requested));
        int index = -1;
        double distance = Double.POSITIVE_INFINITY;
        for (int i = 0; i < rows.size(); i++) {
            double t = rows.get(i).t;
            if (!Double.isFinite(t) || t < from || t > to) continue;
            double delta = Math.abs(t - target);
            if (delta < distance) { index = i; distance = delta; }
        }
        return index;
    }
}
