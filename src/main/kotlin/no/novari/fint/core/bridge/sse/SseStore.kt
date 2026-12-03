package no.novari.fint.core.bridge.sse

interface SseStore {
    fun get(
        orgId: String,
        id: String,
    ): FintSseEmitter?

    fun add(
        orgId: String,
        emitter: FintSseEmitter,
    ): FintSseEmitters

    fun getAll(orgId: String): FintSseEmitters?
}

@ConsistentCopyVisibility
data class SubscriptionKey private constructor(
    val domainName: String,
    val packageName: String,
    val orgId: String,
) {
    companion object {
        fun of(
            domainName: String,
            packageName: String,
            orgId: String,
        ) = SubscriptionKey(domainName.lowercase(), packageName.lowercase(), orgId)
    }
}
