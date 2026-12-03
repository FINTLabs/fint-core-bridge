package no.novari.fint.core.bridge.event

import no.novari.fint.core.bridge.config.EventProperties
import no.novari.fint.core.model.FintServedResource
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.scheduling.TaskScheduler
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class EventScheduler(
    private val eventProperties: EventProperties,
    private val taskScheduler: TaskScheduler,
) {
    /**
     * Schedules the GET_ALL events in the same way as a Core 1 consumer.
     * The first resource of a component starts one [EventProperties.interval] after startup.
     * Each next resource starts one [EventProperties.gap] later.
     * Every resource then repeats each [EventProperties.interval].
     */
    @EventListener(ApplicationReadyEvent::class)
    fun scheduleJobs() {
        val now = Instant.now()
        eventProperties.components.forEach { component ->
            component.resources
                .sortedBy { it.ref.resourceName }
                .forEachIndexed { index, resource ->
                    val start = now
                        .plus(eventProperties.interval)
                        .plus(eventProperties.gap.multipliedBy(index.toLong()))
                    taskScheduler.scheduleAtFixedRate({ sendGetAll(resource) }, start, eventProperties.interval)
                }
        }
    }

    private fun sendGetAll(resource: FintServedResource) {
        // placeholder for the actual get all logic, should exist in another class
    }

}
