package no.novari.fint.core.bridge.sync

import no.novari.fint.core.bridge.resource.ResourceHash
import no.novari.fint.core.bridge.resource.ResourceHasher
import no.novari.fint.core.bridge.resource.ResourceStore
import no.novari.fint.core.bridge.resource.mainIdField
import no.novari.fint.core.model.FintModel
import no.novari.fint.core.model.FintResourceRef
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant

/** This class syncs all resources of one resource type. It finds what changed since the last sync of that type. */
@Service
class SyncService(
    private val resourceStore: ResourceStore,
    private val resourceHasher: ResourceHasher,
    private val syncSender: SyncSender,
    private val syncStore: SyncStore,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    /** The [data] must hold all resources of the resource type, because a resource that is not there counts as deleted. */
    fun sync(
        orgId: String,
        resourceRef: FintResourceRef,
        data: List<Any?>,
    ) {
        val idField = FintModel.byPath(resourceRef)?.mainIdField()
        if (idField == null) {
            // Give metric & alert? This is breaking if it's not working.
            logger.warn("No main id for {}, the data is ignored", resourceRef.path())
            return
        }

        val resources = resourcesById(resourceRef, data, idField)
        val hashes = resources.mapValues { (_, resource) -> ResourceHash(resourceHasher.hash(resource)) }
        val result = resourceStore.replace(resourceRef, hashes)

        try {
            if (syncStore.add(resourceRef, Instant.now())) {
                syncSender.fullSync(orgId, resourceRef, resources)
            } else {
                syncSender.deltaSync(
                    orgId,
                    resourceRef,
                    resources.filterKeys { it in result.new || it in result.changed },
                )
                syncSender.deleteSync(orgId, resourceRef, result.deleted)
            }
        } catch (e: Exception) {
            // The store has the new hashes, but Core 2 does not have the data. Start again with a full sync by deleting key.
            resourceStore.remove(resourceRef)
            throw e
        }
    }

    /** Keeps one resource for each id. A resource without the id is skipped, and the last one wins for a repeated id. */
    private fun resourcesById(
        key: FintResourceRef,
        data: List<Any?>,
        idField: String,
    ): Map<String, Any> {
        val resources = mutableMapOf<String, Any>()
        data.filterNotNull().forEach { resource ->
            val id = idValueOf(resource, idField) ?: return@forEach
            resources[id] = resource
        }

        val skipped = data.size - resources.size
        if (skipped > 0) logger.warn("{}: {} resources have no {} or a repeated id", key.path(), skipped, idField)
        return resources
    }

    /**
     * Gets the identifier value of the specified [idField] in [resource].
     * We cast because it's faster than converting with JsonMapper and safes us a kotlin Jackson dependency.
     */
    private fun idValueOf(
        resource: Any?,
        idField: String,
    ): String? {
        val identifikator = (resource as? Map<*, *>)?.get(idField) as? Map<*, *>
        return (identifikator?.get("identifikatorverdi") as? String)?.takeIf { it.isNotBlank() }
    }

    private fun FintResourceRef.path() = "$domainName/$packageName/$resourceName"
}
