package no.novari.fint.core.bridge.sse

import no.novari.fint.core.bridge.sync.RegisterService
import org.springframework.stereotype.Service
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

@Service
class SseService(
    private val sseStore: SseStore,
    private val registerService: RegisterService,
) {
    fun subscribe(
        key: SubscriptionKey,
        id: String,
        client: String,
    ): SseEmitter =
        FintSseEmitter(id, client).also {
            registerService.register(key.orgId) // Register to core2 when the provider registers.
            sseStore.add(key, it)
        }
}
