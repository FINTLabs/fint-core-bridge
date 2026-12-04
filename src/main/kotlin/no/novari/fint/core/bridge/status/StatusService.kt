package no.novari.fint.core.bridge.status

import no.fint.event.model.Event
import no.fint.event.model.Status
import no.novari.fint.core.bridge.event.EventStore
import org.springframework.stereotype.Service

@Service
class StatusService(
    private val eventStore: EventStore,
) {
    fun updateStatus(event: Event<*>): Boolean =
        if (event.status == Status.ADAPTER_ACCEPTED) {
            eventStore.update(event.corrId)
        } else {
            eventStore.remove(event.corrId)
        }
}
