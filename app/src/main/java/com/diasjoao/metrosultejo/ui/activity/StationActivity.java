package com.diasjoao.metrosultejo.ui.activity;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.diasjoao.metrosultejo.R;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StationActivity extends AppCompatActivity {

    public static final String EXTRA_LINE_ID = "lineId";
    public static final String EXTRA_STATION_ID = "stationId";

    private static final int[] LINE_STATIONS = {
            R.array.line_11_stations, R.array.line_12_stations,
            R.array.line_21_stations, R.array.line_22_stations,
            R.array.line_31_stations, R.array.line_32_stations
    };
    private static final int[] LINE_COLORS = {
            R.color.linha1, R.color.linha1, R.color.linha2,
            R.color.linha2, R.color.linha3, R.color.linha3
    };
    private static final int[] LINE_LABELS = {
            R.string.line_1, R.string.line_1,
            R.string.line_2, R.string.line_2,
            R.string.line_3, R.string.line_3
    };

    private int selectedLineId;
    private int stationIndex;
    private String stationName;
    private LinearLayout servedLines;
    private LinearLayout schematic;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_station);

        if (!readSelection()) {
            finish();
            return;
        }

        setupWindow();
        setupToolbar();
        setupStationContent();
        ((AdView) findViewById(R.id.adView)).loadAd(new AdRequest.Builder().build());
    }

    private boolean readSelection() {
        Intent intent = getIntent();
        selectedLineId = intent.getIntExtra(EXTRA_LINE_ID, 0);
        stationIndex = intent.getIntExtra(EXTRA_STATION_ID, -1);
        if (selectedLineId < 1 || selectedLineId > LINE_STATIONS.length) return false;
        String[] stations = getResources().getStringArray(LINE_STATIONS[selectedLineId - 1]);
        if (stationIndex < 0 || stationIndex >= stations.length) return false;
        stationName = stations[stationIndex];
        return true;
    }

    private void setupWindow() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(stationName);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void setupStationContent() {
        TextView imageCaption = findViewById(R.id.station_image_caption);
        ImageView image = findViewById(R.id.station_image);
        servedLines = findViewById(R.id.served_lines);
        schematic = findViewById(R.id.station_schematic);

        imageCaption.setText(getString(R.string.station_image_caption, stationName));
        image.setContentDescription(getString(R.string.station_image_description, stationName));
        int imageResource = getResources().getIdentifier(
                "station_" + imageSlug(stationName), "drawable", getPackageName());
        image.setImageResource(imageResource != 0 ? imageResource : R.drawable.station_image_placeholder);

        addServedLineRows();
        addSchematicRows();
        findViewById(R.id.open_map).setOnClickListener(v ->
                startActivity(new Intent(this, MapActivity.class)));
    }

    private void addServedLineRows() {
        for (int lineIndex = 0; lineIndex < LINE_STATIONS.length; lineIndex++) {
            String[] stations = getResources().getStringArray(LINE_STATIONS[lineIndex]);
            int matchingIndex = indexOfStation(stations, stationName);
            if (matchingIndex < 0) continue;

            int lineColor = getColor(LINE_COLORS[lineIndex]);
            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = dp(8);
            card.setLayoutParams(cardParams);
            card.setCardBackgroundColor(getColor(R.color.colorSurface));
            card.setRadius(dp(12));
            card.setCardElevation(dp(1));

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(10), dp(10));

            View stripe = new View(this);
            stripe.setBackgroundColor(lineColor);
            LinearLayout.LayoutParams stripeParams = new LinearLayout.LayoutParams(dp(4), dp(42));
            stripeParams.setMarginEnd(dp(12));
            row.addView(stripe, stripeParams);

            LinearLayout labels = new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            TextView lineName = new TextView(this);
            lineName.setText(getString(LINE_LABELS[lineIndex]));
            lineName.setTextColor(getColor(R.color.colorOnSurface));
            lineName.setTextSize(14);
            lineName.setTypeface(null, android.graphics.Typeface.BOLD);
            TextView direction = new TextView(this);
            direction.setText(getString(R.string.station_direction, stations[0],
                    stations[stations.length - 1]));
            direction.setTextColor(getColor(R.color.colorOnSurface));
            direction.setTextSize(12);
            labels.addView(lineName);
            labels.addView(direction);
            row.addView(labels, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            MaterialButton departures = new MaterialButton(this, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            departures.setText(R.string.next_departures);
            departures.setTextSize(11);
            departures.setMinHeight(dp(40));
            departures.setInsetTop(0);
            departures.setInsetBottom(0);
            int departureLineId = lineIndex + 1;
            int departureStationId = matchingIndex;
            departures.setOnClickListener(v -> openDepartures(departureLineId, departureStationId));
            row.addView(departures);
            card.addView(row);
            servedLines.addView(card);
        }
    }

    private void addSchematicRows() {
        List<Integer> colors = new ArrayList<>();
        for (int i = 0; i < LINE_STATIONS.length; i++) {
            if (indexOfStation(getResources().getStringArray(LINE_STATIONS[i]), stationName) >= 0
                    && !colors.contains(LINE_COLORS[i])) {
                colors.add(LINE_COLORS[i]);
            }
        }
        for (int colorResource : colors) {
            LinearLayout track = new LinearLayout(this);
            track.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(36));

            View leftTrack = new View(this);
            leftTrack.setBackgroundColor(getColor(colorResource));
            track.addView(leftTrack, new LinearLayout.LayoutParams(0, dp(4), 1));

            View stop = new View(this);
            stop.setBackgroundResource(R.drawable.bg_station_schematic_stop);
            stop.setBackgroundTintList(ColorStateList.valueOf(getColor(colorResource)));
            LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(dp(16), dp(16));
            stopParams.setMargins(dp(8), 0, dp(8), 0);
            track.addView(stop, stopParams);

            View rightTrack = new View(this);
            rightTrack.setBackgroundColor(getColor(colorResource));
            track.addView(rightTrack, new LinearLayout.LayoutParams(0, dp(4), 1));
            schematic.addView(track, params);
        }
    }

    private void openDepartures(int lineId, int stationId) {
        Intent intent = new Intent(this, LiveV2Activity.class);
        intent.putExtra(EXTRA_LINE_ID, lineId);
        intent.putExtra(EXTRA_STATION_ID, stationId);
        startActivity(intent);
    }

    private int indexOfStation(String[] stations, String name) {
        String normalizedName = normalizeStation(name);
        for (int i = 0; i < stations.length; i++) {
            if (TextUtils.equals(normalizedName, normalizeStation(stations[i]))) return i;
        }
        return -1;
    }

    private String normalizeStation(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
    }

    private String imageSlug(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_|_$", "");
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
