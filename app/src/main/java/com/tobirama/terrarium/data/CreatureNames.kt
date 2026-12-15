package com.tobirama.terrarium.data

import android.content.Context

/**
 * The creature's name, per wallet (sample mode has its own key). On device only: it never goes
 * to the proxy and never needs a signature. A wallet with a stored name skips onboarding.
 */
class CreatureNames(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("creature_names", Context.MODE_PRIVATE)

    fun get(wallet: String?): String? = prefs.getString(key(wallet), null)

    fun set(wallet: String?, name: String) {
        prefs.edit().putString(key(wallet), clean(name) ?: return).putBoolean(ONBOARDED, true).apply()
    }

    /** True once any onboarding finished on this device (sample mode then defaults silently). */
    val onboardedOnce: Boolean get() = prefs.getBoolean(ONBOARDED, false)

    private fun key(wallet: String?) = "name_" + (wallet ?: SAMPLE)

    companion object {
        const val SAMPLE = "sample"
        const val MAX = 12
        private const val ONBOARDED = "onboarded_once"
        val SUGGESTIONS = listOf("Mochi", "Pip", "Sprout", "Biscuit", "Nori", "Bean", "Tofu", "Clover")

        /** Trimmed, 1 to 12 characters; null if empty. */
        fun clean(raw: String): String? = raw.trim().take(MAX).trim().takeIf { it.isNotEmpty() }
    }
}
