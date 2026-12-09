package no.novari.fint.core.bridge.sync

import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/** Stores the timestamps for when a full-sync last occurred for [SyncKey]. */
@Repository
class InMemorySyncStore : SyncStore {
    private val syncTimestamps: ConcurrentHashMap<SyncKey, Instant> = ConcurrentHashMap()

    override fun add(
        key: SyncKey,
        timestamp: Instant,
    ): Boolean {
        var added = false
        syncTimestamps.compute(key) { _, stored ->
            stored?.takeIf { it >= timestamp - SYNC_INTERVAL } ?: timestamp.also { added = true }
        }
        return added
    }
}
