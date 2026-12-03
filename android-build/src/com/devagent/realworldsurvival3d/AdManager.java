package com.devagent.realworldsurvival3d;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.view.ViewGroup;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

public final class AdManager {
    private static final String TAG = "Survival3DAdManager";
    public static final long INTERSTITIAL_COOLDOWN_MS = 90_000L;
    private static volatile boolean initialized = false;
    private static InterstitialAd interstitialAd = null;
    private static long lastInterstitialShownAt = 0L;

    private AdManager() {}

    public static void initialize(Context context) {
        if (initialized) return;
        try {
            MobileAds.initialize(context.getApplicationContext(), status -> {
                initialized = true;
                preloadInterstitial(context.getApplicationContext());
            });
        } catch (Throwable t) {
            Log.w(TAG, "MobileAds init skipped: " + t.getMessage());
        }
    }

    public static AdView attachBanner(Activity activity, ViewGroup container) {
        if (container == null) return null;
        try {
            AdView adView = new AdView(activity);
            adView.setAdSize(AdSize.BANNER);
            adView.setAdUnitId(activity.getString(R.string.admob_banner_ad_unit_id));
            container.removeAllViews();
            container.addView(adView);
            adView.loadAd(new AdRequest.Builder().build());
            return adView;
        } catch (Throwable t) {
            Log.w(TAG, "Banner attach failed: " + t.getMessage());
            return null;
        }
    }

    public static void preloadInterstitial(Context context) {
        try {
            String unitId = context.getString(R.string.admob_interstitial_ad_unit_id);
            InterstitialAd.load(
                context.getApplicationContext(),
                unitId,
                new AdRequest.Builder().build(),
                new InterstitialAdLoadCallback() {
                    @Override
                    public void onAdLoaded(InterstitialAd ad) { interstitialAd = ad; }
                    @Override
                    public void onAdFailedToLoad(LoadAdError err) { interstitialAd = null; }
                }
            );
        } catch (Throwable t) {
            Log.w(TAG, "Interstitial preload failed: " + t.getMessage());
        }
    }

    public static void showInterstitialIfReady(Activity activity, Runnable onDone) {
        long now = System.currentTimeMillis();
        InterstitialAd ad = interstitialAd;
        if (ad == null || (now - lastInterstitialShownAt) < INTERSTITIAL_COOLDOWN_MS) {
            if (ad == null) preloadInterstitial(activity);
            if (onDone != null) onDone.run();
            return;
        }
        interstitialAd = null;
        lastInterstitialShownAt = now;
        ad.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override
            public void onAdDismissedFullScreenContent() {
                preloadInterstitial(activity);
                if (onDone != null) onDone.run();
            }
            @Override
            public void onAdFailedToShowFullScreenContent(AdError err) {
                preloadInterstitial(activity);
                if (onDone != null) onDone.run();
            }
        });
        ad.show(activity);
    }
}
