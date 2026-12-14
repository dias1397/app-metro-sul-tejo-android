package com.diasjoao.metrosultejo.feature.schedule;

import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.common.ui.ads.AnchoredBannerAd;
import com.diasjoao.metrosultejo.data.schedule.model.Station;
import com.diasjoao.metrosultejo.data.schedule.ScheduleRepository;
import com.diasjoao.metrosultejo.feature.schedule.TimetableStationAdapter;
import com.diasjoao.metrosultejo.feature.schedule.TimetableScrollSynchronizer;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.switchmaterial.SwitchMaterial;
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

    private MaterialButton[] dayButtons;
    private MaterialButtonToggleGroup dayToggleGroup;
    private LinearLayout filterControls;
    private LinearLayout filterOptionsRow;
    private LinearLayout seasonPicker;
    private SwitchMaterial seasonSwitch;
    private TextView summerLabel;
    private TextView winterLabel;
    private TextInputLayout lineInputLayout;
    private AutoCompleteTextView lineDropdown;
    private TextView emptyMessage;
    private ProgressBar progressBar;
    private RecyclerView timetable;
    private AdView adView;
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
        dayToggleGroup = findViewById(R.id.day_toggle_group);
        filterControls = findViewById(R.id.filter_controls);
        filterOptionsRow = findViewById(R.id.filter_options_row);
        seasonPicker = findViewById(R.id.season_picker);
        dayButtons = new MaterialButton[]{
                findViewById(R.id.day_weekdays),
                findViewById(R.id.day_saturday),
                findViewById(R.id.day_sunday)
        };
        seasonSwitch = findViewById(R.id.season_switch);
        summerLabel = findViewById(R.id.summer_label);
        winterLabel = findViewById(R.id.winter_label);
        lineInputLayout = findViewById(R.id.line_input_layout);
        lineDropdown = findViewById(R.id.dropdown_line);
        emptyMessage = findViewById(R.id.empty_message);
        progressBar = findViewById(R.id.progress_bar);
        timetable = findViewById(R.id.timetable);
        adView = findViewById(R.id.adView);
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
            loadSchedule();
        });

        dayToggleGroup.setSingleSelection(true);
        dayToggleGroup.setSelectionRequired(true);
        dayToggleGroup.check(R.id.day_weekdays);
        dayToggleGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                selectedDayId = checkedId == R.id.day_saturday ? 2
                        : checkedId == R.id.day_sunday ? 3 : 1;
                updateDayButtons();
                loadSchedule();
            }
        });

        seasonSwitch.setChecked(selectedSeasonId == 2);
        seasonSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            selectedSeasonId = isChecked ? 2 : 1;
            updateSeasonLabels();
            loadSchedule();
        });
        filterOptionsRow.addOnLayoutChangeListener((view, left, top, right, bottom,
                                                    oldLeft, oldTop, oldRight, oldBottom) ->
                updateFilterPickerLayout(right - left));
        filterControls.addOnLayoutChangeListener((view, left, top, right, bottom,
                                                  oldLeft, oldTop, oldRight, oldBottom) ->
                updateFilterControlsLayout());

        updateDayButtons();
        updateSeasonLabels();
    }

    private void updateFilterControlsLayout() {
        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        boolean horizontal = filterControls.getOrientation() == LinearLayout.HORIZONTAL;
        if (landscape != horizontal) {
            filterControls.setOrientation(landscape ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        }

        LinearLayout.LayoutParams lineParams =
                (LinearLayout.LayoutParams) lineInputLayout.getLayoutParams();
        LinearLayout.LayoutParams optionsParams =
                (LinearLayout.LayoutParams) filterOptionsRow.getLayoutParams();
        if (landscape) {
            lineParams.width = 0;
            lineParams.weight = 1;
            lineParams.setMargins(0, 0, dp(12), 0);
            optionsParams.width = ViewGroup.LayoutParams.WRAP_CONTENT;
            optionsParams.weight = 0;
            optionsParams.setMargins(0, 0, 0, 0);
        } else {
            lineParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lineParams.weight = 0;
            lineParams.setMargins(0, 0, 0, 0);
            optionsParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
            optionsParams.weight = 0;
            optionsParams.setMargins(0, dp(8), 0, 0);
        }
        lineInputLayout.setLayoutParams(lineParams);
        filterOptionsRow.setLayoutParams(optionsParams);
        updateFilterPickerLayout(filterOptionsRow.getMeasuredWidth());
    }

    private void updateFilterPickerLayout(int rowWidthPx) {
        int sideBySideWidth = dayToggleGroup.getMeasuredWidth()
                + seasonPicker.getMeasuredWidth() + dp(16);
        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        boolean stackPickers = !landscape && rowWidthPx < sideBySideWidth;
        boolean currentlyStacked = filterOptionsRow.getOrientation() == LinearLayout.VERTICAL;
        if (stackPickers == currentlyStacked) return;

        filterOptionsRow.setOrientation(stackPickers ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        filterOptionsRow.setGravity(stackPickers ? Gravity.CENTER_HORIZONTAL : Gravity.CENTER_VERTICAL);

        LinearLayout.LayoutParams dayParams = (LinearLayout.LayoutParams) dayToggleGroup.getLayoutParams();
        LinearLayout.LayoutParams seasonParams = (LinearLayout.LayoutParams) seasonPicker.getLayoutParams();
        dayParams.width = ViewGroup.LayoutParams.WRAP_CONTENT;
        dayParams.weight = 0;
        seasonParams.width = ViewGroup.LayoutParams.WRAP_CONTENT;
        seasonParams.weight = 0;
        if (stackPickers) {
            dayParams.setMargins(0, 0, 0, 0);

            seasonParams.setMargins(0, dp(8), 0, 0);
            seasonPicker.setGravity(Gravity.CENTER);
        } else {
            dayParams.setMargins(0, 0, dp(8), 0);

            seasonParams.setMargins(dp(8), 0, 0, 0);
            seasonPicker.setGravity(Gravity.CENTER_VERTICAL);
        }
        dayToggleGroup.setLayoutParams(dayParams);
        seasonPicker.setLayoutParams(seasonParams);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void setupTimetable() {
        scrollSync = new TimetableScrollSynchronizer();
        scheduleAdapter = new TimetableStationAdapter(scrollSync);
        timetable.setLayoutManager(new LinearLayoutManager(this));
        timetable.setAdapter(scheduleAdapter);
    }

    private void setupAds() {
        MobileAds.initialize(this, status -> { });
        AnchoredBannerAd.load(this, adView);
    }

    private void updateDayButtons() {
        for (int i = 0; i < dayButtons.length; i++) {
            styleButton(dayButtons[i], selectedDayId == i + 1, R.color.colorPrimary);
        }
    }

    private void updateSeasonLabels() {
        summerLabel.setTextColor(getColor(selectedSeasonId == 1
                ? R.color.colorPrimary : R.color.colorOnSurface));
        summerLabel.setTypeface(null, selectedSeasonId == 1
                ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        winterLabel.setTextColor(getColor(selectedSeasonId == 2
                ? R.color.colorPrimary : R.color.colorOnSurface));
        winterLabel.setTypeface(null, selectedSeasonId == 2
                ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }

    private void styleButton(MaterialButton button, boolean selected, int selectedColor) {
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setInsetLeft(0);
        button.setInsetRight(0);
        button.setBackgroundTintList(ColorStateList.valueOf(
                getColor(selected ? selectedColor : R.color.colorSurface)));
        button.setTextColor(getColor(selected ? R.color.colorOnPrimary : R.color.line_chip_text));
        button.setStrokeColor(ColorStateList.valueOf(getColor(R.color.line_chip_border)));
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
        adView.destroy();
        super.onDestroy();
    }
}
