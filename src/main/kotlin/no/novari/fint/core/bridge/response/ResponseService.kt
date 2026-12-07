package no.novari.fint.core.bridge.response

import no.fint.event.model.Event
import no.novari.fint.core.bridge.event.EventStore
import no.novari.fint.core.bridge.event.resourceName
import no.novari.fint.core.bridge.resource.ResourceHash
import no.novari.fint.core.bridge.resource.ResourceHasher
import no.novari.fint.core.bridge.resource.ResourceStore
import no.novari.fint.core.bridge.resource.mainIdField
import no.novari.fint.core.model.FintModel
import no.novari.fint.core.model.FintResourceRef
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/** This class receives all data from Core 1 adapters and is handled in [handleResponse] function. */
@Service
class ResponseService(
    private val eventStore: EventStore,
    private val resourceStore: ResourceStore,
    private val resourceHasher: ResourceHasher,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun handleResponse(
        domainName: String,
        packageName: String,
        event: Event<*>,
    ): Boolean {
        if (!eventStore.remove(event.corrId)) return false

        val resourceName = event.resourceName() ?: return true
        val idField = FintModel.byPath(domainName, packageName, resourceName)?.mainIdField()
        if (idField == null) {
            // Give metric & alert? This is breaking if it's not working.
            logger.warn("No main id for {}/{}/{}, the response is ignored", domainName, packageName, resourceName)
            return true
        }

        val key = FintResourceRef(domainName, packageName, resourceName)
        val resources = resourcesById(event, idField)
        val hashes = resources.mapValues { (_, resource) -> ResourceHash(resourceHasher.hash(resource)) }
        val result = resourceStore.replace(key, hashes)

        try {
            // Send to Core 2
        } catch (e: Exception) {
            // The store has the new hashes, but Core 2 does not have the data. Start again with a full sync.
            resourceStore.remove(key)
            throw e
        }
        return true
    }

    /** Keeps one resource for each id. A resource without the id is skipped, and hte last one wins for a repeated id. */
    private fun resourcesById(
        event: Event<*>,
        idField: String,
    ): Map<String, Any> {
        val data = event.data.orEmpty()
        val resources = LinkedHashMap<String, Any>()
        data.filterNotNull().forEach { resource ->
            val id = idValueOf(resource, idField) ?: return@forEach
            resources[id] = resource
        }

        val skipped = data.size - resources.size
        if (skipped > 0) logger.warn("{}: {} resources have no {} or a repeated id", event.action, skipped, idField)
        return resources
    }

    /** Gets the identifier value of the specified [idField] in [resource]. We cast because it's faster than using converting with JsonMapper. */
    private fun idValueOf(
        resource: Any?,
        idField: String,
    ): String? {
        val identifikator = (resource as? Map<*, *>)?.get(idField) as? Map<*, *>
        return (identifikator?.get("identifikatorverdi") as? String)?.takeIf { it.isNotBlank() }
    }
}
