package no.novari.fint.core.bridge.event

import no.fint.event.model.Event
import no.novari.fint.core.bridge.config.EventProperties
import no.novari.fint.core.bridge.sse.SseStore
import no.novari.fint.core.bridge.sse.SubscriptionKey
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.scheduling.TaskScheduler
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class EventScheduler(
    private val eventProperties: EventProperties,
    @Qualifier("taskScheduler") private val taskScheduler: TaskScheduler,
    private val sseStore: SseStore,
    private val eventStore: EventStore,
) {
    /**
     * Schedules the GET_ALL events in the same way as a Core 1 consumer.
     * The first resource of a component starts one [EventProperties.interval] after startup.
     * Each next resource starts one [EventProperties.gap] later.
     * Every resource then repeats each [EventProperties.interval].
     */
    @EventListener(ApplicationReadyEvent::class)
    fun scheduleGetEvents() {
        val now = Instant.now()
        eventProperties.components.forEach { component ->
            component.resources
                .sortedBy { it.ref.resourceName }
                .forEachIndexed { index, resource ->
                    taskScheduler.scheduleAtFixedRate(
                        { sendGetAll(component.domainName, component.packageName, resource.ref.resourceName) },
                        startTime(now, index),
                        eventProperties.interval,
                    )
                }
        }
    }

    private fun sendGetAll(
        domainName: String,
        packageName: String,
        resourceName: String,
    ) = sseStore.getByComponent(domainName, packageName).forEach { (key, emitters) ->
        val event = Event<Any>(key.orgId, key.toSource(), resourceName.toEventName(), "CACHE_SERVICE")
        eventStore.add(event)
        emitters.broadcast(event)
    }

    /** A GET_ALL event has to be fully uppercase and formatted this way. */
    private fun String.toEventName() = "GET_ALL_${this.uppercase()}"

    /** The source in the event is the name of the component. Its formatted this way to match Core 1 */
    private fun SubscriptionKey.toSource() = "$domainName-$packageName"

    private fun startTime(
        now: Instant,
        index: Int,
    ) = now
        .plus(eventProperties.interval)
        .plus(eventProperties.gap.multipliedBy(index.toLong()))
}
