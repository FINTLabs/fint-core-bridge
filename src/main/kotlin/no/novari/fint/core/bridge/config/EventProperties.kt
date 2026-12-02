package no.novari.fint.core.bridge.config

import no.novari.fint.core.model.FintModel
import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration


/**
 * How often a GET_ALL event is sent to the SSE emitters.
 * The standard core 1 setup is an [interval] of 15 minutes and [gap] of 100 seconds.
 */
@ConfigurationProperties("fint.bridge.event")
data class EventProperties(
    val components: List<Component> = listOf(),
    val interval: Duration = Duration.ofMinutes(15),
    val gap: Duration = Duration.ofSeconds(100)
)

data class Component(
    val domainName: String,
    val packageName: String,
) {
    val resources = FintModel.resourcesIn(domainName, packageName)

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