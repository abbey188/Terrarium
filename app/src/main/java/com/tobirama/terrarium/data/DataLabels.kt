package com.tobirama.terrarium.data

/** Labels every surface shares, so sample numbers are never shown unlabelled. */
object DataLabels {
    const val SAMPLE = "Sample data"
    const val SAMPLE_SPOKEN = "Sample data, not a real wallet"

    /** The rule: any snapshot or list that came from the bundled sample carries the label. */
    fun showsSample(source: Source): Boolean = source == Source.SAMPLE
}
