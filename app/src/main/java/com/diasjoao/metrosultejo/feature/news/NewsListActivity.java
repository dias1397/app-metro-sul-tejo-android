package com.diasjoao.metrosultejo.feature.news;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.common.ui.WindowInsetsHelper;
import com.diasjoao.metrosultejo.common.ui.ads.AdsManager;
import com.diasjoao.metrosultejo.common.util.NetworkUtils;
import com.google.android.material.appbar.MaterialToolbar;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NewsListActivity extends AppCompatActivity {

    private static final String TAG = "NewsListActivity";

    private final List<News> newsItems = new ArrayList<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private RecyclerView recyclerView;
    private View progressBar;
    private TextView errorView;
    private NewsAdapter adapter;
    private AdsManager ads;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_news_list);

        setupWindow();
        setupRecycler();
        setupAds();
        loadNews();
    }

    private void setupWindow() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        WindowInsetsHelper.applyEdgeToEdge(this, findViewById(R.id.main), toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    private void setupRecycler() {
        recyclerView = findViewById(R.id.news_list_recycler);
        progressBar = findViewById(R.id.news_list_progress);
        errorView = findViewById(R.id.news_list_error);
        adapter = new NewsAdapter(this, newsItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        recyclerView.setItemAnimator(null);
        setNewsState(NewsState.LOADING);
    }

    private void setupAds() {
        ads = new AdsManager(this, findViewById(R.id.ad_container),
                R.string.news_activity_banner_ad, this::updatePrivacyItem);
        ads.start();
    }

    private void updatePrivacyItem() {
        invalidateOptionsMenu();
    }

    private void loadNews() {
        executor.execute(() -> {
            List<News> result = null;
            if (NetworkUtils.isInternetAvailable(getApplicationContext())) {
                try {
                    result = NewsRepository.fetchNews();
                } catch (IOException | RuntimeException exception) {
                    Log.e(TAG, "Failed to load news", exception);
                }
            }

            List<News> fetched = result;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (fetched == null || fetched.isEmpty()) {
                    setNewsState(NewsState.ERROR);
                    return;
                }

                newsItems.clear();
                newsItems.addAll(fetched);
                adapter.notifyDataSetChanged();
                setNewsState(NewsState.CONTENT);
            });
        });
    }

    private void setNewsState(NewsState state) {
        progressBar.setVisibility(state == NewsState.LOADING ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(state == NewsState.CONTENT ? View.VISIBLE : View.GONE);
        errorView.setVisibility(state == NewsState.ERROR ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onPause() {
        if (ads != null) {
            ads.pause();
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ads != null) {
            ads.resume();
        }
    }

    @Override
    protected void onDestroy() {
        if (ads != null) {
            ads.destroy();
        }
        executor.shutdownNow();
        super.onDestroy();
    }

    private enum NewsState {LOADING, CONTENT, ERROR}
}
