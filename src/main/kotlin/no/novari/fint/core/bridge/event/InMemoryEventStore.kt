package no.novari.fint.core.bridge.event

import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import com.github.benmanes.caffeine.cache.Expiry
import com.github.benmanes.caffeine.cache.Ticker
import no.fint.event.model.Event
import org.springframework.stereotype.Component

/**
 * An in-memory [EventStore] cache.
 * We use Caffeine cache for built-in TTL.
 * On write the TTL should be [EventTtl.STATUS] then [EventTtl.RESPONSE] for an update.
 */
@Component
class InMemoryEventStore(
    ticker: Ticker = Ticker.systemTicker(), // used for testing
) : EventStore {
    private val cache: Cache<String, Event<*>> =
        Caffeine
            .newBuilder()
            .ticker(ticker)
            .maximumSize(100)
            .expireAfter(Expiry.creating { _, _ -> EventTtl.STATUS })
            .build()

    private val expiration = cache.policy().expireVariably().orElseThrow()

    override fun add(
        corrId: String,
        event: Event<Any>,
    ) = cache.put(corrId, event)

    override fun update(corrId: String): Boolean {
        val found = cache.getIfPresent(corrId) != null
        if (found) expiration.setExpiresAfter(corrId, EventTtl.RESPONSE)
        return found
    }

    override fun remove(corrId: String) = cache.asMap().remove(corrId) != null

    fun get(corrId: String): Event<*>? = cache.getIfPresent(corrId)
}
