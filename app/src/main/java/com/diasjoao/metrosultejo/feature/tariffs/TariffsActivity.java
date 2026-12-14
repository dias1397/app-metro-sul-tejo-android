package com.diasjoao.metrosultejo.feature.tariffs;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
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
import com.diasjoao.metrosultejo.common.ui.FilterChipStyler;
import com.diasjoao.metrosultejo.common.ui.ads.AdsManager;
import com.diasjoao.metrosultejo.data.tariffs.TariffRepository;
import com.diasjoao.metrosultejo.data.tariffs.model.TariffCategory;
import com.diasjoao.metrosultejo.data.tariffs.model.Tariff;
import com.diasjoao.metrosultejo.feature.tariffs.TariffAdapter;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class TariffsActivity extends AppCompatActivity {

    private static final String TAG = "TariffsActivity";
    private final List<Tariff> tariffs = new ArrayList<>();
    private TariffAdapter adapter;
    private MaterialButton[] filters;
    private TextView emptyState;
    private boolean loadFailed;
    private AdsManager ads;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_tariffs);

        setupWindow();
        loadTariffs();
        emptyState = findViewById(R.id.tariffs_empty_state);
        setupFilters();
        setupRecycler();
        setupAds();
    }

    private void setupWindow() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarBaseHeight = toolbar.getLayoutParams().height;

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            ViewGroup.LayoutParams layoutParams = toolbar.getLayoutParams();
            layoutParams.height = toolbarBaseHeight + bars.top;
            toolbar.setLayoutParams(layoutParams);
            toolbar.setPadding(bars.left, bars.top, bars.right, 0);
            v.setPadding(0, 0, 0, bars.bottom);
            return insets;
        });
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);

        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void loadTariffs() {
        try {
            tariffs.clear();
            tariffs.addAll(TariffRepository.load(this));
        } catch (IOException | RuntimeException exception) {
            loadFailed = true;
            Log.e(TAG, "Failed to load tariffs", exception);
        }
    }

    private void setupRecycler() {
        RecyclerView recyclerView = findViewById(R.id.tariffs_recycler);
        adapter = new TariffAdapter(this, tariffs);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        recyclerView.setItemAnimator(null);
        updateEmptyState();
    }

    private void setupFilters() {
        filters = new MaterialButton[]{
                findViewById(R.id.filter_all),
                findViewById(R.id.filter_tickets),
                findViewById(R.id.filter_passes),
                findViewById(R.id.filter_complements),
                findViewById(R.id.filter_navegante)
        };

        bindFilter(filters[0], null);
        bindFilter(filters[1], TariffCategory.BILHETES);
        bindFilter(filters[2], TariffCategory.PASSES);
        bindFilter(filters[3], TariffCategory.COMPLEMENTOS);
        bindFilter(filters[4], TariffCategory.NAVEGANTE);
        selectFilter(filters[0]);
    }

    private void bindFilter(MaterialButton filter, TariffCategory category) {
        filter.setOnClickListener(v -> {
            selectFilter(filter);
            adapter.setCategory(category);
            updateEmptyState();
        });
    }

    private void updateEmptyState() {
        if (loadFailed) {
            emptyState.setText(R.string.tariffs_v2_load_error);
            emptyState.setVisibility(View.VISIBLE);
            return;
        }

        if (tariffs.isEmpty()) {
            emptyState.setText(R.string.tariffs_v2_empty);
            emptyState.setVisibility(View.VISIBLE);
            return;
        }

        if (adapter.getItemCount() == 0) {
            emptyState.setText(R.string.tariffs_v2_filter_empty);
            emptyState.setVisibility(View.VISIBLE);
            return;
        }

        emptyState.setVisibility(View.GONE);
    }

    private void selectFilter(MaterialButton selected) {
        for (MaterialButton filter : filters) {
            boolean isSelected = filter == selected;
            FilterChipStyler.apply(
                    this, filter, isSelected, R.color.colorPrimary, R.color.colorPrimary);
        }
    }

    private void setupAds() {
        ads = new AdsManager(this, findViewById(R.id.ad_container),
                R.string.tariff_activity_banner_ad, this::updatePrivacyItem);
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
}
