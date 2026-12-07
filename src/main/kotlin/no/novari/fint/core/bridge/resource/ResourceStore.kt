package no.novari.fint.core.bridge.resource

import no.novari.fint.core.model.FintResourceRef

interface ResourceStore {
    fun replace(
        key: FintResourceRef,
        hashes: Map<String, ResourceHash>,
    ): SyncResult

    fun remove(key: FintResourceRef)
}

data class SyncResult(
    val fullSync: Boolean,
    val new: Set<String>,
    val changed: Set<String>,
    val deleted: Set<String>,
)

/** The first 8 bytes of an SHA-256 hashed resource */
@JvmInline
value class ResourceHash(
    val value: Long,
)
