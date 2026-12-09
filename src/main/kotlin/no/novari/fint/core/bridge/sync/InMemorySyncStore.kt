package no.novari.fint.core.bridge.sync

import no.novari.fint.core.model.FintResourceRef
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/** Stores the timestamps for when a full-sync last occurred for [FintResourceRef]. */
@Repository
class InMemorySyncStore : SyncStore {
    private val syncTimestamps: ConcurrentHashMap<FintResourceRef, Instant> = ConcurrentHashMap()

    override fun add(
        key: FintResourceRef,
        timestamp: Instant,
    ): Boolean {
        var added = false
        syncTimestamps.compute(key) { _, stored ->
            stored?.takeIf { it >= timestamp - SYNC_INTERVAL } ?: timestamp.also { added = true }
        }
        return added
    }
}
