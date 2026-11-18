package com.example.oyun.managers

import android.content.Context
import com.example.oyun.ui.main.ProfileManager
import io.mockk.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import javax.inject.Provider

/**
 * Unit tests for AdManager
 * Tests ad loading and showing logic
 */
class AdManagerTest {

    private lateinit var adManager: AdManager
    private lateinit var mockContext: Context
    private lateinit var mockProfileManager: ProfileManager
    private lateinit var mockProfileProvider: Provider<ProfileManager>

    @Before
    fun setup() {
        mockkStatic(com.google.android.gms.ads.MobileAds::class)
        every { com.google.android.gms.ads.MobileAds.initialize(any(), any()) } just Runs
        mockkConstructor(com.google.android.gms.ads.AdRequest.Builder::class)
        every { anyConstructed<com.google.android.gms.ads.AdRequest.Builder>().build() } returns mockk(relaxed = true)
        mockkStatic(com.google.android.gms.ads.interstitial.InterstitialAd::class)
        mockkStatic(com.google.android.gms.ads.rewarded.RewardedAd::class)
        every { com.google.android.gms.ads.interstitial.InterstitialAd.load(any(), any(), any<com.google.android.gms.ads.AdRequest>(), any()) } just Runs
        every { com.google.android.gms.ads.rewarded.RewardedAd.load(any(), any(), any<com.google.android.gms.ads.AdRequest>(), any()) } just Runs
        every { com.google.android.gms.ads.rewarded.RewardedAd.load(any(), any(), any<com.google.android.gms.ads.admanager.AdManagerAdRequest>(), any()) } just Runs
        mockContext = mockk(relaxed = true)
        mockProfileManager = mockk(relaxed = true)
        mockProfileProvider = Provider { mockProfileManager }
        adManager = AdManager(mockContext, mockProfileProvider)
    }

    @Test
    fun `isInterstitialAdReady should return false initially`() {
        assertFalse(adManager.isInterstitialAdReady())
    }

    @Test
    fun `isRewardedAdReady should return false initially`() {
        assertFalse(adManager.isRewardedAdReady())
    }

    @Test
    fun `showInterstitialAd should trigger callback when ad not loaded`() {
        var closed = false
        adManager.showInterstitialAd(mockk(relaxed = true)) {
            closed = true
        }
        assertTrue(closed)
    }

    @Test
    fun `showRewardedAd should trigger closed callback when ad not loaded`() {
        var closed = false
        var rewarded = false
        adManager.showRewardedAd(mockk(relaxed = true), onRewarded = { rewarded = true }) {
            closed = true
        }
        assertFalse(rewarded)
        assertTrue(closed)
    }
}
