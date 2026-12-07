package no.novari.fint.core.bridge.resource

interface ResourceStore {
    fun add(): Boolean

    fun remove(): Boolean

    fun get(): ResourceHash
}

/** The first 8 bytes of an SHA-256 hashed resource */
@JvmInline
value class ResourceHash(
    val value: Long,
)
