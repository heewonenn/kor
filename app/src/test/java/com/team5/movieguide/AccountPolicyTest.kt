package com.team5.movieguide

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountPolicyTest {
    @Test fun guestRetainsOriginalStorage() {
        assertEquals("", accountSuffix("project", null))
    }

    @Test fun accountStorageIsStableAndIsolated() {
        val suffix = accountSuffix("app1", "abc/123")
        assertTrue(suffix.matches(Regex("_[a-f0-9]{64}")))
        assertEquals(suffix, accountSuffix("app1", "abc/123"))
        assertNotEquals(suffix, accountSuffix("app1", "abc/124"))
        assertNotEquals(suffix, accountSuffix("app2", "abc/123"))
    }

    @Test fun rejectsMissingRequirements() {
        listOf("", "Ab!3", "abcd1234!?ef", "ABCD1234!?EF", "NoDigitsHere!",
            "NoSymbolHere9", "NoSymbolHere9 ", "Aa1!".repeat(8), "Ab!3" + "x".repeat(126) + "yz"
        ).forEach { assertEquals(Strength.WEAK, passwordStrength(it)) }
    }

    @Test fun distinguishesValidAndLongerPasswords() {
        assertEquals(Strength.MEDIUM, passwordStrength("Abcd!2345efg"))
        assertEquals(Strength.STRONG, passwordStrength("Көктем-Жаз!2048+тау"))
    }
}
