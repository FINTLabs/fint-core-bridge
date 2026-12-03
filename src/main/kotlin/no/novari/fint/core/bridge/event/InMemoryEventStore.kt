package no.novari.fint.core.bridge.event

import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import com.github.benmanes.caffeine.cache.Expiry
import no.fint.event.model.Event
import no.novari.fint.core.bridge.config.EventProperties
import org.springframework.stereotype.Component

/**
 * An in-memory [EventStore] cache.
 * We use Caffeine cache for built-in TTL.
 * On write the TTL should be 2 minutes, then 15 minutes for an update.
 */
@Component
class InMemoryEventStore(
    private val properties: EventProperties,
) : EventStore {
    private val cache: Cache<String, Event<*>> =
        Caffeine
            .newBuilder()
            .maximumSize(100)
            .expireAfter(Expiry.creating { _, _ -> properties.cache.initialTtl })
            .build()

    private val expiration = cache.policy().expireVariably().orElseThrow()

    override fun add(
        corrId: String,
        event: Event<Any>,
    ) = cache.put(corrId, event)

    override fun update(corrId: String) = expiration.setExpiresAfter(corrId, properties.cache.updateTtl)

    override fun remove(corrId: String) = cache.invalidate(corrId)
}
