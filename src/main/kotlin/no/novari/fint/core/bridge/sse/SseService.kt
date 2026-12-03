package no.novari.fint.core.bridge.sse

import no.fint.event.model.Event
import no.novari.fint.core.bridge.event.EventScheduler
import no.novari.fint.core.bridge.org.OrgStore
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

@Service
class SseService(
    private val sseStore: SseStore,
    private val orgStore: OrgStore,
    private val eventScheduler: EventScheduler,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun subscribe(
        id: String,
        orgId: String,
        client: String,
    ): SseEmitter =
        FintSseEmitter(id, client).also {
            sseStore.add(orgId, it)
            if (orgStore.add(orgId)) eventScheduler.scheduleGetEvents(orgId)
        }

    /**
     * Send event to all registered emitters
     */
    fun broadcast(event: Event<*>) {
        val emitters = sseStore.getAll(event.orgId)
        emitters?.forEach {
            try {
                it.send(event.toSseEmitterEvent())
            } catch (e: Exception) {
                logger.info("Error sending message to SseEmitter {} {}: {}", it.client, it.id, e.message)
                logger.debug("Details: {}", event, e)
                emitters.remove(it)
            }
        }
    }

    private fun Event<*>.toSseEmitterEvent() =
        SseEmitter
            .event()
            .id(corrId)
            .name(action)
            .data(this)
            .reconnectTime(5000L)
            .build()
}
