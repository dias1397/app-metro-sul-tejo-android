package com.diasjoao.metrosultejo.common.ui.ads;

import android.app.Activity;
import android.util.DisplayMetrics;
import android.view.ViewGroup;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;

public final class AnchoredBannerAd {

    private AnchoredBannerAd() {}

    public static void load(Activity activity, AdView adView) {
        DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        int widthDp = Math.round(metrics.widthPixels / metrics.density);
        AdSize adSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, widthDp);
        adView.setAdSize(adSize);

        ViewGroup.LayoutParams layoutParams = adView.getLayoutParams();
        layoutParams.height = adSize.getHeightInPixels(activity);
        adView.setLayoutParams(layoutParams);
        adView.loadAd(new AdRequest.Builder().build());
    }
}
