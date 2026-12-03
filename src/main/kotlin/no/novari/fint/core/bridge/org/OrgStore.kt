package no.novari.fint.core.bridge.org

interface OrgStore {
    fun add(orgId: String): Boolean

    fun getAll(): Collection<String>
}
