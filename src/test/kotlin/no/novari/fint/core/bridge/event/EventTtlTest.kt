package no.novari.fint.core.bridge.event

import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertEquals

class EventTtlTest {
    @Test
    fun `status TTL is 2 minutes as in Core 1`() {
        assertEquals(Duration.ofMinutes(2), EventTtl.STATUS)
    }

    @Test
    fun `response TTL is 15 minutes as in Core 1`() {
        assertEquals(Duration.ofMinutes(15), EventTtl.RESPONSE)
    }
}
