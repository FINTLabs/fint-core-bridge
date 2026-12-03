package no.novari.fint.core.bridge.event

import no.fint.event.model.Event
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.assertNull
import java.time.Duration
import java.util.concurrent.atomic.AtomicLong

/**
 * Unit test for the [InMemoryEventStore].
 * Since we are testing timings we use an [AtomicLong] as our clock.
 * That way we can manipulate time manually without having to wait.
 */
class InMemoryEventStoreTest {
    private val now = AtomicLong()
    private val store = InMemoryEventStore { now.get() }

    private fun advance(duration: Duration) = now.addAndGet(duration.toNanos())

    @Nested
    inner class Add {
        @Test
        fun `add stores the event`() {
            store.add("123", Event<Any>())

            assertNotNull(store.get("123"))
        }

        @Test
        fun `event expires after the status TTL`() {
            store.add("123", Event<Any>())

            advance(EventTtl.STATUS.minus(Duration.ofSeconds(1)))
            assertNotNull(store.get("123"))

            advance(Duration.ofSeconds(2))
            assertNull(store.get("123"))
        }
    }

    @Nested
    inner class Update {
        @Test
        fun `update returns true for a stored event`() {
            store.add("123", Event<Any>())

            assertTrue(store.update("123"))
        }

        @Test
        fun `update returns false for an unknown corrId`() {
            assertNull(store.get("unknown"))
            assertFalse(store.update("unknown"))
        }

        @Test
        fun `update returns false for an expired event`() {
            store.add("123", Event<Any>())

            advance(EventTtl.STATUS.plusSeconds(1))

            assertFalse(store.update("123"))
        }

        @Test
        fun `updated event expires after the response TTL`() {
            store.add("123", Event<Any>())
            store.update("123")

            advance(EventTtl.RESPONSE.minusSeconds(1))
            assertNotNull(store.get("123"))

            advance(Duration.ofSeconds(2))
            assertNull(store.get("123"))
        }

        @Test
        fun `response TTL starts at the time of the update`() {
            store.add("123", Event<Any>())
            advance(Duration.ofMinutes(1))

            store.update("123")

            advance(EventTtl.RESPONSE.minusSeconds(1)) // 15:59 after the add
            assertNotNull(store.get("123"))

            advance(Duration.ofSeconds(2)) // 16:01 after the add
            assertNull(store.get("123"))
        }
    }

    @Nested
    inner class Remove {
        @Test
        fun `remove returns true for a stored event`() {
            store.add("123", Event<Any>())
            assertTrue(store.remove("123"))
        }

        @Test
        fun `remove returns false for an unknown corrId`() {
            assertFalse(store.remove("unknown"))
        }

        @Test
        fun `remove returns false for an expired event`() {
            store.add("123", Event<Any>())

            advance(EventTtl.STATUS.plusSeconds(1))

            assertFalse(store.remove("123"))
        }
    }
}
