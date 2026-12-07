package no.novari.fint.core.bridge.response

import no.fint.event.model.Event
import no.novari.fint.core.bridge.event.EventStore
import no.novari.fint.core.bridge.event.resourceName
import no.novari.fint.core.bridge.resource.ResourceHasher
import no.novari.fint.core.bridge.resource.ResourceStore
import no.novari.fint.core.model.FintModel
import org.springframework.stereotype.Service
import tools.jackson.databind.json.JsonMapper

/** This class receives all data from Core 1 adapters and is handled in [handleResponse] function. */
@Service
class ResponseService(
    private val eventStore: EventStore,
    private val resourceStore: ResourceStore,
    private val resourceHasher: ResourceHasher,
    private val jsonMapper: JsonMapper,
) {
    // GET_ALL_<resourceName>
    fun handleResponse(
        domainName: String,
        packageName: String,
        event: Event<*>,
    ): Boolean {
        val resourceName = event.resourceName() ?: return true
        if (eventStore.remove(event.corrId)) {

            // if syncregistry.lastsync er null, sett til now()
            // IF syncRegistry.lastSync is less than 7 days ago?
            val changed = listOf<Any>()
            val deleted = listOf<Any>()

            event.data.forEach { resource ->
                // Gjør om til en hash
                val hash = resourceHasher.hash(resource)
//                val id = idFromResource()
                val model = FintModel.byPath(domainName, packageName, resourceName)
                val obj = jsonMapper.convertValue(resource, model!!.type.java)
                val idField = obj.metadata.idFields.first()

            }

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


    private fun idFromResource(resource: Any, path: ) {
        // ut i fra action, konverter til objekt. Så hent ut id
        FintModel.byPath()
    }
}
