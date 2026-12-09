package no.novari.fint.core.bridge.response

import no.fint.event.model.Event
import no.novari.fint.core.bridge.event.EventStore
import no.novari.fint.core.bridge.sync.SyncService
import no.novari.fint.core.model.FintResourceRef
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Unit test for the [ResponseService].
 * The service decides if the bridge knows the event and which service gets the response.
 * It does not sync, so the [SyncService] is a mock.
 */
class ResponseServiceTest {
    private val eventStore = mock(EventStore::class.java)
    private val syncService = mock(SyncService::class.java)
    private val responseService = ResponseService(eventStore, syncService)

    private val resources = listOf(mapOf("ansattnummer" to mapOf("identifikatorverdi" to "1")))
    private val resourceRef = FintResourceRef.of("administrasjon", "personal", "personalressurs")

    private fun event(
        action: String? = "GET_ALL_PERSONALRESSURS",
        data: List<Any>? = resources,
    ) = Event<Any>().also { event ->
        event.corrId = "123"
        event.orgId = "test.no"
        event.data = data
        action?.let { event.action = it }
    }

    private fun handle(event: Event<Any>) = responseService.handleResponse("administrasjon", "personal", event)

    @Nested
    inner class UnknownEvent {
        @Test
        fun `a response for an unknown event returns false`() {
            assertFalse(handle(event()))
        }

        @Test
        fun `a response for an unknown event starts no sync`() {
            handle(event())

            verifyNoInteractions(syncService)
        }
    }

    @Nested
    inner class StoredEvent {
        @Test
        fun `a response for a stored event returns true`() {
            given(eventStore.remove("123")).willReturn(true)

            assertTrue(handle(event()))
        }

        @Test
        fun `a response removes the event from the store`() {
            handle(event())

            verify(eventStore).remove("123")
        }
    }

    @Nested
    inner class GetAll {
        @Test
        fun `a GET_ALL response starts a sync for the org and the resource type`() {
            given(eventStore.remove("123")).willReturn(true)

            handle(event())

            verify(syncService).sync("test.no", resourceRef, resources)
        }

        @Test
        fun `a GET_ALL response without data starts a sync with no resources`() {
            given(eventStore.remove("123")).willReturn(true)

            handle(event(data = null))

            verify(syncService).sync("test.no", resourceRef, emptyList())
        }

        @Test
        fun `a domain and a package in upper case start a sync for the same resource type`() {
            given(eventStore.remove("123")).willReturn(true)

            responseService.handleResponse("ADMINISTRASJON", "Personal", event())

            verify(syncService).sync("test.no", resourceRef, resources)
        }
    }

    @Nested
    inner class OtherAction {
        @Test
        fun `a response with another action returns true`() {
            given(eventStore.remove("123")).willReturn(true)

            assertTrue(handle(event(action = "UPDATE_PERSONALRESSURS")))
        }

        @Test
        fun `a response with another action starts no sync`() {
            given(eventStore.remove("123")).willReturn(true)

            handle(event(action = "UPDATE_PERSONALRESSURS"))

            verifyNoInteractions(syncService)
        }

        @Test
        fun `a response without an action starts no sync`() {
            given(eventStore.remove("123")).willReturn(true)

            assertTrue(handle(event(action = null)))
            verifyNoInteractions(syncService)
        }
    }
}
