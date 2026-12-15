package com.diasjoao.metrosultejo.feature.lines;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.common.ui.FilterChipStyler;
import com.diasjoao.metrosultejo.common.ui.ads.AdsManager;
import com.diasjoao.metrosultejo.common.util.FavoriteRoutePreferences;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LinesActivity extends AppCompatActivity {

    private static final int[][] LINE_STATION_RESOURCES = {
            {R.array.line_11_stations},
            {R.array.line_21_stations},
            {R.array.line_31_stations}
    };
    private static final int[] ALL_LINE_STATION_RESOURCES = {
            R.array.line_11_stations, R.array.line_12_stations,
            R.array.line_21_stations, R.array.line_22_stations,
            R.array.line_31_stations, R.array.line_32_stations
    };
    private static final int[] LINE_COLORS = {
            R.color.linha1, R.color.linha2, R.color.linha3
    };
    private static final int[] ALL_LINE_COLORS = {
            R.color.linha1, R.color.linha1, R.color.linha2,
            R.color.linha2, R.color.linha3, R.color.linha3
    };
    private static final int[] LINE_BUTTON_IDS = {
            R.id.line_one, R.id.line_two, R.id.line_three
    };
    private View routeLineAccent;
    private TextView routeTitle;
    private TextView stationCount;
    private RecyclerView stationsList;
    private StationAdapter stationAdapter;

    private int selectedLine;
    private AdsManager ads;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_lines);

        initViews();
        setupWindow();
        setupToolbar();
        setupStations();
        setupSelectors();
        ads = new AdsManager(this, findViewById(R.id.ad_container),
                R.string.routes_activity_banner_ad, this::updatePrivacyItem);
        ads.start();
    }

    private void updatePrivacyItem() {
        invalidateOptionsMenu();
    }

    @Override
    protected void onPause() {
        if (ads != null) ads.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ads != null) ads.resume();
    }

    @Override
    protected void onDestroy() {
        if (ads != null) ads.destroy();
        super.onDestroy();
    }

    private void initViews() {
        routeLineAccent = findViewById(R.id.route_line_accent);
        routeTitle = findViewById(R.id.route_title);
        stationCount = findViewById(R.id.station_count);
        stationsList = findViewById(R.id.stations_list);
    }

    private void setupWindow() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        int toolbarBaseHeight = toolbar.getLayoutParams().height;
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            ViewGroup.LayoutParams toolbarParams = toolbar.getLayoutParams();
            toolbarParams.height = toolbarBaseHeight + bars.top;
            toolbar.setLayoutParams(toolbarParams);
            toolbar.setPadding(bars.left, bars.top, bars.right, 0);

            view.setPadding(0, 0, 0, bars.bottom);
            return insets;
        });
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void setupSelectors() {
        int initialLine = getIntent().hasExtra("lineId")
                ? getIntent().getIntExtra("lineId", 0)
                : FavoriteRoutePreferences.getLineGroupIndex(this);
        selectedLine = Math.max(0, Math.min(initialLine, 2));
        for (int i = 0; i < LINE_BUTTON_IDS.length; i++) {
            final int lineIndex = i;
            findViewById(LINE_BUTTON_IDS[i]).setOnClickListener(v -> {
                selectedLine = lineIndex;
                updateLine();
            });
        }
        updateLine();
    }

    private void setupStations() {
        stationAdapter = new StationAdapter();
        stationsList.setLayoutManager(new LinearLayoutManager(this));
        stationsList.setAdapter(stationAdapter);
    }

    private void updateLine() {
        int color = getColor(LINE_COLORS[selectedLine]);
        for (int i = 0; i < LINE_BUTTON_IDS.length; i++) {
            MaterialButton button = findViewById(LINE_BUTTON_IDS[i]);
            boolean selected = i == selectedLine;
            FilterChipStyler.apply(this, button, selected, LINE_COLORS[i], LINE_COLORS[i]);
        }

        String[] stations = getResources().getStringArray(LINE_STATION_RESOURCES[selectedLine][0]);
        String origin = stations[0];
        String destination = stations[stations.length - 1];

        routeLineAccent.setBackgroundColor(color);
        routeTitle.setText(getString(R.string.line_route, origin, destination));
        stationCount.setText(getResources().getQuantityString(
                R.plurals.line_station_count, stations.length, stations.length));
        stationAdapter.submit(stations, color, selectedLine * 2 + 1);
    }

    private static final class StationViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final View connectorBefore;
        final View connectorAfter;
        final View dot;
        final ViewGroup interchanges;
        final View separator;

        StationViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.station_name);
            connectorBefore = itemView.findViewById(R.id.station_connector_before);
            connectorAfter = itemView.findViewById(R.id.station_connector_after);
            dot = itemView.findViewById(R.id.station_dot);
            interchanges = itemView.findViewById(R.id.station_interchanges);
            separator = itemView.findViewById(R.id.station_separator);
        }
    }

    private final class StationAdapter extends RecyclerView.Adapter<StationViewHolder> {
        private String[] stations = new String[0];
        private int lineColor;
        private int lineId;

        void submit(String[] stations, int lineColor, int lineId) {
            this.stations = stations;
            this.lineColor = lineColor;
            this.lineId = lineId;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public StationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_line_station, parent, false);
            return new StationViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull StationViewHolder holder, int position) {
            String station = stations[position];
            holder.name.setText(station);
            boolean isFirst = position == 0;
            boolean isLast = position == stations.length - 1;
            holder.connectorBefore.setBackgroundColor(lineColor);
            holder.connectorAfter.setBackgroundColor(lineColor);
            holder.connectorBefore.setVisibility(isFirst ? View.INVISIBLE : View.VISIBLE);
            holder.connectorAfter.setVisibility(isLast ? View.INVISIBLE : View.VISIBLE);
            holder.separator.setVisibility(isLast ? View.INVISIBLE : View.VISIBLE);

            int dotSize = dp(isFirst || isLast ? 18 : 14);
            ViewGroup.LayoutParams dotLayout = holder.dot.getLayoutParams();
            dotLayout.width = dotSize;
            dotLayout.height = dotSize;
            holder.dot.setLayoutParams(dotLayout);

            GradientDrawable dotDrawable = new GradientDrawable();
            dotDrawable.setShape(GradientDrawable.OVAL);
            dotDrawable.setColor(Color.WHITE);
            dotDrawable.setStroke(dp(isFirst || isLast ? 3 : 2), lineColor);
            holder.dot.setBackground(dotDrawable);
            bindInterchangeMarkers(holder.interchanges, station, lineColor);
            holder.itemView.setOnClickListener(v -> {
                int clickedPosition = holder.getBindingAdapterPosition();
                if (clickedPosition == RecyclerView.NO_POSITION) return;
                Intent intent = new Intent(LinesActivity.this, StationDetailsActivity.class);
                intent.putExtra(StationDetailsActivity.EXTRA_LINE_ID, lineId);
                intent.putExtra(StationDetailsActivity.EXTRA_STATION_ID, clickedPosition);
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return stations.length;
        }

        private int dp(int value) {
            return Math.round(value * getResources().getDisplayMetrics().density);
        }

        private void bindInterchangeMarkers(ViewGroup container, String station, int activeLineColor) {
            container.removeAllViews();
            List<Integer> interchangeColors = new ArrayList<>();
            String canonicalName = canonicalStationName(station);

            for (int i = 0; i < ALL_LINE_STATION_RESOURCES.length; i++) {
                int candidateColor = getColor(ALL_LINE_COLORS[i]);
                if (candidateColor == activeLineColor || interchangeColors.contains(candidateColor))
                    continue;

                String[] lineStations = getResources().getStringArray(ALL_LINE_STATION_RESOURCES[i]);
                for (String lineStation : lineStations) {
                    if (canonicalName.equals(canonicalStationName(lineStation))) {
                        interchangeColors.add(candidateColor);
                        break;
                    }
                }
            }

            for (int interchangeColor : interchangeColors) {
                View marker = new View(container.getContext());
                GradientDrawable markerDrawable = new GradientDrawable();
                markerDrawable.setShape(GradientDrawable.OVAL);
                markerDrawable.setColor(interchangeColor);
                marker.setBackground(markerDrawable);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(7), dp(7));
                params.setMarginEnd(dp(3));
                container.addView(marker, params);
            }
            container.setVisibility(interchangeColors.isEmpty() ? View.GONE : View.VISIBLE);
        }

        private String canonicalStationName(String station) {
            String normalized = Normalizer.normalize(station, Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "")
                    .toLowerCase(Locale.ROOT)
                    .replaceAll("[^a-z0-9]", "");
            return switch (normalized) {
                case "stamaro" -> "santoamaro";
                case "sjoaobaptista" -> "saojoaobatista";
                case "montedecaparica" -> "montedacaparica";
                default -> normalized;
            };
        }
    }
}
