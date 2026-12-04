package no.novari.fint.core.bridge.sse

import org.springframework.stereotype.Repository
import java.util.concurrent.ConcurrentHashMap

@Repository
class InMemorySseStore : SseStore {
    val emitters: ConcurrentHashMap<SubscriptionKey, FintSseEmitters> = ConcurrentHashMap()

    override fun get(
        key: SubscriptionKey,
        id: String,
    ): FintSseEmitter? = emitters[key]?.get(id)

    /**
     * Adds an emitter to an existing [FintSseEmitters] or creates a new one.
     * We use '!!' at the end of the function because we will always return a [FintSseEmitters].
     * It has to be there because [ConcurrentHashMap] is a Java API, therefore always returns nullable types.
     */
    override fun add(
        key: SubscriptionKey,
        emitter: FintSseEmitter,
    ): FintSseEmitters =
        emitters.compute(key) { _, emitters ->
            emitters?.also { it.add(emitter) } ?: FintSseEmitters().apply { add(emitter) }
        }!!

    override fun getByComponent(
        domainName: String,
        packageName: String,
    ): Map<SubscriptionKey, FintSseEmitters> = emitters.filterKeys { domainName == it.domainName && packageName == it.packageName }
}
