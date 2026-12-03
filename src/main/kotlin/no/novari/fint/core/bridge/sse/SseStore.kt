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
