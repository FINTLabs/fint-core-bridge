package no.novari.fint.core.bridge.response

import no.fint.event.model.Event
import no.novari.fint.core.bridge.event.EventStore
import no.novari.fint.core.bridge.event.resourceName
import no.novari.fint.core.bridge.resource.ResourceHasher
import no.novari.fint.core.bridge.resource.ResourceStore
import org.springframework.stereotype.Service

/** This class receives all data from Core 1 adapters and is handled in [handleResponse] function. */
@Service
class ResponseService(
    private val eventStore: EventStore,
    private val resourceStore: ResourceStore,
    private val resourceHasher: ResourceHasher,
) {
    // GET_ALL_<resourceName>
    fun handleResponse(
        domainName: String,
        packageName: String,
        event: Event<*>,
    ): Boolean =
        if (eventStore.remove(event.corrId)) {
            val resourceName = event.resourceName()
            // IF syncRegistry.lastSync is less than 7 days ago?
            event.data.forEach { resource ->
                val hash = resourceHasher.hash(resource)
            }

            // Gjør om til en hash

            // Er første sync i tjenesten eller 7 dager siden siste sync?
            // Ja - Overskriv hele hash cachet
            // Send all data til Fint som Full-sync

            // Nei ->
            // Er hash i cachet?
            // Ja, er den endret?
            // Ja - delta update
            // Nei - skip
            // Nei, delta update
            true
        } else {
            false
        }
}
