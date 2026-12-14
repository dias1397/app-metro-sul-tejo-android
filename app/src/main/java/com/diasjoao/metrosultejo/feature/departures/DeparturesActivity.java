package com.diasjoao.metrosultejo.feature.departures;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.common.ui.ads.AdsManager;
import com.diasjoao.metrosultejo.data.schedule.model.Station;
import com.diasjoao.metrosultejo.data.schedule.ScheduleRepository;
import com.diasjoao.metrosultejo.feature.departures.UpcomingDeparturesAdapter;
import com.diasjoao.metrosultejo.feature.departures.DeparturesUi;
import com.diasjoao.metrosultejo.common.util.DateUtils;
import com.google.android.material.appbar.MaterialToolbar;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class DeparturesActivity extends AppCompatActivity {

    private static final int MAX_FOLLOWING_COLLAPSED = 5;
    private static final int[] LINE_NAMES = {
            R.string.line_11_name, R.string.line_12_name, R.string.line_21_name,
            R.string.line_22_name, R.string.line_31_name, R.string.line_32_name
    };
    private static final int[] LINE_STATIONS = {
            R.array.line_11_stations, R.array.line_12_stations, R.array.line_21_stations,
            R.array.line_22_stations, R.array.line_31_stations, R.array.line_32_stations
    };
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String STATE_LINE = "line";
    private static final String STATE_STATION = "station";
    private static final String STATE_FOLLOWING_EXPANDED = "following_expanded";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            refresh(false);
            // fire again at the start of the next minute
            handler.postDelayed(this, 60_000L - (System.currentTimeMillis() % 60_000L));
        }
    };

    private ScheduleRepository repository;
    private UpcomingDeparturesAdapter adapter;

    private AutoCompleteTextView dropdownLine, dropdownStation;
    private View lastRow, nextCard, followingCard, errorLayout;
    private RecyclerView recyclerView;
    private TextView lastTime, lastAgo, nextMinutes, nextMinutesUnit, nextTime;
    private View showMore;
    private TextView showMoreLabel;
    private View showMoreIcon;

    private int lineIndex;      // 0-based
    private int stationIndex;   // 0-based
    private boolean followingExpanded;

    private List<LocalDateTime> stationTimes = new ArrayList<>();
    private LocalDateTime timesValidUntil = LocalDateTime.MIN;

    private MaterialToolbar toolbar;
    private AdsManager ads;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_departures);

        repository = new ScheduleRepository(this);

        initViews();
        setupWindow();
        readInitialSelection(savedInstanceState);
        setupDropdowns();
        setupList();
        loadTimes();

        ads = new AdsManager(this, findViewById(R.id.ad_container),
                R.string.live_activity_banner_ad, this::updatePrivacyItem);
        ads.start();
    }

    private void updatePrivacyItem() {
        invalidateOptionsMenu();
    }

    // ---------- setup ----------

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        dropdownLine = findViewById(R.id.dropdown_line);
        dropdownStation = findViewById(R.id.dropdown_station);
        lastRow = findViewById(R.id.last_row);
        lastTime = findViewById(R.id.last_time);
        lastAgo = findViewById(R.id.last_ago);
        nextCard = findViewById(R.id.next_card);
        nextMinutes = findViewById(R.id.next_minutes);
        nextMinutesUnit = findViewById(R.id.next_minutes_unit);
        nextTime = findViewById(R.id.next_time);
        followingCard = findViewById(R.id.following_card);
        recyclerView = findViewById(R.id.recyclerView);
        showMore = findViewById(R.id.show_more);
        showMoreLabel = findViewById(R.id.show_more_label);
        showMoreIcon = findViewById(R.id.show_more_icon);
        errorLayout = findViewById(R.id.no_times_layout);
        showMore.setOnClickListener(v -> {
            followingExpanded = !followingExpanded;
            refresh(false);
        });
    }

    private void setupWindow() {
        final int toolbarBaseHeight = toolbar.getLayoutParams().height;   // actionBarSize in px

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            // The toolbar grows to sit behind the status bar, so the blue goes edge to edge
            ViewGroup.LayoutParams lp = toolbar.getLayoutParams();
            lp.height = toolbarBaseHeight + bars.top;
            toolbar.setLayoutParams(lp);
            toolbar.setPadding(bars.left, bars.top, bars.right, 0);

            // Content only needs the bottom inset (keeps the ad above the nav bar)
            v.setPadding(0, 0, 0, bars.bottom);
            return insets;
        });
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);

        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void readInitialSelection(Bundle saved) {
        if (saved != null) {
            lineIndex = saved.getInt(STATE_LINE);
            stationIndex = saved.getInt(STATE_STATION);
            followingExpanded = saved.getBoolean(STATE_FOLLOWING_EXPANDED);
        } else {
            Intent intent = getIntent();
            lineIndex = intent.getIntExtra("lineId", 1) - 1;
            stationIndex = intent.getIntExtra("stationId", 0);
        }
        lineIndex = Math.max(0, Math.min(lineIndex, LINE_NAMES.length - 1));
    }

    private void setupDropdowns() {
        String[] lineNames = new String[LINE_NAMES.length];
        for (int i = 0; i < lineNames.length; i++) lineNames[i] = getString(LINE_NAMES[i]);

        dropdownLine.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, lineNames));
        dropdownLine.setText(lineNames[lineIndex], false);
        bindStations();

        dropdownLine.setOnItemClickListener((parent, view, position, id) -> {
            if (position == lineIndex) return;
            lineIndex = position;
            stationIndex = 0;
            bindStations();
            onSelectionChanged();
        });
        dropdownStation.setOnItemClickListener((parent, view, position, id) -> {
            if (position == stationIndex) return;
            stationIndex = position;
            onSelectionChanged();
        });
    }

    private void bindStations() {
        String[] stations = getResources().getStringArray(LINE_STATIONS[lineIndex]);
        stationIndex = Math.max(0, Math.min(stationIndex, stations.length - 1));
        dropdownStation.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, stations));
        dropdownStation.setText(stations[stationIndex], false);
    }

    private void setupList() {
        adapter = new UpcomingDeparturesAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        recyclerView.setItemAnimator(null);   // avoids every row flashing on each minute update
    }

    // ---------- data ----------

    /** Reads the schedule for the current selection. Called on selection change and after 03:00. */
    private void loadTimes() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime serviceNow = now.minusHours(3);   // service day ends at 03:00
        int seasonId = DateUtils.getSeasonId(serviceNow);
        int dayId = DateUtils.getDayTypeId(serviceNow);

        Station station = repository.findStationBySeasonAndDayAndLineAndName(
                seasonId + 1, dayId, lineIndex + 1, stationIndex);

        timesValidUntil = now.plusDays(now.getHour() >= 3 ? 1 : 0).withHour(3).withMinute(0);

        if (station == null) {
            stationTimes = new ArrayList<>();
            return;
        }
        stationTimes = station.getConvertedTimes().stream()
                .filter(t -> t.isAfter(now.minusMinutes(DeparturesUi.LAST_WINDOW_MINUTES))
                        && t.isBefore(timesValidUntil))
                .collect(Collectors.toList());
    }

    private void onSelectionChanged() {
        followingExpanded = false;
        loadTimes();
        refresh(true);
        animateContentIn();
    }

    /** Recomputes minutes from the cached times. No file reading here. */
    private void refresh(boolean scrollToTop) {
        LocalDateTime now = LocalDateTime.now();
        if (!now.isBefore(timesValidUntil)) loadTimes();   // crossed 03:00 while open
        render(DeparturesUi.from(stationTimes, now), scrollToTop);
    }

    // ---------- UI ----------

    private void render(DeparturesUi ui, boolean scrollToTop) {
        boolean hasNext = ui.next != null;

        lastRow.setVisibility(ui.last != null ? View.VISIBLE : View.GONE);
        if (ui.last != null) {
            lastTime.setText(ui.last.time.format(TIME_FMT));
            lastAgo.setText(ui.last.minutes == 0
                    ? getString(R.string.live_left_now)
                    : getString(R.string.live_left_ago, ui.last.minutes));
        }

        nextCard.setVisibility(hasNext ? View.VISIBLE : View.GONE);
        boolean hasFollowing = hasNext && !ui.following.isEmpty();
        followingCard.setVisibility(hasFollowing ? View.VISIBLE : View.GONE);
        errorLayout.setVisibility(hasNext ? View.GONE : View.VISIBLE);

        if (hasNext) {
            nextTime.setText(ui.next.time.format(TIME_FMT));
            int minutesVisibility = ui.next.showBadge() ? View.VISIBLE : View.GONE;
            nextMinutes.setVisibility(minutesVisibility);
            nextMinutesUnit.setVisibility(minutesVisibility);
            nextMinutes.setText(String.valueOf(ui.next.minutes));
        }

        int shownCount = followingExpanded
                ? ui.following.size()
                : Math.min(MAX_FOLLOWING_COLLAPSED, ui.following.size());
        List<DeparturesUi.Row> shownFollowing =
                new ArrayList<>(ui.following.subList(0, shownCount));
        showMore.setVisibility(ui.following.size() > MAX_FOLLOWING_COLLAPSED
                ? View.VISIBLE : View.GONE);
        showMoreLabel.setText(followingExpanded
                ? R.string.live_show_less : R.string.live_show_all);
        showMoreIcon.setRotation(followingExpanded ? 180f : 0f);

        if (scrollToTop) {
            adapter.submitList(shownFollowing, () -> recyclerView.scrollToPosition(0));
        } else {
            adapter.submitList(shownFollowing);
        }
    }

    private void animateContentIn() {
        View[] content = {lastRow, nextCard, followingCard, errorLayout};
        for (View v : content) {
            v.animate().cancel();
            v.setAlpha(0f);
            v.animate().alpha(1f).setDuration(350).start();
        }
    }

    // ---------- lifecycle ----------

    @Override
    protected void onStart() {
        super.onStart();
        handler.post(tick);                 // refreshes now, then every minute
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacks(tick);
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

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_LINE, lineIndex);
        outState.putInt(STATE_STATION, stationIndex);
        outState.putBoolean(STATE_FOLLOWING_EXPANDED, followingExpanded);
    }
}