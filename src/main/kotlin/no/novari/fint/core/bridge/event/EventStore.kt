package no.novari.fint.core.bridge.event

import no.fint.event.model.Event

interface EventStore {
    fun add(
        corrId: String,
        event: Event<Any>,
    )

    fun update(corrId: String)

    fun remove(corrId: String)
}
