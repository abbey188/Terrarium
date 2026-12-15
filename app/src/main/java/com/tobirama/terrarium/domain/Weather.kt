package com.tobirama.terrarium.domain

import com.tobirama.terrarium.data.PortfolioSnapshot

/** Weather in the dome follows the 24h portfolio change. Order matters (sample tables index by it). */
enum class Weather(val caption: String, val moodChip: String, val demoLabel: String) {
    RAINBOW("New high", "Glowing", "Rainbow"),
    SUNNY("Steady", "Thriving", "Sunny"),
    PARTLY_CLOUDY("Mixed", "Steady", "Mixed"),
    DRIZZLE("Soft dip", "Cautious", "Drizzle"),
    STORM("Sharp drop", "Rattled", "Storm"),
    ;

    val isUp: Boolean get() = this == RAINBOW || this == SUNNY || this == PARTLY_CLOUDY

    companion object {
        /**
         * Rainbow: >= +8% or a new 7-day high. Sunny: +1..+8. Partly cloudy: -1..+1.
         * Drizzle: -1..-5. Storm: <= -5.
         */
        fun of(change24hPct: Double, newHigh7d: Boolean = false): Weather = when {
            change24hPct >= 8.0 || newHigh7d -> RAINBOW
            change24hPct >= 1.0 -> SUNNY
            change24hPct > -1.0 -> PARTLY_CLOUDY
            change24hPct > -5.0 -> DRIZZLE
            else -> STORM
        }

        fun of(snapshot: PortfolioSnapshot): Weather = of(snapshot.change24hPct, snapshot.newHigh7d)
    }
}
