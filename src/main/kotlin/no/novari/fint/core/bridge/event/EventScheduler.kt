package no.novari.fint.core.bridge.event

import no.fint.event.model.Event
import no.novari.fint.core.bridge.config.EventProperties
import no.novari.fint.core.bridge.sse.SseStore
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.scheduling.TaskScheduler
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class EventScheduler(
    private val eventProperties: EventProperties,
    @Qualifier("taskScheduler") private val taskScheduler: TaskScheduler,
    private val eventStore: EventStore,
    private val sseStore: SseStore,
) {
    /**
     * Schedules the GET_ALL events in the same way as a Core 1 consumer.
     * The first resource of a component starts one [EventProperties.interval] after startup.
     * Each next resource starts one [EventProperties.gap] later.
     * Every resource then repeats each [EventProperties.interval].
     */
    fun scheduleGetEvents(orgId: String) {
        val now = Instant.now()
        eventProperties.components.forEach { component ->
            component.resources
                .sortedBy { it.ref.resourceName }
                .forEachIndexed { index, resource ->
                    val start =
                        now
                            .plus(eventProperties.interval)
                            .plus(eventProperties.gap.multipliedBy(index.toLong()))
                    taskScheduler.scheduleAtFixedRate(
                        { sendGetAll(component.name, resource.ref.resourceName, orgId) },
                        start,
                        eventProperties.interval,
                    )
                }
        }
    }

    private fun sendGetAll(
        component: String,
        resourceName: String,
        orgId: String,
    ) {
        val event = Event<Any>(orgId, component, "GET_ALL_${resourceName.uppercase()}", "CACHE_SERVICE")
        eventStore.add(event)
        sseStore.getAll(orgId)?.broadcast(event)
    }
}
