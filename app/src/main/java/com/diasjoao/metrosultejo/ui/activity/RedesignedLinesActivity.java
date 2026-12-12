package com.diasjoao.metrosultejo.ui.activity;

import android.content.Intent;
import android.content.res.ColorStateList;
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
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;

public class RedesignedLinesActivity extends AppCompatActivity {

    private static final int[][] LINE_STATION_RESOURCES = {
            {R.array.line_11_stations, R.array.line_12_stations},
            {R.array.line_21_stations, R.array.line_22_stations},
            {R.array.line_31_stations, R.array.line_32_stations}
    };
    private static final int[] LINE_COLORS = {
            R.color.linha1, R.color.linha2, R.color.linha3
    };
    private static final int[] LINE_BUTTON_IDS = {
            R.id.line_one, R.id.line_two, R.id.line_three
    };
    private static final int[] DIRECTION_BUTTON_IDS = {
            R.id.direction_forward, R.id.direction_reverse
    };

    private MaterialButtonToggleGroup lineSelector;
    private MaterialButtonToggleGroup directionSelector;
    private MaterialButton forwardButton;
    private MaterialButton reverseButton;
    private MaterialCardView routeCard;
    private TextView routeTitle;
    private TextView stationCount;
    private RecyclerView stationsList;
    private StationAdapter stationAdapter;

    private int selectedLine;
    private int selectedDirection;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_redesigned_lines);

        initViews();
        setupWindow();
        setupToolbar();
        setupStations();
        setupSelectors();
        ((AdView) findViewById(R.id.adView)).loadAd(new AdRequest.Builder().build());
    }

    private void initViews() {
        lineSelector = findViewById(R.id.line_selector);
        directionSelector = findViewById(R.id.direction_selector);
        forwardButton = findViewById(R.id.direction_forward);
        reverseButton = findViewById(R.id.direction_reverse);
        routeCard = findViewById(R.id.route_card);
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
        selectedDirection = 0;
        lineSelector.check(LINE_BUTTON_IDS[selectedLine]);
        directionSelector.check(DIRECTION_BUTTON_IDS[selectedDirection]);

        lineSelector.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            selectedLine = lineIndexForButton(checkedId);
            updateLine();
        });
        directionSelector.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            selectedDirection = checkedId == R.id.direction_reverse ? 1 : 0;
            updateLine();
        });
        updateLine();
    }

    private int lineIndexForButton(int buttonId) {
        for (int i = 0; i < LINE_BUTTON_IDS.length; i++) {
            if (LINE_BUTTON_IDS[i] == buttonId) return i;
        }
        return 0;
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
            button.setBackgroundTintList(ColorStateList.valueOf(
                    selected ? color : getColor(R.color.colorSurface)));
            button.setTextColor(getColor(selected ? R.color.colorOnPrimary : R.color.colorOnSurface));
        }

        String[] stations = getResources().getStringArray(
                LINE_STATION_RESOURCES[selectedLine][selectedDirection]);
        String origin = stations[0];
        String destination = stations[stations.length - 1];
        forwardButton.setText(selectedDirection == 0 ? origin + "  →  " + destination
                : getForwardRoute()[0] + "  →  " + getForwardRoute()[1]);
        reverseButton.setText(selectedDirection == 1 ? origin + "  →  " + destination
                : getReverseRoute()[0] + "  →  " + getReverseRoute()[1]);

        routeCard.setStrokeColor(color);
        routeTitle.setText(getString(R.string.redesigned_route, origin, destination));
        stationCount.setText(getResources().getQuantityString(
                R.plurals.redesigned_station_count, stations.length, stations.length));
        stationAdapter.submit(stations, color, selectedLine * 2 + selectedDirection + 1);
    }

    private String[] getForwardRoute() {
        String[] stations = getResources().getStringArray(LINE_STATION_RESOURCES[selectedLine][0]);
        return new String[]{stations[0], stations[stations.length - 1]};
    }

    private String[] getReverseRoute() {
        String[] stations = getResources().getStringArray(LINE_STATION_RESOURCES[selectedLine][1]);
        return new String[]{stations[0], stations[stations.length - 1]};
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
            holder.connector.setBackgroundColor(lineColor);
            holder.dot.setBackgroundTintList(ColorStateList.valueOf(lineColor));
            holder.connector.setVisibility(position == stations.length - 1 ? View.INVISIBLE : View.VISIBLE);
            holder.itemView.setOnClickListener(v -> {
                int clickedPosition = holder.getBindingAdapterPosition();
                if (clickedPosition == RecyclerView.NO_POSITION) return;
                Intent intent = new Intent(RedesignedLinesActivity.this, StationActivity.class);
                intent.putExtra(StationActivity.EXTRA_LINE_ID, lineId);
                intent.putExtra(StationActivity.EXTRA_STATION_ID, clickedPosition);
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return stations.length;
        }
    }

    private static final class StationViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final View connector;
        final View dot;

        StationViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.station_name);
            connector = itemView.findViewById(R.id.station_connector);
            dot = itemView.findViewById(R.id.station_dot);
        }
    }
}
