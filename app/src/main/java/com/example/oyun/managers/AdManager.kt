package com.example.oyun.managers

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.example.oyun.ui.main.ProfileManager
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class AdManager @Inject constructor(
    private val context: Context,
    private val profileManager: Provider<ProfileManager>
) {

    companion object {
        // Test ID'leri (Google'ın sunduğu standart test ID'leri)
        private const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
        private const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
        private const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

        // Gerçek ID'ler (BuildConfig / local.properties üzerinden okunur)
        private val PROD_BANNER_ID = com.example.oyun.BuildConfig.ADMOB_BANNER_ID
        private val PROD_INTERSTITIAL_ID = com.example.oyun.BuildConfig.ADMOB_INTERSTITIAL_ID
        private val PROD_REWARDED_ID = com.example.oyun.BuildConfig.ADMOB_REWARDED_ID

        // Build tipine göre otomatik seçim
        val BANNER_AD_UNIT_ID: String
            get() = if (com.example.oyun.BuildConfig.DEBUG) TEST_BANNER_ID else PROD_BANNER_ID

        val INTERSTITIAL_AD_UNIT_ID: String
            get() = if (com.example.oyun.BuildConfig.DEBUG) TEST_INTERSTITIAL_ID else PROD_INTERSTITIAL_ID

        val REWARDED_AD_UNIT_ID: String
            get() = if (com.example.oyun.BuildConfig.DEBUG) TEST_REWARDED_ID else PROD_REWARDED_ID
    }

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var bannerAdView: AdView? = null
    private var isInitialized = false

    fun initializeAds() {
        if (isInitialized) return
        isInitialized = true

        // AdMob'u başlat (GDPR rızası sonrası çağrılır)
        MobileAds.initialize(context) { initializationStatus ->
            Log.d("AdManager", "AdMob initialized: $initializationStatus")
        }

        // Reklamları önceden yükle
        if (!profileManager.get().isAdsRemoved()) {
            loadInterstitialAd()
        }
        loadRewardedAd()
    }

    // ==================== BANNER REKLAM ====================

    fun createBannerAdView(): AdView? {
        if (profileManager.get().isAdsRemoved()) {
            Log.d("AdManager", "Ads removed for premium user, skipping banner")
            return null
        }
        
        bannerAdView = AdView(context).apply {
            setAdSize(AdSize.BANNER)
            adUnitId = BANNER_AD_UNIT_ID
            loadAd(AdRequest.Builder().build())
        }
        return bannerAdView
    }

    fun destroyBannerAd() {
        bannerAdView?.destroy()
        bannerAdView = null
    }

    // ==================== GEÇİŞ REKLAMI ====================

    private fun loadInterstitialAd() {
        val adRequest = AdRequest.Builder().build()
        InterstitialAd.load(context, INTERSTITIAL_AD_UNIT_ID, adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    Log.d("AdManager", "Interstitial ad loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.e("AdManager", "Interstitial ad failed to load: ${error.message}")
                    interstitialAd = null
                }
            })
    }

    fun showInterstitialAd(activity: Activity, onAdClosed: () -> Unit = {}) {
        if (profileManager.get().isAdsRemoved()) {
            Log.d("AdManager", "Ads removed for premium user, skipping interstitial")
            onAdClosed()
            return
        }
        
        if (interstitialAd != null) {
            interstitialAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    Log.d("AdManager", "Interstitial ad dismissed")
                    loadInterstitialAd() // Yeni reklam yükle
                    onAdClosed()
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    Log.e("AdManager", "Interstitial ad failed to show: ${error.message}")
                    loadInterstitialAd()
                    onAdClosed()
                }

                override fun onAdShowedFullScreenContent() {
                    Log.d("AdManager", "Interstitial ad showed")
                    interstitialAd = null
                }
            }
            interstitialAd?.show(activity)
        } else {
            Log.w("AdManager", "Interstitial ad not ready")
            onAdClosed()
        }
    }

    fun isInterstitialAdReady(): Boolean = interstitialAd != null

    // ==================== ÖDÜLLÜ REKLAM ====================

    private fun loadRewardedAd() {
        val adRequest = AdRequest.Builder().build()
        RewardedAd.load(context, REWARDED_AD_UNIT_ID, adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    Log.d("AdManager", "Rewarded ad loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.e("AdManager", "Rewarded ad failed to load: ${error.message}")
                    rewardedAd = null
                }
            })
    }

    fun showRewardedAd(
        activity: Activity,
        onRewarded: () -> Unit,
        onAdClosed: () -> Unit = {}
    ) {
        if (rewardedAd != null) {
            rewardedAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    Log.d("AdManager", "Rewarded ad dismissed")
                    loadRewardedAd()
                    onAdClosed()
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    Log.e("AdManager", "Rewarded ad failed to show: ${error.message}")
                    loadRewardedAd()
                    onAdClosed()
                }

                override fun onAdShowedFullScreenContent() {
                    Log.d("AdManager", "Rewarded ad showed")
                }
            }

            rewardedAd?.show(activity) { rewardItem ->
                Log.d("AdManager", "User rewarded: ${rewardItem.amount} ${rewardItem.type}")
                onRewarded()
            }
        } else {
            Log.w("AdManager", "Rewarded ad not ready")
            onAdClosed()
        }
    }

    fun isRewardedAdReady(): Boolean = rewardedAd != null

    // ==================== GENEL ====================

    fun destroy() {
        destroyBannerAd()
        interstitialAd = null
        rewardedAd = null
    }
}
