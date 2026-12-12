package com.diasjoao.metrosultejo.ui.activity;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

public class LinesV2Activity extends AppCompatActivity {

    private static final int[][] LINE_STATION_RESOURCES = {
            {R.array.line_11_stations},
            {R.array.line_21_stations},
            {R.array.line_31_stations}
    };
    private static final int[] LINE_COLORS = {
            R.color.linha1, R.color.linha2, R.color.linha3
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_lines_v2);

        initViews();
        setupWindow();
        setupToolbar();
        setupStations();
        setupSelectors();
        ((AdView) findViewById(R.id.adView)).loadAd(new AdRequest.Builder().build());
    }

    private void initViews() {
        routeLineAccent = findViewById(R.id.route_line_accent);
        routeTitle = findViewById(R.id.route_title);
        stationCount = findViewById(R.id.station_count);
        stationsList = findViewById(R.id.stations_list);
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
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void setupSelectors() {
        selectedLine = Math.max(0, Math.min(getIntent().getIntExtra("lineId", 0), 2));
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
            button.setInsetTop(0);
            button.setInsetBottom(0);
            boolean selected = i == selectedLine;
            button.setBackgroundTintList(ColorStateList.valueOf(
                    selected ? color : getColor(R.color.colorSurface)));
            button.setTextColor(getColor(selected ? R.color.colorOnPrimary : R.color.line_chip_text));
            button.setStrokeColor(ColorStateList.valueOf(getColor(R.color.line_chip_border)));
            button.setIconTint(ColorStateList.valueOf(getColor(LINE_COLORS[i])));
            button.setElevation(getResources().getDimension(R.dimen.line_chip_elevation));
        }

        String[] stations = getResources().getStringArray(LINE_STATION_RESOURCES[selectedLine][0]);
        String origin = stations[0];
        String destination = stations[stations.length - 1];

        routeLineAccent.setBackgroundColor(color);
        routeTitle.setText(getString(R.string.redesigned_route, origin, destination));
        stationCount.setText(getResources().getQuantityString(
                R.plurals.redesigned_station_count, stations.length, stations.length));
        stationAdapter.submit(stations, color, selectedLine * 2 + 1);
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
                    .inflate(R.layout.item_redesigned_station, parent, false);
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
            holder.itemView.setOnClickListener(v -> {
                int clickedPosition = holder.getBindingAdapterPosition();
                if (clickedPosition == RecyclerView.NO_POSITION) return;
                Intent intent = new Intent(LinesV2Activity.this, StationActivity.class);
                intent.putExtra(StationActivity.EXTRA_LINE_ID, lineId);
                intent.putExtra(StationActivity.EXTRA_STATION_ID, clickedPosition);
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
    }

    private static final class StationViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final View connectorBefore;
        final View connectorAfter;
        final View dot;

        StationViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.station_name);
            connectorBefore = itemView.findViewById(R.id.station_connector_before);
            connectorAfter = itemView.findViewById(R.id.station_connector_after);
            dot = itemView.findViewById(R.id.station_dot);
        }
    }
}
