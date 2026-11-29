package com.example.greek_card_deck.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.widget.Toast
import androidx.core.content.edit
import androidx.core.net.toUri
import com.google.android.play.core.review.ReviewManagerFactory

private const val KEY_HUMAN_VICTORY_COUNT = "human_victory_count"
private const val KEY_LAST_REVIEW_PROMPT_MS = "last_in_app_review_prompt_ms"
private const val REVIEW_COOLDOWN_MS = 14L * 24L * 60L * 60L * 1000L // 14 days

/**
 * Opens the app's Google Play Store listing directly in the Play Store app,
 * falling back to the web Play Store URL if Google Play is unavailable.
 */
fun openPlayStoreListing(context: Context) {
    val appId = context.packageName
    val marketIntent = Intent(
        Intent.ACTION_VIEW,
        "market://details?id=$appId".toUri()
    ).apply {
        addFlags(
            Intent.FLAG_ACTIVITY_NO_HISTORY or
                Intent.FLAG_ACTIVITY_NEW_DOCUMENT or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )
    }

    try {
        context.startActivity(marketIntent)
    } catch (_: ActivityNotFoundException) {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            "https://play.google.com/store/apps/details?id=$appId".toUri()
        )
        try {
            context.startActivity(webIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "Unable to open Google Play on this device.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}

/**
 * Records a completed human match victory and optionally triggers Google Play's
 * native In-App Review sheet when cooldown criteria are met. Safe no-op on
 * non-Play installs or when Play Store quotas suppress the prompt.
 */
fun recordVictoryAndMaybePromptReview(
    context: Context,
    prefs: SharedPreferences
) {
    val activity = context.findActivity() ?: return
    val wins = prefs.getInt(KEY_HUMAN_VICTORY_COUNT, 0) + 1
    val lastPromptMs = prefs.getLong(KEY_LAST_REVIEW_PROMPT_MS, 0L)
    val nowMs = System.currentTimeMillis()

    prefs.edit { putInt(KEY_HUMAN_VICTORY_COUNT, wins) }

    val cooldownElapsed = lastPromptMs == 0L || (nowMs - lastPromptMs) >= REVIEW_COOLDOWN_MS
    if (!cooldownElapsed) return

    try {
        val reviewManager = ReviewManagerFactory.create(activity)
        reviewManager.requestReviewFlow().addOnSuccessListener { reviewInfo ->
            if (!activity.isFinishing && !activity.isDestroyed) {
                prefs.edit { putLong(KEY_LAST_REVIEW_PROMPT_MS, System.currentTimeMillis()) }
                reviewManager.launchReviewFlow(activity, reviewInfo)
            }
        }
    } catch (_: Exception) {
        // Silently ignore on non-Play installs, offline devices, or quota limits
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
