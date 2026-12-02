package no.novari.fint.core.bridge.sse

import org.springframework.stereotype.Service
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

@Service
class SseService(
    private val sseStore: SseStore
) {
    fun subscribe(
        id: String,
        orgId: String,
        client: String,
    ): SseEmitter = FintSseEmitter(id, client).also { sseStore.add(orgId, it) }
}
