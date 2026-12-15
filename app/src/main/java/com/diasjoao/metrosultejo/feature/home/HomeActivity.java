package com.diasjoao.metrosultejo.feature.home;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.common.ui.ads.AdsManager;
import com.diasjoao.metrosultejo.common.util.FavoriteRoutePreferences;
import com.diasjoao.metrosultejo.common.util.NetworkUtils;
import com.diasjoao.metrosultejo.feature.departures.DeparturesActivity;
import com.diasjoao.metrosultejo.feature.departures.DeparturesUi;
import com.diasjoao.metrosultejo.feature.departures.ScheduleTimes;
import com.diasjoao.metrosultejo.feature.lines.LinesActivity;
import com.diasjoao.metrosultejo.feature.map.NetworkMapActivity;
import com.diasjoao.metrosultejo.feature.news.News;
import com.diasjoao.metrosultejo.feature.news.NewsAdapter;
import com.diasjoao.metrosultejo.feature.schedule.TimetableActivity;
import com.diasjoao.metrosultejo.feature.settings.SettingsActivity;
import com.diasjoao.metrosultejo.feature.tariffs.TariffsActivity;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "settings";
    private static final String THEME_KEY = "theme_mode";
    private static final String NEWS_URL = "https://www.mts.pt/category/noticias/";
    private static final int MAX_NEWS = 15;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private final List<News> newsItems = new ArrayList<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ExecutorService scheduleExecutor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            // fire again at the start of the next minute
            handler.postDelayed(this, 60_000L - (System.currentTimeMillis() % 60_000L));
        }
    };
    private MaterialToolbar toolbar;
    private MaterialCardView nextCard;
    private android.widget.TextView nextStation, nextLine, nextMinutes, nextTime;
    private android.widget.TextView chip1, chip2, chip3;
    private RecyclerView newsRecyclerView;
    private View newsProgressBar, noNewsLayout;
    private AdsManager ads;
    private NewsAdapter newsAdapter;
    private View nextRow, afterRow;
    private TextView nextMinutesUnit, nextEmpty;
    private List<LocalDateTime> stationTimes = new ArrayList<>();
    private LocalDateTime timesValidUntil = LocalDateTime.MIN;
    private boolean loadingTimes;
    private int favoriteLineIndex;
    private int favoriteStationIndex;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        applySavedTheme();
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);

        initViews();
        setupWindow();
        setupToolbar();
        setupShortcuts();
        setupNextDepartureCard();
        setupNews();
        setupAds();
        loadNews();
    }

    private void applySavedTheme() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        AppCompatDelegate.setDefaultNightMode(
                prefs.getInt(THEME_KEY, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));
    }

    // ---------- setup ----------

    private void initViews() {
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
        nextRow = findViewById(R.id.next_row);
        afterRow = findViewById(R.id.after_row);
        nextMinutesUnit = findViewById(R.id.next_minutes_unit);
        nextEmpty = findViewById(R.id.next_empty);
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

        // White status-bar icons over the blue bar, in both themes
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
    }

    private void setupToolbar() {
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_settings) {
                open(SettingsActivity.class);
                return true;
            }
            return false;
        });
    }

    private void setupShortcuts() {
        findViewById(R.id.lines_button).setOnClickListener(v -> openLines());
        findViewById(R.id.schedule_button).setOnClickListener(v -> openSchedule());
        findViewById(R.id.map_button).setOnClickListener(v -> openMap());
        findViewById(R.id.tariffs_button).setOnClickListener(v -> openTariffs());
    }

    private void updateFavoriteSelection() {
        int lineIndex = FavoriteRoutePreferences.getLineId(this) - 1;
        int stationIndex = FavoriteRoutePreferences.getStationIndex(this);
        boolean changed = lineIndex != favoriteLineIndex || stationIndex != favoriteStationIndex;
        favoriteLineIndex = lineIndex;
        favoriteStationIndex = stationIndex;
        nextStation.setText(ScheduleTimes.stationName(this, favoriteLineIndex, favoriteStationIndex));
        nextLine.setText(getString(R.string.home_direction, ScheduleTimes.terminal(favoriteLineIndex)));
        if (changed) {
            stationTimes = new ArrayList<>();
            timesValidUntil = LocalDateTime.MIN;
        }
    }

    private void setupNextDepartureCard() {
        nextCard.setOnClickListener(v -> {
            Intent intent = new Intent(this, DeparturesActivity.class);
            intent.putExtra("lineId", favoriteLineIndex + 1);   // live screen expects 1-based
            intent.putExtra("stationId", favoriteStationIndex);
            startActivity(intent);
        });
        updateFavoriteSelection();

        // TalkBack announces "double tap to ver todas as partidas"
        ViewCompat.replaceAccessibilityAction(nextCard,
                AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
                getString(R.string.home_view_all), null);

        renderLoading();
    }

    private void renderLoading() {
        nextRow.setVisibility(View.VISIBLE);
        nextEmpty.setVisibility(View.GONE);
        afterRow.setVisibility(View.GONE);
        nextMinutes.setText(R.string.home_placeholder);
        nextMinutesUnit.setVisibility(View.GONE);
        nextTime.setVisibility(View.GONE);
        nextCard.setContentDescription(describeBase());
    }

    private void setupNews() {
        newsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        newsAdapter = new NewsAdapter(this, newsItems);
        newsRecyclerView.setAdapter(newsAdapter);
        setNewsState(NewsState.LOADING);
    }

    private void setupAds() {
        ads = new AdsManager(this, findViewById(R.id.ad_container),
                R.string.main_activity_banner_ad, this::updatePrivacyItem);
        ads.start();
    }

    private void updatePrivacyItem() {
        invalidateOptionsMenu();
    }

    // ---------- navigation ----------

    private void open(Class<?> target) {
        startActivity(new Intent(this, target));
    }

    private void openLines() {
        open(LinesActivity.class);
    }

    private void openMap() {
        open(NetworkMapActivity.class);
    }

    private void openTariffs() {
        open(TariffsActivity.class);
    }

    private void openSchedule() {
        Intent intent = new Intent(this, TimetableActivity.class);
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

    /**
     * Runs at the start of every minute. Schedule is loaded in the background when needed.
     */
    private void refresh() {
        LocalDateTime now = LocalDateTime.now();
        if (!now.isBefore(timesValidUntil)) {   // first run, or crossed 03:00
            loadTimes();
            return;
        }
        renderNext(DeparturesUi.from(stationTimes, now));
    }

    private void loadTimes() {
        if (loadingTimes) return;
        loadingTimes = true;
        int lineIndex = favoriteLineIndex;
        int stationIndex = favoriteStationIndex;
        scheduleExecutor.execute(() -> {
            ScheduleTimes schedule = ScheduleTimes.load(
                    getApplicationContext(), lineIndex, stationIndex);
            runOnUiThread(() -> {
                loadingTimes = false;
                if (isFinishing() || isDestroyed()) return;
                if (lineIndex != favoriteLineIndex || stationIndex != favoriteStationIndex) {
                    refresh();
                    return;
                }
                stationTimes = schedule.times;
                timesValidUntil = schedule.validUntil;
                renderNext(DeparturesUi.from(stationTimes, LocalDateTime.now()));
            });
        });
    }

    private void renderNext(DeparturesUi ui) {
        boolean hasNext = ui.next != null;
        nextRow.setVisibility(hasNext ? View.VISIBLE : View.GONE);
        nextEmpty.setVisibility(hasNext ? View.GONE : View.VISIBLE);
        afterRow.setVisibility(hasNext && !ui.following.isEmpty() ? View.VISIBLE : View.GONE);

        if (!hasNext) {
            nextCard.setContentDescription(
                    describeBase() + " " + getString(R.string.home_no_more));
            return;
        }

        String time = ui.next.time.format(TIME_FMT);
        if (ui.next.showBadge()) {                      // 60-minute rule
            nextMinutes.setText(String.valueOf(ui.next.minutes));
            nextMinutesUnit.setVisibility(View.VISIBLE);
            nextTime.setText(time);
            nextTime.setVisibility(View.VISIBLE);
        } else {                                        // too far: show only the time, big
            nextMinutes.setText(time);
            nextMinutesUnit.setVisibility(View.GONE);
            nextTime.setVisibility(View.GONE);
        }

        // With a large system font, three chips don't fit next to "Depois"
        int shown = Math.min(ui.following.size(), maxChips());
        TextView[] chips = {chip1, chip2, chip3};
        for (int i = 0; i < chips.length; i++) {
            if (i < shown) {
                chips[i].setText(ui.following.get(i).time.format(TIME_FMT));
                chips[i].setVisibility(View.VISIBLE);
            } else {
                chips[i].setVisibility(View.GONE);
            }
        }

        nextCard.setContentDescription(describe(ui, shown));
    }

    private int maxChips() {
        return getResources().getConfiguration().fontScale > 1.15f ? 2 : 3;
    }

    private String describeBase() {
        return nextStation.getText() + ", " + nextLine.getText() + ".";
    }

    private String describe(DeparturesUi ui, int shownChips) {
        StringBuilder sb = new StringBuilder(describeBase()).append(' ');
        String time = ui.next.time.format(TIME_FMT);

        if (ui.next.showBadge()) {
            int min = (int) ui.next.minutes;
            sb.append(getString(R.string.home_a11y_in,
                    getResources().getQuantityString(R.plurals.home_a11y_minutes, min, min),
                    time));
        } else {
            sb.append(getString(R.string.home_a11y_at, time));
        }

        if (shownChips > 0) {
            List<String> after = new ArrayList<>();
            for (int i = 0; i < shownChips; i++) {
                after.add(ui.following.get(i).time.format(TIME_FMT));
            }
            sb.append(' ').append(getString(R.string.home_a11y_after, TextUtils.join(", ", after)));
        }
        return sb.toString();
    }

    @Override
    protected void onStart() {
        super.onStart();
        updateFavoriteSelection();
        handler.post(tick);                 // refreshes now, then every minute
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacks(tick);
    }

    @Override
    protected void onDestroy() {
        if (ads != null) ads.destroy();
        super.onDestroy();
        executor.shutdownNow();
        scheduleExecutor.shutdownNow();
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

    private enum NewsState {LOADING, CONTENT, ERROR}
}