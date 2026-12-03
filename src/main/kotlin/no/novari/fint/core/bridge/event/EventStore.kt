package no.novari.fint.core.bridge.event

import no.fint.event.model.Event
import java.time.Duration

interface EventStore {
    fun add(
        corrId: String,
        event: Event<Any>,
    )

    fun update(corrId: String): Boolean

    fun remove(corrId: String): Boolean
}

/**
 * How long the bridge keeps an event. The values are the same as in Core 1.
 * [STATUS] is the wait for the first status from the adapter.
 * [RESPONSE] is the wait for the response after the adapter accepts the event.
 */
object EventTtl {
    val STATUS: Duration = Duration.ofMinutes(2)
    val RESPONSE: Duration = Duration.ofMinutes(15)
}
