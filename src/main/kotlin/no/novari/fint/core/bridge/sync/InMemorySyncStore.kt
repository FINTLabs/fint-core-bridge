package no.novari.fint.core.bridge.sync

import org.springframework.stereotype.Repository
import java.time.Instant

/**
 * Store the timestamp for when a fullsync last happened.
 */
@Repository
class InMemorySyncStore : SyncStore {
    private val syncs: MutableMap<SyncKey, Instant> = mutableMapOf()

    override fun add(
        key: SyncKey,
        timestamp: Instant,
    ): Boolean = syncs.put(key, timestamp) != null

    override fun get(key: SyncKey): Instant? = syncs[key]
}
