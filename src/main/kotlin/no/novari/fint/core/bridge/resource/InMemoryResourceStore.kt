package no.novari.fint.core.bridge.resource

import org.springframework.stereotype.Repository

@Repository
class InMemoryResourceStore : ResourceStore {
    private val resources: MutableMap<ResourceKey, ResourceHash> = mutableMapOf()

    override fun add(
        key: ResourceKey,
        hash: ResourceHash,
    ): Boolean = resources.put(key, hash) != null

    override fun remove(key: ResourceKey): Boolean = resources.remove(key) != null

    override fun get(key: ResourceKey): ResourceHash? = resources[key]
}
