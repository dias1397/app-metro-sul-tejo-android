package com.diasjoao.metrosultejo.feature.news;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.text.HtmlCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.diasjoao.metrosultejo.R;
import com.diasjoao.metrosultejo.common.ui.ads.AdsManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.squareup.picasso.Picasso;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NewsArticleActivity extends AppCompatActivity {

    private static final String TAG = "NewsArticleActivity";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private String newsUrl;
    private String newsTitle;

    private TextView newsDetailsTextView;
    private ProgressBar newsProgressBar;
    private AdsManager ads;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_news_article);

        newsUrl = getIntent().getStringExtra("NEWS_URL");
        newsTitle = getIntent().getStringExtra("NEWS_TITLE");
        if (TextUtils.isEmpty(newsTitle)) {
            newsTitle = getString(R.string.news);
        }

        setupSystemBars();
        setupToolbar();
        setupArticleHeader();
        setupArticleCardSizing();
        setupAds();
        loadArticle();
    }

    private void setupSystemBars() {
        MaterialToolbar toolbar = findViewById(R.id.newsDetailToolbar);
        int toolbarBaseHeight = toolbar.getLayoutParams().height;

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.newsDetailRoot), (root, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            ViewGroup.LayoutParams layoutParams = toolbar.getLayoutParams();
            layoutParams.height = toolbarBaseHeight + systemBars.top;
            toolbar.setLayoutParams(layoutParams);
            toolbar.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);

            root.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.newsDetailToolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        toolbar.setOnMenuItemClickListener(this::onToolbarMenuItemClick);
    }

    private boolean onToolbarMenuItemClick(MenuItem item) {
        if (item.getItemId() != R.id.action_share_news) {
            return false;
        }

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        String sharedText = TextUtils.isEmpty(newsUrl)
                ? newsTitle
                : newsTitle + "\n" + newsUrl;
        shareIntent.putExtra(Intent.EXTRA_TEXT, sharedText);
        startActivity(Intent.createChooser(shareIntent, getString(R.string.share)));
        return true;
    }

    private void setupArticleHeader() {
        TextView titleView = findViewById(R.id.newsDetailTitle);
        TextView dateView = findViewById(R.id.newsDetailDate);
        View dateRow = findViewById(R.id.newsDetailDateRow);
        ImageView imageView = findViewById(R.id.newsDetailImage);

        titleView.setText(newsTitle);

        String date = getIntent().getStringExtra("NEWS_DATE");
        if (TextUtils.isEmpty(date)) {
            dateRow.setVisibility(View.GONE);
        } else {
            dateView.setText(date);
        }

        String imageUrl = getIntent().getStringExtra("NEWS_IMAGE_URL");
        if (!TextUtils.isEmpty(imageUrl)) {
            imageView.setVisibility(View.VISIBLE);
            Picasso.get().load(imageUrl).fit().centerCrop()
                    .into(imageView, new com.squareup.picasso.Callback() {
                        @Override
                        public void onSuccess() {
                        }

                        @Override
                        public void onError(Exception exception) {
                            Log.w(TAG, "Failed to load news image", exception);
                            imageView.setVisibility(View.GONE);
                            setArticleCardTopMargin(0);
                        }
                    });
        } else {
            setArticleCardTopMargin(0);
        }
    }

    private void setArticleCardTopMargin(int marginTop) {
        View card = findViewById(R.id.newsDetailCard);
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) card.getLayoutParams();
        params.topMargin = marginTop;
        card.setLayoutParams(params);
    }

    private void setupArticleCardSizing() {
        View scrollView = findViewById(R.id.newsDetailScroll);
        View content = findViewById(R.id.newsDetailContent);
        View image = findViewById(R.id.newsDetailImage);
        MaterialCardView card = findViewById(R.id.newsDetailCard);

        scrollView.addOnLayoutChangeListener((view, left, top, right, bottom,
                                               oldLeft, oldTop, oldRight, oldBottom) -> {
            int viewportHeight = bottom - top;
            if (viewportHeight <= 0 || image.getHeight() <= 0) {
                return;
            }

            content.setMinimumHeight(viewportHeight);
            ViewGroup.MarginLayoutParams cardLayoutParams =
                    (ViewGroup.MarginLayoutParams) card.getLayoutParams();
            int overlap = Math.max(0, -cardLayoutParams.topMargin);
            card.setMinimumHeight(Math.max(0, viewportHeight - image.getHeight() + overlap));
        });
    }

    private void setupAds() {
        ads = new AdsManager(this, findViewById(R.id.ad_container),
                R.string.news_activity_banner_ad, this::updatePrivacyItem);
        ads.start();
    }

    private void updatePrivacyItem() {
        invalidateOptionsMenu();
    }

    private void loadArticle() {
        newsDetailsTextView = findViewById(R.id.newsDetailBody);
        newsProgressBar = findViewById(R.id.newsDetailProgress);

        if (TextUtils.isEmpty(newsUrl)) {
            showArticleError(getString(R.string.news_detail_load_error));
            return;
        }

        executor.execute(() -> {
            String articleHtml;
            try {
                Document document = Jsoup.connect(newsUrl).timeout(15000).get();
                articleHtml = extractArticleHtml(document);
            } catch (IOException e) {
                Log.e(TAG, "Unable to load news article: " + newsUrl, e);
                articleHtml = null;
            }

            String result = articleHtml;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (TextUtils.isEmpty(result)) {
                    showArticleError(getString(R.string.news_detail_load_error));
                } else {
                    newsDetailsTextView.setText(
                            HtmlCompat.fromHtml(result, HtmlCompat.FROM_HTML_MODE_LEGACY));
                    newsDetailsTextView.setMovementMethod(LinkMovementMethod.getInstance());
                    newsProgressBar.setVisibility(View.GONE);
                    newsDetailsTextView.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    private String extractArticleHtml(Document document) {
        Element content = document.selectFirst(".content-mts__text-wrap");
        if (content == null) {
            content = document.selectFirst(".entry-content");
        }
        if (content == null) {
            content = document.selectFirst(".article-content");
        }
        if (content == null) {
            Element main = document.getElementById("main");
            Element section = main == null
                    ? document.selectFirst("section.content-mts")
                    : main.selectFirst("section");
            content = section;
        }
        return content == null ? null : content.html();
    }

    private void showArticleError(String message) {
        newsProgressBar.setVisibility(View.GONE);
        newsDetailsTextView.setText(message);
        newsDetailsTextView.setVisibility(View.VISIBLE);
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
