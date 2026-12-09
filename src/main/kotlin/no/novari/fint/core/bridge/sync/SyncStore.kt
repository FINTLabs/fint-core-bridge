package no.novari.fint.core.bridge.sync

import java.time.Duration
import java.time.Instant

interface SyncStore {
    /**
     * Attempts to add the current timestamp.
     * Returns true based on if the timestamp is new or greater than [SYNC_INTERVAL].
     */
    fun add(
        key: SyncKey,
        timestamp: Instant,
    ): Boolean
}

val SYNC_INTERVAL = Duration.ofDays(7)

@ConsistentCopyVisibility
data class SyncKey private constructor(
    val domainName: String,
    val packageName: String,
    val resourceName: String,
) {
    companion object {
        fun of(
            domainName: String,
            packageName: String,
            resourceName: String,
        ) = SyncKey(domainName.lowercase(), packageName.lowercase(), resourceName.lowercase())
    }
}
