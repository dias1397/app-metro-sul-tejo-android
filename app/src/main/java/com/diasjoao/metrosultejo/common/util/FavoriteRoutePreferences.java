package com.diasjoao.metrosultejo.common.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.diasjoao.metrosultejo.R;

public final class FavoriteRoutePreferences {

    private static final String PREFERENCES_NAME = "settings";
    private static final String FAVORITE_LINE_KEY = "favorite_line_id";
    private static final String FAVORITE_STATION_KEY = "favorite_station_index";
    private static final int DEFAULT_LINE_ID = 1;
    private static final int DEFAULT_STATION_INDEX = 0;
    private static final int[] LINE_NAMES = {
            R.string.line_11_name, R.string.line_12_name,
            R.string.line_21_name, R.string.line_22_name,
            R.string.line_31_name, R.string.line_32_name
    };
    private static final int[] LINE_STATIONS = {
            R.array.line_11_stations, R.array.line_12_stations,
            R.array.line_21_stations, R.array.line_22_stations,
            R.array.line_31_stations, R.array.line_32_stations
    };

    private FavoriteRoutePreferences() {
    }

    public static int getLineId(Context context) {
        SharedPreferences preferences = preferences(context);
        return clampLineId(preferences.getInt(FAVORITE_LINE_KEY, DEFAULT_LINE_ID));
    }

    public static int getStationIndex(Context context) {
        SharedPreferences preferences = preferences(context);
        int lineId = getLineId(context);
        int stationCount = context.getResources().getStringArray(LINE_STATIONS[lineId - 1]).length;
        int stationIndex = preferences.getInt(FAVORITE_STATION_KEY, DEFAULT_STATION_INDEX);
        return Math.max(0, Math.min(stationIndex, stationCount - 1));
    }

    public static void save(Context context, int lineId, int stationIndex) {
        int validLineId = clampLineId(lineId);
        int stationCount = context.getResources()
                .getStringArray(LINE_STATIONS[validLineId - 1]).length;
        int validStationIndex = Math.max(0, Math.min(stationIndex, stationCount - 1));
        preferences(context).edit()
                .putInt(FAVORITE_LINE_KEY, validLineId)
                .putInt(FAVORITE_STATION_KEY, validStationIndex)
                .apply();
    }

    public static String[] getLineNames(Context context) {
        String[] names = new String[LINE_NAMES.length];
        for (int i = 0; i < LINE_NAMES.length; i++) {
            names[i] = context.getString(LINE_NAMES[i]);
        }
        return names;
    }

    public static String[] getStationNames(Context context, int lineId) {
        return context.getResources().getStringArray(
                LINE_STATIONS[clampLineId(lineId) - 1]);
    }

    public static int getLineGroupIndex(Context context) {
        return (getLineId(context) - 1) / 2;
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
    }

    private static int clampLineId(int lineId) {
        return Math.max(1, Math.min(lineId, LINE_STATIONS.length));
    }
}
