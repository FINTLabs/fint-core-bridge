package no.novari.fint.core.bridge.sse

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class SubscriptionKeyTest {
    @Test
    fun `factory function lowercases domain and package names`() {
        val key = SubscriptionKey.of("UTDANNING", "VurDerIng", "test.no")

        assertEquals(key.domainName, key.domainName.lowercase())
        assertEquals(key.packageName, key.packageName.lowercase())
    }

    @Test
    fun `factory function does not mutate orgId`() {
        val key = SubscriptionKey.of("administrasjon", "personal", "TeST.NO")

        assertEquals(key.orgId, "TeST.NO")
    }
}
