package com.diasjoao.metrosultejo.feature.tariffs;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.common.ui.ads.AdsManager;
import com.diasjoao.metrosultejo.data.tariffs.TariffRepository;
import com.diasjoao.metrosultejo.data.tariffs.TariffPriceFormatter;
import com.diasjoao.metrosultejo.data.tariffs.model.TariffCategory;
import com.diasjoao.metrosultejo.data.tariffs.model.Tariff;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;

import java.io.IOException;
import java.util.List;

public class TariffDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_TARIFF_INDEX = "TARIFF_SOURCE_INDEX";
    private static final String TAG = "TariffDetailsActivity";

    private TextView categoryBadge;
    private TextView title;
    private TextView price;
    private MaterialCardView eligibilityCard;
    private MaterialCardView sectionsCard;
    private TextView eligibilityText;
    private LinearLayout sections;
    private AdsManager ads;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_tariff_details);

        initViews();
        setupWindow();
        loadTariff();
        setupAds();
    }

    private void initViews() {
        categoryBadge = findViewById(R.id.category_badge);
        title = findViewById(R.id.tariff_title);
        price = findViewById(R.id.tariff_detail_price);
        eligibilityCard = findViewById(R.id.eligibility_card);
        sectionsCard = findViewById(R.id.detail_sections_card);
        eligibilityText = findViewById(R.id.eligibility_text);
        sections = findViewById(R.id.detail_sections);
    }

    private void setupWindow() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        final int toolbarBaseHeight = toolbar.getLayoutParams().height;

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            ViewGroup.LayoutParams layoutParams = toolbar.getLayoutParams();
            layoutParams.height = toolbarBaseHeight + bars.top;
            toolbar.setLayoutParams(layoutParams);
            toolbar.setPadding(bars.left, bars.top, bars.right, 0);
            view.setPadding(0, 0, 0, bars.bottom);
            return insets;
        });

        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void loadTariff() {
        int sourceIndex = getIntent().getIntExtra(EXTRA_TARIFF_INDEX, -1);
        if (sourceIndex < 0) {
            showLoadError(null);
            return;
        }

        try {
            List<Tariff> tariffs = TariffRepository.load(this);
            if (sourceIndex >= tariffs.size()) {
                showLoadError(null);
                return;
            }
            render(tariffs.get(sourceIndex));
        } catch (IOException | RuntimeException exception) {
            showLoadError(exception);
        }
    }

    private void render(Tariff tariff) {
        categoryBadge.setText(categoryLabel(tariff.getCategory()));
        title.setText(tariff.getTitle());
        price.setText(TariffPriceFormatter.format(tariff.getPrice()));

        if (hasText(tariff.getDescription())) {
            eligibilityText.setText(tariff.getDescription().trim());
            eligibilityCard.setVisibility(View.VISIBLE);
        } else {
            eligibilityCard.setVisibility(View.GONE);
        }

        boolean firstSection = true;
        firstSection = addSection(tariff.getDefinition(), R.string.tariffs_v2_definition,
                R.drawable.ic_info, firstSection);
        firstSection = addSection(tariff.getValidity(), R.string.tariffs_v2_validity,
                R.drawable.ic_clock, firstSection);
        firstSection = addSection(tariff.getAcquisition(), R.string.tariffs_v2_acquisition,
                R.drawable.ic_euro, firstSection);
        addSection(tariff.getSupport(), R.string.tariffs_v2_support,
                R.drawable.ic_credit_card, firstSection);
        if (sections.getChildCount() > 0) {
            View lastDivider = sections.getChildAt(sections.getChildCount() - 1)
                    .findViewById(R.id.section_bottom_divider);
            lastDivider.setVisibility(View.GONE);
        }
        sectionsCard.setVisibility(sections.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private boolean addSection(String content, int titleResource, int iconResource,
                               boolean expandByDefault) {
        if (!hasText(content)) return expandByDefault;

        View section = getLayoutInflater().inflate(
                R.layout.item_tariff_detail_section, sections, false);
        TextView sectionTitle = section.findViewById(R.id.section_title);
        TextView sectionContent = section.findViewById(R.id.section_content);
        ImageView sectionIcon = section.findViewById(R.id.section_icon);
        ImageView expandIcon = section.findViewById(R.id.section_expand_icon);
        View divider = section.findViewById(R.id.section_divider);
        View bottomDivider = section.findViewById(R.id.section_bottom_divider);
        View header = section.findViewById(R.id.section_header);

        sectionTitle.setText(titleResource);
        sectionContent.setText(content.trim());
        sectionIcon.setImageResource(iconResource);
        expandIcon.setImageResource(R.drawable.ic_expand_more);
        setSectionExpanded(sectionContent, divider, expandIcon, expandByDefault);
        header.setOnClickListener(v -> {
            boolean expanded = sectionContent.getVisibility() == View.VISIBLE;
            setSectionExpanded(sectionContent, divider, expandIcon, !expanded);
        });
        sections.addView(section);
        bottomDivider.setVisibility(View.VISIBLE);
        return false;
    }

    private void setSectionExpanded(View content, View divider, ImageView expandIcon,
                                    boolean expanded) {
        content.setVisibility(expanded ? View.VISIBLE : View.GONE);
        divider.setVisibility(expanded ? View.VISIBLE : View.GONE);
        expandIcon.setRotation(expanded ? 180f : 0f);
    }

    private int categoryLabel(TariffCategory category) {
        switch (category) {
            case PASSES:
                return R.string.tariffs_v2_category_pass;
            case COMPLEMENTOS:
                return R.string.tariffs_v2_category_complement;
            case NAVEGANTE:
                return R.string.tariffs_v2_category_navegante;
            case BILHETES:
            default:
                return R.string.tariffs_v2_category_tickets;
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private void showLoadError(Exception exception) {
        if (exception != null) {
            Log.e(TAG, "Failed to load tariff details", exception);
        }
        Toast.makeText(this, R.string.tariffs_v2_load_error, Toast.LENGTH_LONG).show();
        finish();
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
