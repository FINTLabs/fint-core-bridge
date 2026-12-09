package no.novari.fint.core.bridge.sync

import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.test.assertEquals

class SyncIntervalTest {
    @Test
    fun `the time between two full syncs is 7 days`() {
        assertEquals(Duration.ofDays(7), SYNC_INTERVAL)
    }
}
