package no.novari.fint.core.bridge.config

import no.novari.fint.core.bridge.auth.PasswordGrantTokenClient
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient

/**
 * The client for the requests to core 2.
 * It is not in [WebConfig], because the web slice tests load that class, and they have no [AdapterProperties].
 */
@Configuration
class RestClientConfig(
    private val adapterProperties: AdapterProperties,
) {
    @Bean
    fun passwordGrantTokenClient(): PasswordGrantTokenClient =
        PasswordGrantTokenClient(adapterProperties.tokenUri, adapterProperties.credentials)

    @Bean
    fun restClient(tokenClient: PasswordGrantTokenClient): RestClient =
        RestClient
            .builder()
            .baseUrl(adapterProperties.baseUrl)
            .requestInterceptor(tokenClient.bearerInterceptor())
            .build()
}
