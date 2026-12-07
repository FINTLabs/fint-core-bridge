package no.novari.fint.core.bridge.resource

import org.springframework.stereotype.Repository

@Repository
class InMemoryResourceStore : ResourceStore {
    private val resources: MutableMap<String, ResourceHash> = mutableMapOf()

    override fun add(
        id: String,
        hash: ResourceHash,
    ): Boolean = resources.put(id, hash) != null

    override fun remove(id: String): Boolean = resources.remove(id) != null

    override fun get(id: String): ResourceHash? = resources[id]
}
