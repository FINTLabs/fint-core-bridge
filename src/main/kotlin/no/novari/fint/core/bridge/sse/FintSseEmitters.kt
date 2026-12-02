package no.novari.fint.core.bridge.sse

import java.util.concurrent.ConcurrentLinkedDeque

class FintSseEmitters {
    val maxSize: Int = 5
    val emitters: ConcurrentLinkedDeque<FintSseEmitter> = ConcurrentLinkedDeque()

    fun add(emitter: FintSseEmitter?) {
        while (emitters.size >= maxSize) {
            val removed = emitters.removeLast()
            // removeCallback.accept(removed)
        }

        emitters.addFirst(emitter)
    }

    fun remove(emitter: FintSseEmitter?) {
        emitters.remove(emitter)
    }

    fun get(id: String): FintSseEmitter? = emitters.find { it.id == id }
}
