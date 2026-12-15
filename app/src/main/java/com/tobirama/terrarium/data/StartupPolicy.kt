package com.tobirama.terrarium.data

/**
 * Cold-start timing in one place. While the first live fetch for a wallet is in flight:
 * a cached snapshot shows at once; without one the skeleton shows for at most
 * [SKELETON_MAX_MS], then the labelled sample, and live data replaces either when it lands.
 *
 * Why: a cold Vercel function plus upstream calls took about 6 s on a cache miss (under 1 s
 * warm), on top of about 2.5 s of app start (wallet restore). Old timeouts (8 s connect + 20 s
 * read) could keep the skeleton up far longer on a stalled request.
 */
object StartupPolicy {
    const val SKELETON_MAX_MS = 4_000L
    /** Whole-request deadline for a proxy call (connect, wait and read). */
    const val NETWORK_TIMEOUT_MS = 6_000L
    /** A timed-out first load tries once more (the proxy is warm by then). */
    const val TIMEOUT_RETRIES = 1

    enum class Show { CACHED, SKELETON, SAMPLE }

    /** What Home shows while live data has not arrived yet. */
    fun whileLoading(hasCached: Boolean, waitedMs: Long): Show = when {
        hasCached -> Show.CACHED
        waitedMs < SKELETON_MAX_MS -> Show.SKELETON
        else -> Show.SAMPLE
    }
}
