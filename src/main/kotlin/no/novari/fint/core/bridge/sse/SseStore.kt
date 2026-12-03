package no.novari.fint.core.bridge.sse

interface SseStore {
    fun get(
        key: SubscriptionKey,
        id: String,
    ): FintSseEmitter?

    fun add(
        key: SubscriptionKey,
        emitter: FintSseEmitter,
    ): FintSseEmitters

    fun getAll(key: SubscriptionKey): FintSseEmitters?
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
