package no.novari.fint.core.bridge.org

import org.springframework.stereotype.Repository

@Repository
class InMemoryOrgStore : OrgStore {
    private val orgIds: MutableSet<String> = mutableSetOf()

    override fun add(orgId: String): Boolean = orgIds.add(orgId)

    override fun getAll(): Collection<String> = orgIds
}
