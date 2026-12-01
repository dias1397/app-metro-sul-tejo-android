package com.diasjoao.metrosultejo.ui.activity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.model.News;
import com.diasjoao.metrosultejo.ui.adapter.NewsAdapter;
import com.diasjoao.metrosultejo.util.NetworkUtils;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.navigation.NavigationView;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainV2Activity extends AppCompatActivity {

    // Default selection for the next-departure card.
    // Temporary: will be replaced by the user's favourite line/station (future feature).
    private static final int DEFAULT_LINE_INDEX = 0;      // Corroios ⟷ Cacilhas
    private static final int DEFAULT_STATION_INDEX = 0;   // Corroios

    private static final String PREFS_NAME = "settings";
    private static final String THEME_KEY = "theme_mode";
    private static final String NEWS_URL = "https://www.mts.pt/category/noticias/";
    private static final int MAX_NEWS = 15;

    private enum NewsState { LOADING, CONTENT, ERROR }

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private MaterialToolbar toolbar;

    private MaterialCardView nextCard;
    private android.widget.TextView nextStation, nextLine, nextMinutes, nextTime;
    private android.widget.TextView chip1, chip2, chip3;

    private RecyclerView newsRecyclerView;
    private View newsProgressBar, noNewsLayout;
    private AdView adBannerView;

    private final List<News> newsItems = new ArrayList<>();
    private NewsAdapter newsAdapter;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        applySavedTheme();
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main_v2);

        initViews();
        setupWindow();
        setupDrawer();
        setupShortcuts();
        setupNextDepartureCard();
        setupNews();
        setupAds();
        setupBackNavigation();

        loadNews();
    }

    // ---------- setup ----------

    private void applySavedTheme() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        AppCompatDelegate.setDefaultNightMode(
                prefs.getInt(THEME_KEY, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));
    }

    private void initViews() {
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);
        toolbar = findViewById(R.id.toolbar);

        nextCard = findViewById(R.id.next_card);
        nextStation = findViewById(R.id.next_station);
        nextLine = findViewById(R.id.next_line);
        nextMinutes = findViewById(R.id.next_minutes);
        nextTime = findViewById(R.id.next_time);
        chip1 = findViewById(R.id.chip1);
        chip2 = findViewById(R.id.chip2);
        chip3 = findViewById(R.id.chip3);

        newsRecyclerView = findViewById(R.id.news_recycler_view);
        newsProgressBar = findViewById(R.id.news_progress_bar);
        noNewsLayout = findViewById(R.id.no_news_layout);
        adBannerView = findViewById(R.id.adView);
    }

    private void setupWindow() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        getWindow().setStatusBarColor(getResources().getColor(R.color.colorPrimaryVariant, null));
    }

    private void setupDrawer() {
        setSupportActionBar(toolbar);
        toolbar.setNavigationIcon(R.drawable.ic_menu);
        toolbar.setNavigationOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_lines) openLines();
            else if (id == R.id.nav_schedule) openSchedule();
            else if (id == R.id.nav_map) openMap();
            else if (id == R.id.nav_fares) openTariffs();
            else if (id == R.id.nav_settings) open(SettingsActivity.class);
            else if (id == R.id.nav_about) open(AboutActivity.class);
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });
    }

    private void setupShortcuts() {
        findViewById(R.id.lines_button).setOnClickListener(v -> openLines());
        findViewById(R.id.schedule_button).setOnClickListener(v -> openSchedule());
        findViewById(R.id.map_button).setOnClickListener(v -> openMap());
        findViewById(R.id.tariffs_button).setOnClickListener(v -> openTariffs());
    }

    private void setupNextDepartureCard() {
        // STEP 1: dummy data. Step 2 replaces this with the real schedule.
        nextStation.setText("Corroios");
        nextLine.setText("Corroios → Cacilhas");
        nextMinutes.setText("10");
        nextTime.setText("22:45");
        chip1.setText("23:00");
        chip2.setText("23:15");
        chip3.setText("23:30");

        nextCard.setOnClickListener(v -> {
            Intent intent = new Intent(this, LiveV2Activity.class);
            intent.putExtra("lineId", DEFAULT_LINE_INDEX + 1);   // live screen expects 1-based
            intent.putExtra("stationId", DEFAULT_STATION_INDEX);
            startActivity(intent);
        });
    }

    private void setupNews() {
        newsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        newsAdapter = new NewsAdapter(this, newsItems);
        newsRecyclerView.setAdapter(newsAdapter);
        setNewsState(NewsState.LOADING);
    }

    private void setupAds() {
        MobileAds.initialize(this, status -> { });
        adBannerView.loadAd(new AdRequest.Builder().build());
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    // ---------- navigation ----------

    private void open(Class<?> target) {
        startActivity(new Intent(this, target));
    }

    private void openLines() { open(LinesActivity.class); }
    private void openMap() { open(MapActivity.class); }
    private void openTariffs() { open(TariffsActivity.class); }

    private void openSchedule() {
        Intent intent = new Intent(this, ScheduleActivity.class);
        intent.putExtra("seasonId", 2);
        startActivity(intent);
    }

    // ---------- news ----------

    private void setNewsState(NewsState state) {
        newsProgressBar.setVisibility(state == NewsState.LOADING ? View.VISIBLE : View.GONE);
        newsRecyclerView.setVisibility(state == NewsState.CONTENT ? View.VISIBLE : View.GONE);
        noNewsLayout.setVisibility(state == NewsState.ERROR ? View.VISIBLE : View.GONE);
    }

    @SuppressLint("NotifyDataSetChanged")
    private void loadNews() {
        executor.execute(() -> {
            List<News> fetched = null;
            if (NetworkUtils.isInternetAvailable(this)) {
                try {
                    fetched = fetchNews();
                } catch (Exception e) {      // IOException, or a page layout change (null)
                    e.printStackTrace();
                }
            }

            List<News> result = fetched;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (result == null || result.isEmpty()) {
                    setNewsState(NewsState.ERROR);
                } else {
                    newsItems.clear();
                    newsItems.addAll(result);
                    newsAdapter.notifyDataSetChanged();
                    setNewsState(NewsState.CONTENT);
                }
            });
        });
    }

    private List<News> fetchNews() throws IOException {
        List<News> list = new ArrayList<>();
        Document doc = Jsoup.connect(NEWS_URL).get();

        Element main = doc.getElementById("main");
        Elements elements = Objects.requireNonNull(main).select("div > section > ul").first().children();

        for (Element e : elements.subList(0, Math.min(elements.size(), MAX_NEWS))) {
            News news = new News();
            news.setTitle(e.select("a > h4.pages-news__title").text());
            news.setUrl(e.select("a").attr("href"));
            news.setDetails(e.select("p").text());
            news.setDate(e.select("h6.pages-news__date").text());
            news.setImageUrl(Objects.requireNonNull(e.selectFirst("figure.pages-news__figure"))
                    .attr("style")
                    .replaceAll(".*url\\(['\"]?(.*?)['\"]?\\).*", "$1"));
            list.add(news);
        }
        return list;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}