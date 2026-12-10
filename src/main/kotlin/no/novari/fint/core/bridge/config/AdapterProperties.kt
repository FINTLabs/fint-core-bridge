package no.novari.fint.core.bridge.config

import no.fintlabs.adapter.models.AdapterCapability
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("fint.bridge.adapter")
class AdapterProperties(
    val adapterId: String = "fint-core-bridge",
    val heartbeatIntervalInMinutes: Int = 2,
    val username: String,
    val password: String,
    val capabilities: Map<String, AdapterCapability>,
) {
    fun adapterCapabilityToSet() = HashSet(capabilities.values)
}
