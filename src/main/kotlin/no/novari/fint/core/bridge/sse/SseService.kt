package no.novari.fint.core.bridge.sse

import no.novari.fint.core.bridge.event.EventScheduler
import no.novari.fint.core.bridge.org.OrgStore
import org.springframework.stereotype.Service
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

@Service
class SseService(
    private val sseStore: SseStore,
    private val orgStore: OrgStore,
    private val eventScheduler: EventScheduler,
) {
    fun subscribe(
        id: String,
        orgId: String,
        client: String,
    ): SseEmitter =
        FintSseEmitter(id, client).also {
            sseStore.add(orgId, it)
            if (orgStore.add(orgId)) eventScheduler.scheduleGetEvents(orgId)
        }
}
