package no.novari.fint.core.bridge.sync

import no.fintlabs.adapter.models.AdapterContract
import no.novari.fint.core.bridge.config.AdapterProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException

@Service
class RegisterService(
    private val restClient: RestClient,
    private val adapterProperties: AdapterProperties,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun register(orgId: String) {
        val started = System.nanoTime()
        logger.debug("Core2 registration starting: orgId={}, path={}", orgId, REGISTER_PATH)
        try {
            val response =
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
            logger
                .debug(
                    "Core2 registration succeeded: orgId={}, status={}, elapsedMs={}",
                    orgId,
                    response.statusCode.value(),
                    (System.nanoTime() - started) / 1_000_000,
                )
        } catch (error: Exception) {
            logger
                .warn(
                    "Core2 registration failed: orgId={}, status={}, elapsedMs={}, errorType={}",
                    orgId,
                    (error as? RestClientResponseException)?.statusCode?.value(),
                    (System.nanoTime() - started) / 1_000_000,
                    error.javaClass.name,
                )
            throw error
        }
    }

    companion object {
        const val REGISTER_PATH = "/register"
    }
}
