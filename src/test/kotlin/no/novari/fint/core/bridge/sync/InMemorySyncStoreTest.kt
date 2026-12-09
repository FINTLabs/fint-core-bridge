package no.novari.fint.core.bridge.sync

import no.novari.fint.core.model.FintResourceRef
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Unit test for the [InMemorySyncStore].
 * Each test gives the timestamps to the store, so no test waits for the clock.
 */
class InMemorySyncStoreTest {
    private val store = InMemorySyncStore()
    private val key = FintResourceRef.of("administrasjon", "personal", "personalressurs")
    private val otherKey = FintResourceRef.of("administrasjon", "personal", "arbeidsforhold")
    private val start = Instant.parse("2026-12-01T10:00:00Z")
    private val oneSecond = Duration.ofSeconds(1)

    @Nested
    inner class FirstAdd {
        @Test
        fun `the first add of a resource type returns true`() {
            assertTrue(store.add(key, start))
        }

        @Test
        fun `the first add of another resource type returns true`() {
            store.add(key, start)

            assertTrue(store.add(otherKey, start))
        }
    }

    @Nested
    inner class InsideTheInterval {
        @Test
        fun `an add with the same timestamp returns false`() {
            store.add(key, start)

            assertFalse(store.add(key, start))
        }

        @Test
        fun `an add before the end of the interval returns false`() {
            store.add(key, start)

            assertFalse(store.add(key, start + SYNC_INTERVAL - oneSecond))
        }

        @Test
        fun `an add at the end of the interval returns false`() {
            store.add(key, start)

            assertFalse(store.add(key, start + SYNC_INTERVAL))
        }

        @Test
        fun `an add that returns false keeps the stored timestamp`() {
            store.add(key, start)
            store.add(key, start + SYNC_INTERVAL - oneSecond)

            assertTrue(store.add(key, start + SYNC_INTERVAL + oneSecond))
        }
    }

    @Nested
    inner class AfterTheInterval {
        @Test
        fun `an add after the end of the interval returns true`() {
            store.add(key, start)

            assertTrue(store.add(key, start + SYNC_INTERVAL + oneSecond))
        }

        @Test
        fun `an add that returns true stores the new timestamp`() {
            val later = start + SYNC_INTERVAL + oneSecond
            store.add(key, start)
            store.add(key, later)

            assertFalse(store.add(key, later + SYNC_INTERVAL))
            assertTrue(store.add(key, later + SYNC_INTERVAL + oneSecond))
        }

        @Test
        fun `an add for one resource type does not change the interval of another resource type`() {
            store.add(key, start)
            store.add(otherKey, start + SYNC_INTERVAL - oneSecond)

            assertTrue(store.add(key, start + SYNC_INTERVAL + oneSecond))
        }
    }

    @Nested
    inner class AddsAtTheSameTime {
        /** All threads start together and use the same timestamp. Only one of them can add it. */
        @Test
        fun `only one of many adds at the same time returns true`() {
            val threads = 16
            val pool = Executors.newFixedThreadPool(threads)
            try {
                repeat(100) { round ->
                    val roundKey = FintResourceRef.of("administrasjon", "personal", "round$round")
                    val go = CountDownLatch(1)
                    val results =
                        (1..threads).map {
                            pool.submit<Boolean> {
                                go.await()
                                store.add(roundKey, start)
                            }
                        }
                    go.countDown()

                    assertEquals(1, results.count { it.get(5, TimeUnit.SECONDS) })
                }
            } finally {
                pool.shutdownNow()
            }
        }
    }
}
