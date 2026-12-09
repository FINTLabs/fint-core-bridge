package no.novari.fint.core.bridge.config

import no.fintlabs.adapter.models.AdapterCapability
import org.springframework.boot.context.properties.ConfigurationProperties
import java.util.HashSet

@ConfigurationProperties("fint.bridge.adapter")
class AdapterProperties(
    val heartbeatIntervalInMinutes: Int = 2,
    val username: String? = null,
    val password: String? = null,
    val registrationId: String? = null,
    val debug: Boolean = false,
    val capabilities: Map<String, AdapterCapability>,
) {
    fun adapterCapabilityToSet() = HashSet(capabilities.values)
}
