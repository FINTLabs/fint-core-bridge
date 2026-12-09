package no.novari.fint.core.bridge.sync

import no.novari.fint.core.model.FintResourceRef
import java.time.Duration
import java.time.Instant

interface SyncStore {
    /**
     * Attempts to add the current timestamp.
     * Returns true based on if the timestamp is new or greater than [SYNC_INTERVAL].
     */
    fun add(
        key: FintResourceRef,
        timestamp: Instant,
    ): Boolean
}

val SYNC_INTERVAL: Duration = Duration.ofDays(7)
