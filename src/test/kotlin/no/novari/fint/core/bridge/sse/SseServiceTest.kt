package no.novari.fint.core.bridge.sse

import no.novari.fint.core.bridge.sync.RegisterService
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import kotlin.test.assertEquals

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
}
