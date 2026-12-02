package no.novari.fint.core.bridge.sse

import org.springframework.stereotype.Service
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.util.concurrent.ConcurrentHashMap

@Service
class SseService {
    val emitters: ConcurrentHashMap<String, FintSseEmitters> = ConcurrentHashMap()

    /**
     * Create a new SseEmitter
     * Put it in existing or new [FintSseEmitters]
     */
    fun subscribe(
        id: String,
        orgId: String,
        client: String,
    ): SseEmitter =
        FintSseEmitter(id, client).also { emitter ->
            emitters.compute(orgId) { _, emitters ->
                emitters?.also { it.add(emitter) } ?: FintSseEmitters().apply { add(emitter) }
            }
        }
}
