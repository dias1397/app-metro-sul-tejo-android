package com.diasjoao.metrosultejo.feature.departures;

import android.content.Context;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.common.util.DateUtils;
import com.diasjoao.metrosultejo.data.schedule.ScheduleRepository;
import com.diasjoao.metrosultejo.data.schedule.model.Station;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public final class ScheduleTimes {

    private static final int[] LINE_STATIONS = {
            R.array.line_11_stations, R.array.line_12_stations, R.array.line_21_stations,
            R.array.line_22_stations, R.array.line_31_stations, R.array.line_32_stations
    };
    // Final stop of each line (same order as the old "routes" list in LiveActivity)
    private static final String[] TERMINALS = {
            "Cacilhas", "Corroios", "Pragal", "Corroios", "Universidade", "Cacilhas"
    };

    public final List<LocalDateTime> times;
    public final LocalDateTime validUntil;   // end of the service day (03:00)

    private ScheduleTimes(List<LocalDateTime> times, LocalDateTime validUntil) {
        this.times = times;
        this.validUntil = validUntil;
    }

    /**
     * Reads schedule.json: call off the main thread. Indexes are 0-based.
     */
    public static ScheduleTimes load(Context context, int lineIndex, int stationIndex) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime serviceNow = now.minusHours(3);   // service day ends at 03:00
        int seasonId = DateUtils.getSeasonId(serviceNow);
        int dayId = DateUtils.getDayTypeId(serviceNow);
        LocalDateTime validUntil = now.plusDays(now.getHour() >= 3 ? 1 : 0)
                .withHour(3).withMinute(0);

        Station station = new ScheduleRepository(context)
                .findStationBySeasonAndDayAndLineAndName(seasonId + 1, dayId, lineIndex + 1, stationIndex);

        List<LocalDateTime> times = new ArrayList<>();
        if (station != null) {
            times = station.getConvertedTimes().stream()
                    .filter(t -> t.isAfter(now.minusMinutes(DeparturesUi.LAST_WINDOW_MINUTES))
                            && t.isBefore(validUntil))
                    .collect(Collectors.toList());
        }
        return new ScheduleTimes(times, validUntil);
    }

    public static String stationName(Context context, int lineIndex, int stationIndex) {
        String[] stations = context.getResources().getStringArray(LINE_STATIONS[lineIndex]);
        return stations[Math.max(0, Math.min(stationIndex, stations.length - 1))];
    }

    public static String terminal(int lineIndex) {
        return TERMINALS[lineIndex];
    }
}