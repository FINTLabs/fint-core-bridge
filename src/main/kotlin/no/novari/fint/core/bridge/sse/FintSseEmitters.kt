package no.novari.fint.core.bridge.sse

import java.util.concurrent.ConcurrentLinkedDeque

class FintSseEmitters : Iterable<FintSseEmitter> {
    val maxSize: Int = 5
    val emitters: ConcurrentLinkedDeque<FintSseEmitter> = ConcurrentLinkedDeque()

    fun add(emitter: FintSseEmitter) {
        emitters.addFirst(emitter)
        while (emitters.size > maxSize) emitters.pollLast()
    }

    fun remove(emitter: FintSseEmitter?) = emitters.remove(emitter)

    fun get(id: String): FintSseEmitter? = emitters.find { it.id == id }

    override fun iterator(): Iterator<FintSseEmitter> = emitters.iterator()
}
