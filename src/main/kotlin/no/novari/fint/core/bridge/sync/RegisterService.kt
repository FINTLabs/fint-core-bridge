package no.novari.fint.core.bridge.sync

import no.fintlabs.adapter.models.AdapterContract
import no.novari.fint.core.bridge.config.AdapterProperties
import no.novari.fint.core.bridge.config.BridgeProperties
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient

@Service
class RegisterService(
    private val restClient: RestClient,
    private val bridgeProperties: BridgeProperties,
    private val adapterProperties: AdapterProperties,
) {
    fun register(orgId: String) {
        restClient
            .post()
            .uri(REGISTER_PATH)
            .body(
                AdapterContract
                    .builder()
                    .adapterId(bridgeProperties.adapterId)
                    .orgId(orgId)
                    .heartbeatIntervalInMinutes(adapterProperties.heartbeatIntervalInMinutes)
                    .username(adapterProperties.username)
                    .capabilities(adapterProperties.adapterCapabilityToSet())
                    .build(),
            ).retrieve()
            .toBodilessEntity()
    }

    companion object {
        const val REGISTER_PATH = "/provider/register"
    }
}
