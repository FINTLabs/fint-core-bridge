package no.novari.fint.core.bridge.resource

interface ResourceStore {
    fun add(
        key: ResourceKey,
        hash: ResourceHash,
    ): Boolean

    fun remove(key: ResourceKey): Boolean

    fun get(key: ResourceKey): ResourceHash?
}

/** The first 8 bytes of an SHA-256 hashed resource */
@JvmInline
value class ResourceHash(
    val value: Long,
)

@ConsistentCopyVisibility
data class ResourceKey private constructor(
    val resourceName: String,
    val id: String,
) {
    companion object {
        fun of(
            resourceName: String,
            id: String,
        ): ResourceKey = ResourceKey(resourceName.lowercase(), id)
    }
}
