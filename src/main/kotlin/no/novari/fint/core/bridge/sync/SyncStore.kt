package no.novari.fint.core.bridge.sync

import java.time.Instant

interface SyncStore {
    fun add(
        key: SyncKey,
        timestamp: Instant,
    ): Boolean

    fun get(key: SyncKey): Instant?
}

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
