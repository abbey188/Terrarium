package com.tobirama.terrarium.data

/** A public mainnet wallet with real holdings, shown read-only from the empty state. */
object ExampleWallet {
    const val ADDRESS = "86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMY"

    /** "Try an example" in Look at any wallet: public wallets, labelled by what they hold (checked 15 Dec 2026). Data is always live. */
    data class Example(val address: String, val label: String)

    val EXAMPLES = listOf(
        Example(ADDRESS, "Mostly SOL"),
        Example("7xKXtg2CW87d97TXJSDpbD5jBkheTqA83TZRuJosgAsU", "SOL with SAMO and stablecoins"),
        Example("9WzDXwBbmkg8ZTbNMqUxvQRAyrZzDsGYdLVL9zYtAWWM", "Large wallet, mostly SOL"),
    )
}
