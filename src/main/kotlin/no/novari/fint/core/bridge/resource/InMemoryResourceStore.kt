package no.novari.fint.core.bridge.resource

import no.novari.fint.core.model.FintResourceRef
import org.springframework.stereotype.Repository
import java.util.concurrent.ConcurrentHashMap

@Repository
class InMemoryResourceStore : ResourceStore {
    private val hashesByResource = ConcurrentHashMap<FintResourceRef, Map<String, ResourceHash>>()

    override fun replace(
        key: FintResourceRef,
        hashes: Map<String, ResourceHash>,
    ): SyncResult {
        val old = hashesByResource.put(key, hashes).orEmpty()

        return SyncResult(
            fullSync = old.isEmpty(),
            new = hashes.keys - old.keys,
            changed = hashes.filter { (id, hash) -> id in old && old[id] != hash }.keys,
            deleted = old.keys - hashes.keys,
        )
    }

    override fun remove(key: FintResourceRef) {
        hashesByResource.remove(key)
    }
}
