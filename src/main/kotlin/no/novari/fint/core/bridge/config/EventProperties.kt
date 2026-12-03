package no.novari.fint.core.bridge.config

import no.novari.fint.core.model.FintModel
import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

/**
 * How often and which [components] the service sends GET_ALL events to its SSE emitters.
 * The [interval] is how often we start the sending of the GET_ALL events.
 * The [gap] is the gap between each resource's GET_ALL event.
 */
@ConfigurationProperties("fint.bridge.event")
data class EventProperties(
    val components: List<Component> = listOf(),
    val interval: Duration = Duration.ofMinutes(15),
    val gap: Duration = Duration.ofSeconds(100),
    val cache: CacheProperties = CacheProperties(),
)

data class CacheProperties(
    val initialTtl: Duration = Duration.ofMinutes(2),
    val updateTtl: Duration = Duration.ofMinutes(15),
)

data class Component(
    val domainName: String,
    val packageName: String,
) {
    val resources = FintModel.resourcesIn(domainName, packageName)
    val name = "$domainName-$packageName"

    companion object {
        private val separatorDelimiter = Regex("[._ -]+")

        /**
         * Parses the value of the set configuration in application.yaml
         * Spring uses the @JvmStatic [from] function to convert a string into a given type.
         */
        @JvmStatic
        fun from(value: String): Component {
            val parts = value.trim().split(separatorDelimiter)
            require(parts.size == 2) { "A component should only contain 2 parts, got: $value" }

            val (domainName, packageName) = parts.take(2)
            require(FintModel.refsIn(domainName, packageName).isNotEmpty()) { "Value: $value is not a valid component" }

            return Component(domainName, packageName)
        }
    }
}
