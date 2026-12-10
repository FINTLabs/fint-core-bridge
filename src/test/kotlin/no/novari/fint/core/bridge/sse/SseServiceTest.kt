package no.novari.fint.core.bridge.sse

import no.novari.fint.core.bridge.sync.RegisterService
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import kotlin.test.assertEquals
import kotlin.test.assertSame

class SseServiceTest {
    private val sseStore = mock(SseStore::class.java)
    private val registerService = mock(RegisterService::class.java)
    private val sseService = SseService(sseStore, registerService)

    @Test
    fun `subscribing creates a new FintSseEmitter and stores it in SseStore`() {
        val key = SubscriptionKey.of("administrasjon", "personal", "test.no")

        val emitter = sseService.subscribe(key, "123", "test")

        assertEquals(FintSseEmitter("123", "test"), emitter)
        verify(sseStore).add(key, FintSseEmitter("123", "test"))
    }

    @Test
    fun `subscribing registers the organization before storing the emitter`() {
        val key = SubscriptionKey.of("administrasjon", "personal", "subscriber.no")

        val emitter = sseService.subscribe(key, "123", "test")

        val order = inOrder(registerService, sseStore)
        order.verify(registerService).register("subscriber.no")
        order.verify(sseStore).add(key, emitter as FintSseEmitter)
    }

    @Test
    fun `failed registration propagates the failure without storing the emitter`() {
        val key = SubscriptionKey.of("administrasjon", "personal", "subscriber.no")
        val failure = IllegalStateException("Core 2 registration failed")
        doThrow(failure).`when`(registerService).register("subscriber.no")

        val thrown = assertThrows<IllegalStateException> { sseService.subscribe(key, "123", "test") }

        assertSame(failure, thrown)
        verifyNoInteractions(sseStore)
    }
}
