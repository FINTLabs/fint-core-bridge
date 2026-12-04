package no.novari.fint.core.bridge.sse

import no.fint.event.model.Event
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.BDDMockito.willThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.spy
import org.mockito.Mockito.verify
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.io.IOException

class FintSseEmittersTest {
    @Test
    fun `the oldest emitter is removed and completed when the limit is exceeded`() {
        val emitters = FintSseEmitters()
        val oldest = spy(FintSseEmitter("123", "test"))
        emitters.add(oldest)

        repeat(FintSseEmitters.MAX_EMITTERS_SIZE - 1) { emitters.add(FintSseEmitter("other-$it", "test")) }
        assertTrue(oldest in emitters.emitters)
        verify(oldest, never()).complete()

        emitters.add(FintSseEmitter("one-too-many", "test"))
        assertFalse(oldest in emitters.emitters)
        verify(oldest).complete()
    }

    @Test
    fun `broadcast sends the SseEmitter event builder`() {
        val emitter = mock(FintSseEmitter::class.java)
        val emitters = FintSseEmitters().apply { add(emitter) }

        emitters.broadcast(Event<Any>("test.no", "administrasjon-personal", "GET_ALL_PERSON", "CACHE_SERVICE"))

        verify(emitter).send(any(SseEmitter.SseEventBuilder::class.java))
    }

    @Test
    fun `a failed send removes the emitter`() {
        val broken = mock(FintSseEmitter::class.java)
        val healthy = mock(FintSseEmitter::class.java)
        willThrow(IOException("closed")).given(broken).send(any(SseEmitter.SseEventBuilder::class.java))
        val emitters =
            FintSseEmitters().apply {
                add(broken)
                add(healthy)
            }

        emitters.broadcast(Event<Any>("test.no", "administrasjon-personal", "GET_ALL_PERSON", "CACHE_SERVICE"))

        assertFalse(broken in emitters.emitters)
        assertTrue(healthy in emitters.emitters)
        verify(healthy).send(any(SseEmitter.SseEventBuilder::class.java))
    }
}
