package com.example.oyun.ui.main

import android.app.Activity
import android.util.Log
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * GDPR rıza yönetimini sağlayan sınıf
 */
class ConsentManager(
    private val activity: Activity,
    private val onConsentComplete: () -> Unit
) {

    private var isMobileAdsInitialized = false

    fun requestConsent() {
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        val consentInformation = UserMessagingPlatform.getConsentInformation(activity)

        // Test için gerekirse rıza sıfırlanabilir:
        // consentInformation.reset()

        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                loadAndShowConsentFormIfRequired(consentInformation)
            },
            { error ->
                Log.w(TAG, "Consent info update error: ${error.errorCode} ${error.message}")
                if (consentInformation.canRequestAds()) {
                    initializeMobileAds()
                } else {
                    completeConsent()
                }
            }
        )
    }

    private fun loadAndShowConsentFormIfRequired(consentInformation: ConsentInformation) {
        UserMessagingPlatform.loadAndShowConsentFormIfRequired(
            activity
        ) { loadAndShowError ->
            if (loadAndShowError != null) {
                Log.w(TAG, "Consent form error: ${loadAndShowError.errorCode} ${loadAndShowError.message}")
            }

            // Rıza durumu ne olursa olsun devam et
            if (consentInformation.canRequestAds()) {
                initializeMobileAds()
            } else {
                completeConsent()
            }
        }
    }

    private fun initializeMobileAds() {
        if (!isMobileAdsInitialized) {
            isMobileAdsInitialized = true
            MobileAds.initialize(activity) {}
            Log.d(TAG, "Mobile Ads initialized")
        }
        completeConsent()
    }

    private fun completeConsent() {
        onConsentComplete()
    }

    companion object {
        private const val TAG = "ConsentManager"
    }
}
