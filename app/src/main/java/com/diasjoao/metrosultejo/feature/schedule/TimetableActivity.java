package com.diasjoao.metrosultejo.feature.schedule;

import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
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
import com.diasjoao.metrosultejo.data.schedule.model.Station;
import com.diasjoao.metrosultejo.data.schedule.ScheduleRepository;
import com.diasjoao.metrosultejo.feature.schedule.TimetableStationAdapter;
import com.diasjoao.metrosultejo.feature.schedule.TimetableScrollSynchronizer;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TimetableActivity extends AppCompatActivity {

    private static final int[] LINE_COLORS = {
            R.color.linha1, R.color.linha1, R.color.linha2,
            R.color.linha2, R.color.linha3, R.color.linha3
    };

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private int selectedSeasonId = 1;
    private int selectedDayId = 1;
    private int selectedLineId = 1;
    private int requestId;

    private TextInputLayout lineInputLayout;
    private AutoCompleteTextView lineDropdown;
    private TextView selectedFilterSummary;
    private TextView emptyMessage;
    private ProgressBar progressBar;
    private RecyclerView timetable;
    private AdsManager ads;
    private TimetableStationAdapter scheduleAdapter;
    private TimetableScrollSynchronizer scrollSync;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_timetable);

        selectedSeasonId = getIntent().getIntExtra("seasonId", 1);
        initViews();
        setupWindow();
        setupToolbar();
        setupFilters();
        setupTimetable();
        setupAds();
        loadSchedule();
    }

    private void initViews() {
        lineInputLayout = findViewById(R.id.line_input_layout);
        lineDropdown = findViewById(R.id.dropdown_line);
        selectedFilterSummary = findViewById(R.id.selected_filter_summary);
        emptyMessage = findViewById(R.id.empty_message);
        progressBar = findViewById(R.id.progress_bar);
        timetable = findViewById(R.id.timetable);
    }

    private void setupWindow() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        int toolbarBaseHeight = toolbar.getLayoutParams().height;
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            ViewGroup.LayoutParams params = toolbar.getLayoutParams();
            params.height = toolbarBaseHeight + bars.top;
            toolbar.setLayoutParams(params);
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

    private void setupFilters() {
        selectedSeasonId = selectedSeasonId == 2 ? 2 : 1;

        String[] lineNames = {
                getString(R.string.line_11_name), getString(R.string.line_12_name),
                getString(R.string.line_21_name), getString(R.string.line_22_name),
                getString(R.string.line_31_name), getString(R.string.line_32_name)
        };
        lineDropdown.setAdapter(new ArrayAdapter<>(
                this, android.R.layout.simple_list_item_1, lineNames));
        lineDropdown.setText(lineNames[0], false);
        lineDropdown.setOnItemClickListener((parent, view, position, id) -> {
            selectedLineId = position + 1;
            updateFilterSummary();
            loadSchedule();
        });
        findViewById(R.id.schedule_filters_button).setOnClickListener(v -> showFilterDialog());
        updateFilterSummary();
    }

    private void showFilterDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_schedule_filters, null);
        MaterialButtonToggleGroup dayGroup = dialogView.findViewById(R.id.schedule_day_filter);
        MaterialButtonToggleGroup seasonGroup = dialogView.findViewById(R.id.schedule_season_filter);
        dayGroup.check(dayFilterButtonId(selectedDayId));
        seasonGroup.check(selectedSeasonId == 2 ? R.id.filter_winter : R.id.filter_summer);
        updateFilterButtonStyles(dayGroup, dayGroup.getCheckedButtonId());
        updateFilterButtonStyles(seasonGroup, seasonGroup.getCheckedButtonId());
        dayGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) updateFilterButtonStyles(group, checkedId);
        });
        seasonGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) updateFilterButtonStyles(group, checkedId);
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.schedule_filters)
                .setView(dialogView)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.schedule_apply_filters, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    int dayId = dayIdFromButton(dayGroup.getCheckedButtonId());
                    int seasonId = seasonGroup.getCheckedButtonId() == R.id.filter_winter ? 2 : 1;
                    boolean changed = selectedDayId != dayId || selectedSeasonId != seasonId;
                    selectedDayId = dayId;
                    selectedSeasonId = seasonId;
                    updateFilterSummary();
                    dialog.dismiss();
                    if (changed) loadSchedule();
                }));
        dialog.show();
    }

    private int dayFilterButtonId(int dayId) {
        return switch (dayId) {
            case 2 -> R.id.filter_saturday;
            case 3 -> R.id.filter_sunday;
            default -> R.id.filter_weekdays;
        };
    }

    private int dayIdFromButton(int buttonId) {
        if (buttonId == R.id.filter_saturday) return 2;
        if (buttonId == R.id.filter_sunday) return 3;
        return 1;
    }

    private void updateFilterButtonStyles(MaterialButtonToggleGroup group, int checkedId) {
        for (int i = 0; i < group.getChildCount(); i++) {
            MaterialButton button = (MaterialButton) group.getChildAt(i);
            FilterChipStyler.apply(this, button, button.getId() == checkedId,
                    R.color.colorPrimary, R.color.colorPrimary);
        }
    }

    private void updateFilterSummary() {
        int dayLabel = switch (selectedDayId) {
            case 2 -> R.string.schedule_saturday;
            case 3 -> R.string.schedule_sunday;
            default -> R.string.schedule_weekdays;
        };
        int seasonLabel = selectedSeasonId == 2 ? R.string.winter : R.string.summer;
        String day = getString(dayLabel);
        String season = getString(seasonLabel);
        String summary = getString(R.string.schedule_filter_summary, day, season);
        SpannableString styledSummary = new SpannableString(summary);
        int dayStart = summary.indexOf(day);
        int seasonStart = summary.indexOf(season, dayStart + day.length());
        styledSummary.setSpan(new StyleSpan(Typeface.BOLD), dayStart,
                dayStart + day.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styledSummary.setSpan(new StyleSpan(Typeface.BOLD), seasonStart,
                seasonStart + season.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        selectedFilterSummary.setText(styledSummary);
    }

    private void setupTimetable() {
        scrollSync = new TimetableScrollSynchronizer();
        scheduleAdapter = new TimetableStationAdapter(scrollSync);
        timetable.setLayoutManager(new LinearLayoutManager(this));
        timetable.setAdapter(scheduleAdapter);
    }

    private void setupAds() {
        ads = new AdsManager(this, findViewById(R.id.ad_container),
                R.string.schedule_activity_banner_ad, this::updatePrivacyItem);
        ads.start();
    }

    private void updatePrivacyItem() {
        invalidateOptionsMenu();
    }

    private void loadSchedule() {
        int currentRequest = ++requestId;
        int seasonId = selectedSeasonId;
        int dayId = selectedDayId;
        int lineId = selectedLineId;
        setLoading(true);

        executor.execute(() -> {
            List<Station> stations = new ScheduleRepository(getApplicationContext())
                    .findStationsBySeasonAndDayAndLine(seasonId, dayId, lineId);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || currentRequest != requestId) return;
                setLoading(false);
                if (stations == null || stations.isEmpty()) {
                    showEmptyState();
                    return;
                }
                showSchedule(stations);
            });
        });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        timetable.setVisibility(loading ? View.GONE : View.VISIBLE);
        emptyMessage.setVisibility(View.GONE);
    }

    private void showEmptyState() {
        timetable.setVisibility(View.GONE);
        emptyMessage.setVisibility(View.VISIBLE);
        scheduleAdapter.submitStations(Collections.emptyList(), getColor(LINE_COLORS[selectedLineId - 1]));
    }

    private void showSchedule(List<Station> stations) {
        scheduleAdapter.submitStations(stations, getColor(LINE_COLORS[selectedLineId - 1]));
        timetable.setVisibility(View.VISIBLE);
        emptyMessage.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        if (ads != null) ads.destroy();
        super.onDestroy();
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
}
