package com.example.oyun.ui.main

import android.app.Activity
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.oyun.R
import com.example.oyun.managers.AdManager

/**
 * Ödüllü reklam işlemlerini yöneten sınıf
 */
class RewardedAdHandler(
    private val activity: Activity,
    private val adManager: AdManager,
    private val profileManager: ProfileManager,
    private val onRewardGranted: () -> Unit
) {

    fun showRewardedAdDialog() {
        AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.watch_ad_title))
            .setMessage(activity.getString(R.string.watch_ad_message))
            .setPositiveButton(activity.getString(R.string.watch_ad_btn)) { _, _ ->
                showRewardedAd()
            }
            .setNegativeButton(activity.getString(R.string.cancel), null)
            .create()
            .show()
    }

    private fun showRewardedAd() {
        if (adManager.isRewardedAdReady()) {
            adManager.showRewardedAd(
                activity,
                onRewarded = {
                    grantJokerRewards()
                },
                onAdClosed = {
                    // Reklam kapandı
                }
            )
        } else {
            Toast.makeText(
                activity,
                activity.getString(R.string.ad_not_ready),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun grantJokerRewards() {
        profileManager.addJokerRewards(
            fiftyFifty = JOKER_REWARD_COUNT,
            skip = JOKER_REWARD_COUNT,
            gainLife = JOKER_REWARD_COUNT
        )
        
        Toast.makeText(
            activity,
            activity.getString(R.string.ad_reward_success),
            Toast.LENGTH_LONG
        ).show()
        
        onRewardGranted()
    }

    companion object {
        private const val JOKER_REWARD_COUNT = 2
    }
}
