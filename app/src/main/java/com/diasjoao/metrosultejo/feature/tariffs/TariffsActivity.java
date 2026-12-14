package com.diasjoao.metrosultejo.feature.tariffs;

import android.os.Bundle;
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
import com.diasjoao.metrosultejo.common.ui.ads.AnchoredBannerAd;
import com.diasjoao.metrosultejo.data.tariffs.TariffRepository;
import com.diasjoao.metrosultejo.data.tariffs.model.TariffCategory;
import com.diasjoao.metrosultejo.data.tariffs.model.Tariff;
import com.diasjoao.metrosultejo.feature.tariffs.TariffAdapter;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;
import java.util.List;

public class TariffsActivity extends AppCompatActivity {

    private final List<Tariff> tariffs = new ArrayList<>();
    private TariffAdapter adapter;
    private TextView[] filters;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_tariffs);

        setupWindow();
        loadTariffs();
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
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    private void setupRecycler() {
        RecyclerView recyclerView = findViewById(R.id.tariffs_recycler);
        adapter = new TariffAdapter(this, tariffs);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        recyclerView.setItemAnimator(null);
    }

    private void setupFilters() {
        filters = new TextView[]{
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
    }

    private void bindFilter(TextView filter, TariffCategory category) {
        filter.setOnClickListener(v -> {
            selectFilter(filter);
            adapter.setCategory(category);
        });
    }

    private void selectFilter(TextView selected) {
        for (TextView filter : filters) {
            boolean isSelected = filter == selected;
            filter.setBackgroundResource(isSelected
                    ? R.drawable.shape_tariff_filter_selected
                    : R.drawable.shape_tariff_filter);
            filter.setTextColor(isSelected
                    ? getResources().getColor(R.color.White, getTheme())
                    : getResources().getColor(R.color.colorOnSurface, getTheme()));
        }
    }

    private void setupAds() {
        MobileAds.initialize(this, initializationStatus -> {});
        AdView adView = findViewById(R.id.adView);
        AnchoredBannerAd.load(this, adView);
    }
}
