package no.novari.fint.core.bridge.config

import no.fintlabs.adapter.models.AdapterCapability
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("fint.bridge.adapter")
class AdapterProperties(
    val adapterId: String = "fint-core-bridge",
    val heartbeatIntervalInMinutes: Int = 2,
    val baseUrl: String,
    val tokenUri: String = "https://idp.felleskomponent.no/nidp/oauth/nam/token?resourceServer=fint-api",
    val credentials: Credentials,
    val capabilities: Map<String, AdapterCapability>,
) {
    fun adapterCapabilityToSet() = HashSet(capabilities.values)

    /** The values the bridge needs to get an access token from the FINT IDP. */
    class Credentials(
        val username: String,
        val password: String,
        val clientId: String,
        val clientSecret: String,
    )
}
