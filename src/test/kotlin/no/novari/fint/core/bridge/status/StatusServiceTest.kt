package no.novari.fint.core.bridge.status

import no.fint.event.model.Event
import no.fint.event.model.Status
import no.novari.fint.core.bridge.event.EventStore
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify

class StatusServiceTest {
    private val eventStore = mock(EventStore::class.java)
    private val statusService = StatusService(eventStore)

    private fun event(
        corrId: String,
        status: Status?,
    ) = Event<Any>().apply {
        this.corrId = corrId
        this.status = status
    }

    @Test
    fun `an accepted status updates a stored event`() {
        given(eventStore.update("123")).willReturn(true)

        val updated = statusService.updateStatus(event("123", Status.ADAPTER_ACCEPTED))

        assertTrue(updated)
        verify(eventStore, never()).remove("123")
    }

    @Test
    fun `an accepted status returns false for an unknown event`() {
        val updated = statusService.updateStatus(event("unknown", Status.ADAPTER_ACCEPTED))

        assertFalse(updated)
        verify(eventStore).update("unknown")
        verify(eventStore, never()).remove("unknown")
    }

    @ParameterizedTest
    @EnumSource(Status::class, mode = EnumSource.Mode.EXCLUDE, names = ["ADAPTER_ACCEPTED"])
    fun `any other status than adapter accepted removes a stored event`(status: Status) {
        given(eventStore.remove("123")).willReturn(true)

        val removed = statusService.updateStatus(event("123", status))

        assertTrue(removed)
        verify(eventStore, never()).update("123")
    }

    @ParameterizedTest
    @EnumSource(Status::class, mode = EnumSource.Mode.EXCLUDE, names = ["ADAPTER_ACCEPTED"])
    fun `any other status than adapter accepted returns false for an unknown event`(status: Status) {
        val removed = statusService.updateStatus(event("unknown", status))

        assertFalse(removed)
        verify(eventStore).remove("unknown")
        verify(eventStore, never()).update("unknown")
    }

    @Test
    fun `a missing status removes the event`() {
        given(eventStore.remove("123")).willReturn(true)

        val removed = statusService.updateStatus(event("123", status = null))

        assertTrue(removed)
        verify(eventStore, never()).update("123")
    }

    @Test
    fun `a status without a corrId throws`() {
        assertThrows<NullPointerException> { statusService.updateStatus(Event<Any>()) }
    }
}
