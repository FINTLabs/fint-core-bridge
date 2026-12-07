package no.novari.fint.core.bridge.resource

interface ResourceStore {
    fun replace(
        resourceName: String,
        hashes: Map<String, ResourceHash>,
    ): SyncResult
}

data class SyncResult(
    val new: Set<String>,
    val changed: Set<String>,
    val deleted: Set<String>,
)

/** The first 8 bytes of an SHA-256 hashed resource */
@JvmInline
value class ResourceHash(
    val value: Long,
)
