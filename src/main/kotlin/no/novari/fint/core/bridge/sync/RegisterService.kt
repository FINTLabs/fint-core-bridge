package no.novari.fint.core.bridge.sync

import no.fintlabs.adapter.models.AdapterContract
import no.novari.fint.core.bridge.config.AdapterProperties
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient

@Service
class RegisterService(
    private val restClient: RestClient,
    private val adapterProperties: AdapterProperties,
) {
    fun register(orgId: String) {
        restClient
            .post()
            .uri(REGISTER_PATH)
            .body(
                AdapterContract
                    .builder()
                    .adapterId(adapterProperties.adapterId)
                    .orgId(orgId)
                    .heartbeatIntervalInMinutes(adapterProperties.heartbeatIntervalInMinutes)
                    .username(adapterProperties.credentials.username)
                    .capabilities(adapterProperties.adapterCapabilityToSet())
                    .build(),
            ).retrieve()
            .toBodilessEntity()
    }

    companion object {
        const val REGISTER_PATH = "/register"
    }
}
