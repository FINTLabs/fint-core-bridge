package no.novari.fint.core.bridge.event

import no.fint.event.model.Event
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EventExtensionsTest {
    private fun event(action: String? = null) = Event<Any>().apply { action?.let { this.action = it } }

    @Nested
    inner class WithCaller {
        @Test
        fun `the org and the client are set on the event`() {
            val event = event().withCaller("test.no", "test", source = null)

            assertEquals("test.no", event.orgId)
            assertEquals("test", event.client)
        }

        @Test
        fun `the source is added to the client`() {
            val event = event().withCaller("test.no", "test", source = "vis")

            assertEquals("test vis", event.client)
        }

        @ParameterizedTest
        @ValueSource(strings = ["", " "])
        fun `a blank source is not added to the client`(source: String) {
            val event = event().withCaller("test.no", "test", source)

            assertEquals("test", event.client)
        }

        @Test
        fun `the org and the client of the event are replaced`() {
            val event =
                event().apply {
                    orgId = "old.no"
                    client = "old"
                }

            event.withCaller("test.no", "test", source = null)

            assertEquals("test.no", event.orgId)
            assertEquals("test", event.client)
        }
    }

    @Nested
    inner class IsGetAll {
        @Test
        fun `a GET_ALL action is a get all`() {
            assertTrue(event("GET_ALL_ELEV").isGetAll())
        }

        @ParameterizedTest
        @ValueSource(strings = ["GET_ELEV", "UPDATE_ELEV", "HEALTH", "GET_ALL", "ELEV_GET_ALL_"])
        fun `another action is not a get all`(action: String) {
            assertFalse(event(action).isGetAll())
        }

        @Test
        fun `an event without an action is not a get all`() {
            assertFalse(event().isGetAll())
        }
    }

    @Nested
    inner class ResourceName {
        @Test
        fun `the resource name is the last part of the action`() {
            assertEquals("elev", event("GET_ALL_ELEV").resourceName())
        }

        @Test
        fun `the resource name is in lower case`() {
            assertEquals("personalressurs", event("GET_ALL_PERSONALRESSURS").resourceName())
        }

        @Test
        fun `an action of another type also gives the resource name`() {
            assertEquals("elev", event("UPDATE_ELEV").resourceName())
        }
    }
}
