package com.tobirama.terrarium.data

import android.content.Context
import com.funkatronics.encoders.Base58

/**
 * Read-only "look at any wallet" mode: a public address the user pasted. Nothing is signed;
 * the address is stored on device only so the view survives a restart.
 */
class ViewedWallet(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("viewed_wallet", Context.MODE_PRIVATE)

    fun get(): String? = prefs.getString(KEY, null)?.takeIf { isValid(it) }
    fun set(address: String) = prefs.edit().putString(KEY, address).apply()
    fun clear() = prefs.edit().remove(KEY).apply()

    companion object {
        private const val KEY = "address"
        private val BASE58 = Regex("^[1-9A-HJ-NP-Za-km-z]{32,44}$")

        /** Trimmed; null if it is not a Solana public key (base58, 32-44 chars, decodes to 32 bytes). */
        fun normalize(raw: String): String? {
            val s = raw.trim()
            if (!BASE58.matches(s)) return null
            val bytes = runCatching { Base58.decode(s) }.getOrNull() ?: return null
            return s.takeIf { bytes.size == 32 }
        }

        fun isValid(s: String) = normalize(s) != null

        /** "86xC…MY" */
        fun short(address: String) = address.take(4) + "…" + address.takeLast(2)
    }
}
