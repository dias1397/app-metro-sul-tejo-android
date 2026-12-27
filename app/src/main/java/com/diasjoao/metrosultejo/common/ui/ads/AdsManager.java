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

public final class AdsManager {

    private static final Object INITIALIZATION_LOCK = new Object();
    private static final List<AdsManager> PENDING_INITIALIZATIONS = new ArrayList<>();
    private static final List<AdsManager> ACTIVE_MANAGERS = new ArrayList<>();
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
    private boolean activityResumed;

    public AdsManager(Activity activity, FrameLayout container, int adUnitIdResource,
                      Runnable onConsentChanged) {
        this.activity = activity;
        this.container = container;
        this.adUnitIdResource = adUnitIdResource;
        this.onConsentChanged = onConsentChanged;
        this.consent = UserMessagingPlatform.getConsentInformation(activity);
        synchronized (INITIALIZATION_LOCK) {
            ACTIVE_MANAGERS.add(this);
        }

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

    public void start() {
        if (started || released) {
            return;
        }
        started = true;

        consent.requestConsentInfoUpdate(activity, new ConsentRequestParameters.Builder().build(),
                () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity,
                        formError -> {
                            if (formError != null) {
                                onConsentResolved();
                            } else {
                                refreshAdsAfterConsentChange();
                            }
                        }),
                requestError -> onConsentResolved());

        startAdsIfAllowed();
    }

    public boolean isPrivacyOptionsRequired() {
        return consent.getPrivacyOptionsRequirementStatus()
                == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
    }

    public void showPrivacyOptions() {
        UserMessagingPlatform.showPrivacyOptionsForm(activity,
                formError -> {
                    if (formError != null) {
                        onConsentResolved();
                    } else {
                        notifyConsentOptionsUpdated();
                    }
                });
    }

    public void pause() {
        activityResumed = false;
        if (adView != null) {
            adView.pause();
        }
    }

    public void resume() {
        activityResumed = true;
        if (!consent.canRequestAds()) {
            removeBanner();
            adLoadStarted.set(false);
        } else if (adView != null) {
            adView.resume();
        } else {
            startAdsIfAllowed();
        }
    }

    public void destroy() {
        released = true;
        synchronized (INITIALIZATION_LOCK) {
            PENDING_INITIALIZATIONS.remove(this);
            ACTIVE_MANAGERS.remove(this);
        }
        removeBanner();
    }

    public static void notifyConsentOptionsUpdated() {
        List<AdsManager> managers;
        synchronized (INITIALIZATION_LOCK) {
            managers = new ArrayList<>(ACTIVE_MANAGERS);
        }
        for (AdsManager manager : managers) {
            manager.activity.runOnUiThread(manager::refreshAdsAfterConsentChange);
        }
    }

    private void onConsentResolved() {
        if (released || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        onConsentChanged.run();
        if (!consent.canRequestAds()) {
            removeBanner();
            adLoadStarted.set(false);
        } else {
            startAdsIfAllowed();
        }
    }

    private void refreshAdsAfterConsentChange() {
        if (released || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        onConsentChanged.run();
        removeBanner();
        adLoadStarted.set(false);
        if (consent.canRequestAds() && activityResumed) {
            startAdsIfAllowed();
        }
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
            if (!PENDING_INITIALIZATIONS.contains(this)) {
                PENDING_INITIALIZATIONS.add(this);
            }
            if (!initializationStarted) {
                initializationStarted = true;
                initialize = true;
            }
        }

        if (initialize) {
            MobileAds.initialize(activity.getApplicationContext(), status -> onAdsInitialized());
        }
    }

    private void loadBannerOnUiThread() {
        activity.runOnUiThread(() -> {
            if (released || activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            if (!consent.canRequestAds()) {
                adLoadStarted.set(false);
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
                    if (!consent.canRequestAds()) {
                        adLoadStarted.set(false);
                        return;
                    }
                    loadBanner();
                }
            });
        });
    }

    private void loadBanner() {
        if (released || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (!consent.canRequestAds()) {
            adLoadStarted.set(false);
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
                    adLoadStarted.set(false);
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

    private void removeBanner() {
        if (adView == null) {
            return;
        }
        container.removeView(adView);
        adView.destroy();
        adView = null;
    }
}
