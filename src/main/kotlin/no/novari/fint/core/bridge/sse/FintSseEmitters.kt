package no.novari.fint.core.bridge.sse

import no.fint.event.model.Event
import org.slf4j.LoggerFactory
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.util.concurrent.ConcurrentLinkedDeque

private val logger = LoggerFactory.getLogger(FintSseEmitters::class.java)

class FintSseEmitters {
    val emitters: ConcurrentLinkedDeque<FintSseEmitter> = ConcurrentLinkedDeque()

    fun add(emitter: FintSseEmitter) {
        emitters.addFirst(emitter)
        while (emitters.size > MAX_EMITTERS_SIZE) emitters.pollLast()?.complete()
    }

    fun get(id: String): FintSseEmitter? = emitters.find { it.id == id }

    fun broadcast(event: Event<*>) =
        emitters.removeIf { emitter ->
            runCatching { emitter.send(event.toSseEvent()) }
                .onFailure {
                    logger.info("Error sending message to SseEmitter {} {}: {}", emitter.client, emitter.id, it.message)
                    logger.debug("Details: {}", event, it)
                }.isFailure
        }

    /**
     * We return the [SseEmitter.event] builder, this is intentional.
     * It gets finalized within the [SseEmitter.send] function that takes the builder as argument.
     */
    private fun Event<*>.toSseEvent() =
        SseEmitter
            .event()
            .id(corrId)
            .name(action)
            .data(this)
            .reconnectTime(5000L)

    /** The maximum size of emitters, matches Core 1. */
    companion object {
        const val MAX_EMITTERS_SIZE: Int = 5
    }
}
