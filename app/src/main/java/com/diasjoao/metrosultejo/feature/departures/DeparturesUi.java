package com.diasjoao.metrosultejo.feature.departures;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class DeparturesUi {

    public static final int MAX_MINUTES_SHOWN = 60;   // badge / "min" only up to this
    public static final int LAST_WINDOW_MINUTES = 30;  // how long "last metro" stays visible

    public final Row last;           // already left (may be null)
    public final Row next;           // blue card (may be null)
    public final List<Row> following;

    private DeparturesUi(Row last, Row next, List<Row> following) {
        this.last = last;
        this.next = next;
        this.following = following;
    }

    public static DeparturesUi from(List<LocalDateTime> times, LocalDateTime now) {
        LocalDateTime n = now.truncatedTo(ChronoUnit.MINUTES);
        List<LocalDateTime> sorted = new ArrayList<>(times);
        Collections.sort(sorted);

        Row last = null;
        List<Row> future = new ArrayList<>();
        for (LocalDateTime t : sorted) {
            if (t.isAfter(n)) {
                future.add(new Row(t, ChronoUnit.MINUTES.between(n, t)));
            } else {
                long ago = ChronoUnit.MINUTES.between(t, n);
                if (ago <= LAST_WINDOW_MINUTES) last = new Row(t, ago);
            }
        }

        Row next = future.isEmpty() ? null : future.get(0);
        List<Row> following = future.size() > 1
                ? new ArrayList<>(future.subList(1, future.size()))
                : new ArrayList<>();
        return new DeparturesUi(last, next, following);
    }

    /**
     * minutes = until departure (future rows) or since departure (last row).
     */
    public static final class Row {
        public final LocalDateTime time;
        public final long minutes;

        Row(LocalDateTime time, long minutes) {
            this.time = time;
            this.minutes = minutes;
        }

        public boolean showBadge() {
            return minutes <= MAX_MINUTES_SHOWN;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Row r)) return false;
            return time.equals(r.time) && minutes == r.minutes;
        }

        @Override
        public int hashCode() {
            return Objects.hash(time, minutes);
        }
    }
}