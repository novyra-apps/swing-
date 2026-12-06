package app.swing;

import android.app.Activity;
import android.util.Log;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.RequestConfiguration;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;

public class AdsManager {
    private static final String TAG = "AdsManager";

    // =========================================================================
    // معرفات إعلانات AdMob الحقيقية الخاصة بك
    // =========================================================================
    public static String BANNER_AD_UNIT_ID = "ca-app-pub-3331214622598541/2415848028";
    public static String REWARDED_AD_UNIT_ID = "ca-app-pub-3331214622598541/4525724783";
    public static String INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3331214622598541/9466848244";

    private static AdsManager instance;
    private RewardedAd rewardedAd;
    private InterstitialAd interstitialAd;
    private boolean initialized = false;
    private int levelCounter = 0; // للتحكم في تكرار الإعلانات البينية (Frequency Capping)

    public static synchronized AdsManager getInstance() {
        if (instance == null) instance = new AdsManager();
        return instance;
    }

    public void init(Activity activity) {
        if (initialized) return;
        try {
            // تهيئة الإعلانات لتلائم الأطفال والعائلة (COPPA & Google Play Families Policy)
            RequestConfiguration requestConfiguration = new RequestConfiguration.Builder()
                .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                .build();
            MobileAds.setRequestConfiguration(requestConfiguration);

            MobileAds.initialize(activity, initializationStatus -> {
                initialized = true;
                Log.d(TAG, "MobileAds Initialized for Families");
                loadRewarded(activity);
                loadInterstitial(activity);
            });
        } catch (Throwable e) {
            Log.e(TAG, "AdMob init error: " + e.getMessage());
        }
    }

    public void loadRewarded(Activity activity) {
        try {
            AdRequest adRequest = new AdRequest.Builder().build();
            RewardedAd.load(activity, REWARDED_AD_UNIT_ID, adRequest, new RewardedAdLoadCallback() {
                @Override
                public void onAdLoaded(RewardedAd ad) {
                    rewardedAd = ad;
                    Log.d(TAG, "Rewarded ad loaded successfully");
                }
                @Override
                public void onAdFailedToLoad(LoadAdError loadAdError) {
                    rewardedAd = null;
                    Log.w(TAG, "Rewarded ad failed to load: " + loadAdError.getMessage());
                }
            });
        } catch (Throwable e) {
            Log.e(TAG, "loadRewarded error", e);
        }
    }

    public void showRewarded(Activity activity, Runnable onRewarded, Runnable onFail) {
        if (rewardedAd != null) {
            RewardedAd ad = rewardedAd;
            rewardedAd = null;
            final boolean[] earned = {false};
            ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override public void onAdDismissedFullScreenContent() {
                    if (!earned[0] && onFail != null) onFail.run();
                    loadRewarded(activity);
                }
                @Override public void onAdFailedToShowFullScreenContent(AdError adError) {
                    if (onFail != null) onFail.run();
                    loadRewarded(activity);
                }
            });
            ad.show(activity, rewardItem -> {
                earned[0] = true;
                Log.d(TAG, "User earned reward: " + rewardItem.getAmount() + " " + rewardItem.getType());
                if (onRewarded != null) onRewarded.run();
            });
        } else {
            Log.w(TAG, "Rewarded ad not ready yet");
            if (onFail != null) onFail.run();
            loadRewarded(activity);
        }
    }

    public boolean isRewardedReady() {
        return rewardedAd != null;
    }

    public void loadInterstitial(Activity activity) {
        try {
            AdRequest adRequest = new AdRequest.Builder().build();
            InterstitialAd.load(activity, INTERSTITIAL_AD_UNIT_ID, adRequest, new InterstitialAdLoadCallback() {
                @Override
                public void onAdLoaded(InterstitialAd ad) {
                    interstitialAd = ad;
                    Log.d(TAG, "Interstitial ad loaded successfully");
                }
                @Override
                public void onAdFailedToLoad(LoadAdError loadAdError) {
                    interstitialAd = null;
                    Log.w(TAG, "Interstitial ad failed to load: " + loadAdError.getMessage());
                }
            });
        } catch (Throwable e) {
            Log.e(TAG, "loadInterstitial error", e);
        }
    }

    public void showInterstitialWithFrequency(Activity activity, int frequencyThreshold) {
        levelCounter++;
        if (levelCounter >= frequencyThreshold) {
            levelCounter = 0;
            if (interstitialAd != null) {
                InterstitialAd ad = interstitialAd;
                interstitialAd = null;
                ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override public void onAdDismissedFullScreenContent() { loadInterstitial(activity); }
                    @Override public void onAdFailedToShowFullScreenContent(AdError adError) { loadInterstitial(activity); }
                });
                ad.show(activity);
            } else {
                loadInterstitial(activity);
            }
        }
    }
}
