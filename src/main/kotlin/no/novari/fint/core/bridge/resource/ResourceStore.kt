package no.novari.fint.core.bridge.resource

interface ResourceStore {
    fun add(
        id: String,
        hash: ResourceHash,
    ): Boolean

    fun remove(id: String): Boolean

    fun get(id: String): ResourceHash?
}

/** The first 8 bytes of an SHA-256 hashed resource */
@JvmInline
value class ResourceHash(
    val value: Long,
)
