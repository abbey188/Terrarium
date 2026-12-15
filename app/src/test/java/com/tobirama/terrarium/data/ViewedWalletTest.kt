package com.tobirama.terrarium.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ViewedWalletTest {
    @Test fun acceptsRealAddressesTrimmed() {
        assertEquals("86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMY", ViewedWallet.normalize("  86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMY \n"))
        assertEquals("So11111111111111111111111111111111111111112", ViewedWallet.normalize("So11111111111111111111111111111111111111112"))
    }

    @Test fun rejectsEverythingElse() {
        listOf(
            "", "hello", "0x52908400098527886E0F7030069857D2E4169EE7", // EVM
            "86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMl", // 'l' is not base58
            "1111111111111111111111111111111", // 31 chars
            "1".repeat(45), // too long
            "1".repeat(40), // base58 but not 32 bytes
        ).forEach { assertNull(it, ViewedWallet.normalize(it)) }
    }

    @Test fun shortForm() = assertEquals("86xC…MY", ViewedWallet.short("86xCnPeV69n6t3DnyGvkKobf9FdN2H9oiVDdaMpo2MMY"))
}
