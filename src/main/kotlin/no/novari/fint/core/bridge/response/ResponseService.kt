package no.novari.fint.core.bridge.response

import no.fint.event.model.Event
import no.novari.fint.core.bridge.event.EventStore
import no.novari.fint.core.bridge.event.isGetAll
import no.novari.fint.core.bridge.event.resourceName
import no.novari.fint.core.bridge.sync.SyncService
import no.novari.fint.core.model.FintResourceRef
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * This class receives all responses from Core 1 Events.
 * It sends the event type to its corresponding service.
 * For example a GET_ALL event gets sent to [SyncService].
 */
@Service
class ResponseService(
    private val eventStore: EventStore,
    private val syncService: SyncService,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    /** Returns false when the bridge does not know the event. */
    fun handleResponse(
        domainName: String,
        packageName: String,
        event: Event<*>,
    ): Boolean {
        if (!eventStore.remove(event.corrId)) return false

        when {
            event.isGetAll() -> sync(domainName, packageName, event)
            else -> logger.warn("No handler for action {}, the response is ignored", event.action)
        }
        return true
    }

    private fun sync(
        domainName: String,
        packageName: String,
        event: Event<*>,
    ) {
        val resourceName = event.resourceName()
        if (resourceName == null) {
            logger.warn("The action {} has no resource name, the response is ignored", event.action)
            return
        }
        syncService.sync(event.orgId, FintResourceRef.of(domainName, packageName, resourceName), event.data.orEmpty())
        logger.info("{} event is completed for {} organization", event.action, event.orgId)
    }
}
