package no.novari.fint.core.bridge.auth

import com.fasterxml.jackson.annotation.JsonProperty
import no.novari.fint.core.bridge.config.AdapterProperties
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.client.ClientHttpRequestInterceptor
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.client.body
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** Spring has no Oauth2 Password grant, therefore we have this client to directly communicate with our IDP. */
class PasswordGrantTokenClient(
    private val tokenUri: String,
    private val credentials: AdapterProperties.Credentials,
    private val restClient: RestClient = RestClient.create(),
    private val clock: Clock = Clock.systemUTC(), // used for testing
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private var cached: AccessToken? = null

    /** Gets the cached [AccessToken] or fetch a new one from our IDP. */
    @Synchronized
    fun token(): String {
        val token = cached?.takeIf { it.isValid() } ?: fetch().also { cached = it }

        return token.value
    }

    /** Adds the bearer token to each request, and drops the token when core 2 rejects it. */
    fun bearerInterceptor() =
        ClientHttpRequestInterceptor { request, body, execution ->
            request.headers.setBearerAuth(token())
            execution.execute(request, body).also { if (it.statusCode == HttpStatus.UNAUTHORIZED) evict() }
        }

    /** Forgets the token, so the next request gets a new one. */
    @Synchronized
    private fun evict() {
        logger.debug("Evicting cached core2 access token after HTTP 401")
        cached = null
    }

    private fun AccessToken.isValid() = clock.instant() < expiresAt.minus(EXPIRY_MARGIN)

    private fun fetch(): AccessToken {
        val started = System.nanoTime()
        logger.debug("Core2 token request starting")
        return try {
            val response =
                restClient
                    .post()
                    .uri(tokenUri)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form())
                    .retrieve()
                    .body<TokenResponse>()

            val accessToken = checkNotNull(response?.accessToken) { "The token response has no access_token" }
            AccessToken(accessToken, clock.instant().plusSeconds(response.expiresIn)).also {
                logger.debug("Core2 token request succeeded: elapsedMs={}", (System.nanoTime() - started) / 1_000_000)
            }
        } catch (e: Exception) {
            logger
                .error(
                    "Core2 token request failed: status={}, elapsedMs={}, errorType={}",
                    (e as? RestClientResponseException)?.statusCode?.value(),
                    (System.nanoTime() - started) / 1_000_000,
                    e.javaClass.name,
                )
            throw e
        }
    }

    private fun form() =
        LinkedMultiValueMap<String, String>().apply {
            add("grant_type", "password")
            add("client_id", credentials.clientId)
            add("client_secret", credentials.clientSecret)
            add("username", credentials.username)
            add("password", credentials.password)
            add("scope", SCOPE)
        }

    private class AccessToken(
        val value: String,
        val expiresAt: Instant,
    )

    private class TokenResponse {
        @JsonProperty("access_token")
        var accessToken: String? = null

        @JsonProperty("expires_in")
        var expiresIn: Long = 3600
    }

    companion object {
        const val SCOPE = "fint-adapter"

        /** The bridge stops the use of a token this long before it expires, so the token does not expire on its way to core 2. */
        private val EXPIRY_MARGIN: Duration = Duration.ofSeconds(60)
    }
}
