package com.diasjoao.metrosultejo.common.ui.ads;

import android.app.Activity;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.core.view.MenuHost;
import androidx.core.view.MenuProvider;

import com.diasjoao.metrosultejo.R;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Manages consent and the adaptive banner belonging to one activity. */
public final class AdsManager {

    private static final Object INITIALIZATION_LOCK = new Object();
    private static final List<AdsManager> PENDING_INITIALIZATIONS = new ArrayList<>();
    private static boolean initializationStarted;
    private static boolean initialized;

    private final Activity activity;
    private final FrameLayout container;
    private final int adUnitIdResource;
    private final Runnable onConsentChanged;
    private final ConsentInformation consent;
    private final AtomicBoolean adLoadStarted = new AtomicBoolean();
    private AdView adView;
    private boolean started;
    private boolean released;

    public AdsManager(Activity activity, FrameLayout container, int adUnitIdResource,
                      Runnable onConsentChanged) {
        this.activity = activity;
        this.container = container;
        this.adUnitIdResource = adUnitIdResource;
        this.onConsentChanged = onConsentChanged;
        this.consent = UserMessagingPlatform.getConsentInformation(activity);

        ((MenuHost) activity).addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                if (isPrivacyOptionsRequired()) {
                    menu.add(Menu.NONE, R.id.action_privacy_options, Menu.NONE,
                                    R.string.privacy_options)
                            .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
                }
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                if (item.getItemId() != R.id.action_privacy_options) {
                    return false;
                }
                showPrivacyOptions();
                return true;
            }
        });
    }

    public void start() {
        if (started || released) {
            return;
        }
        started = true;

        consent.requestConsentInfoUpdate(activity, new ConsentRequestParameters.Builder().build(),
                () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity,
                        formError -> onConsentResolved()),
                requestError -> onConsentResolved());

        startAdsIfAllowed();
    }

    public boolean isPrivacyOptionsRequired() {
        return consent.getPrivacyOptionsRequirementStatus()
                == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
    }

    public void showPrivacyOptions() {
        UserMessagingPlatform.showPrivacyOptionsForm(activity,
                formError -> onConsentResolved());
    }

    public void pause() {
        if (adView != null) {
            adView.pause();
        }
    }

    public void resume() {
        if (adView != null) {
            adView.resume();
        }
    }

    public void destroy() {
        released = true;
        if (adView != null) {
            container.removeView(adView);
            adView.destroy();
            adView = null;
        }
    }

    private void onConsentResolved() {
        if (released || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        onConsentChanged.run();
        startAdsIfAllowed();
    }

    private void startAdsIfAllowed() {
        if (released || activity.isFinishing() || activity.isDestroyed()
                || !consent.canRequestAds() || !adLoadStarted.compareAndSet(false, true)) {
            return;
        }

        boolean initialize = false;
        synchronized (INITIALIZATION_LOCK) {
            if (initialized) {
                loadBannerOnUiThread();
                return;
            }
            PENDING_INITIALIZATIONS.add(this);
            if (!initializationStarted) {
                initializationStarted = true;
                initialize = true;
            }
        }

        if (initialize) {
            MobileAds.initialize(activity.getApplicationContext(), status -> onAdsInitialized());
        }
    }

    private static void onAdsInitialized() {
        List<AdsManager> pending;
        synchronized (INITIALIZATION_LOCK) {
            initialized = true;
            pending = new ArrayList<>(PENDING_INITIALIZATIONS);
            PENDING_INITIALIZATIONS.clear();
        }
        for (AdsManager manager : pending) {
            manager.loadBannerOnUiThread();
        }
    }

    private void loadBannerOnUiThread() {
        activity.runOnUiThread(() -> {
            if (released || activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            if (container.getWidth() > 0) {
                loadBanner();
                return;
            }

            container.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                @Override
                public void onLayoutChange(View view, int left, int top, int right, int bottom,
                                           int oldLeft, int oldTop, int oldRight, int oldBottom) {
                    if (right <= left || released || activity.isFinishing()
                            || activity.isDestroyed()) {
                        return;
                    }
                    container.removeOnLayoutChangeListener(this);
                    loadBanner();
                }
            });
        });
    }

    private void loadBanner() {
        if (released || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        int widthDp = Math.round(container.getWidth()
                / activity.getResources().getDisplayMetrics().density);
        AdSize size = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, widthDp);
        AdView banner = new AdView(activity);
        banner.setAdUnitId(activity.getString(adUnitIdResource));
        banner.setAdSize(size);
        banner.setAdListener(new AdListener() {
            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError error) {
                container.removeView(banner);
                banner.destroy();
                if (adView == banner) {
                    adView = null;
                }
            }
        });

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, size.getHeightInPixels(activity));
        container.removeAllViews();
        container.addView(banner, params);
        adView = banner;
        banner.loadAd(new AdRequest.Builder().build());
    }
}
