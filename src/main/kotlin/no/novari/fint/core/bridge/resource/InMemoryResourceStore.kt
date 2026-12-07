package no.novari.fint.core.bridge.resource

import org.springframework.stereotype.Repository
import java.util.concurrent.ConcurrentHashMap

@Repository
class InMemoryResourceStore : ResourceStore {
    private val hashesByResource = ConcurrentHashMap<String, Map<String, ResourceHash>>()

    override fun replace(
        resourceName: String,
        hashes: Map<String, ResourceHash>,
    ): SyncResult {
        val old = hashesByResource.put(resourceName, hashes).orEmpty()

        return SyncResult(
            new = hashes.keys - old.keys,
            changed = hashes.filter { (id, hash) -> id in old && old[id] != hash }.keys,
            deleted = old.keys - hashes.keys,
        )
    }
}
