package no.novari.fint.core.bridge.auth

import no.novari.fint.core.bridge.config.AdapterProperties
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.anything
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals

class PasswordGrantTokenClientTest {
    private val idpBuilder = RestClient.builder()
    private val idp = MockRestServiceServer.bindTo(idpBuilder).build()
    private val clock = TestClock()
    private val credentials =
        AdapterProperties.Credentials(
            username = "bridge@example.no",
            password = "test-only-password",
            clientId = "test-client",
            clientSecret = "test-only-secret",
        )
    private val tokenClient = PasswordGrantTokenClient(TOKEN_URI, credentials, idpBuilder.build(), clock)

    private val core2Builder =
        RestClient
            .builder()
            .baseUrl("http://test.felleskomponent.no/provider")
            .requestInterceptor(tokenClient.bearerInterceptor())
    private val core2 = MockRestServiceServer.bindTo(core2Builder).build()
    private val restClient = core2Builder.build()

    @Test
    fun `a token request authenticates with Basic auth and sends the password grant form`() {
        val form =
            LinkedMultiValueMap<String, String>().apply {
                add("grant_type", "password")
                add("username", "bridge@example.no")
                add("password", "test-only-password")
                add("scope", "fint-adapter")
            }
        idp
            .expect(requestTo(TOKEN_URI))
            .andExpect(method(HttpMethod.POST))
            .andExpect(
                header(
                    HttpHeaders.AUTHORIZATION,
                    "Basic " + HttpHeaders.encodeBasicAuth("test-client", "test-only-secret", null),
                ),
            )
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
            .andExpect(content().formData(form))
            .andRespond(withToken("first"))

        assertEquals("first", tokenClient.token())

        idp.verify()
    }

    @Test
    fun `a token is used again while it is valid`() {
        idp.expect(anything()).andRespond(withToken("first"))

        assertEquals("first", tokenClient.token())
        assertEquals("first", tokenClient.token())

        idp.verify()
    }

    @Test
    fun `a new token is requested one minute before the old token expires`() {
        idp.expect(anything()).andRespond(withToken("first", expiresIn = 3600))
        idp.expect(anything()).andRespond(withToken("second"))

        assertEquals("first", tokenClient.token())
        clock.advance(Duration.ofSeconds(3539))
        assertEquals("first", tokenClient.token())
        clock.advance(Duration.ofSeconds(1))
        assertEquals("second", tokenClient.token())

        idp.verify()
    }

    @Test
    fun `a token response without an access token is an error`() {
        idp.expect(anything()).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON))

        assertThrows<IllegalStateException> { tokenClient.token() }
    }

    @Test
    fun `a rejected token request is an error and the next call asks again`() {
        idp.expect(anything()).andRespond(withBadRequest())
        idp.expect(anything()).andRespond(withToken("first"))

        assertThrows<HttpClientErrorException> { tokenClient.token() }
        assertEquals("first", tokenClient.token())

        idp.verify()
    }

    @Test
    fun `the interceptor adds the bearer token to each request`() {
        idp.expect(anything()).andRespond(withToken("first"))
        core2
            .expect(requestTo("http://test.felleskomponent.no/provider/ping"))
            .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer first"))
            .andRespond(withSuccess())
        core2
            .expect(requestTo("http://test.felleskomponent.no/provider/ping"))
            .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer first"))
            .andRespond(withSuccess())

        restClient
            .get()
            .uri("/ping")
            .retrieve()
            .toBodilessEntity()
        restClient
            .get()
            .uri("/ping")
            .retrieve()
            .toBodilessEntity()

        idp.verify()
        core2.verify()
    }

    @Test
    fun `a 401 from core2 drops the token`() {
        idp.expect(anything()).andRespond(withToken("first"))
        idp.expect(anything()).andRespond(withToken("second"))
        core2
            .expect(header(HttpHeaders.AUTHORIZATION, "Bearer first"))
            .andRespond(withStatus(HttpStatus.UNAUTHORIZED))
        core2
            .expect(header(HttpHeaders.AUTHORIZATION, "Bearer second"))
            .andRespond(withSuccess())

        assertThrows<HttpClientErrorException.Unauthorized> {
            restClient
                .get()
                .uri("/ping")
                .retrieve()
                .toBodilessEntity()
        }
        restClient
            .get()
            .uri("/ping")
            .retrieve()
            .toBodilessEntity()

        idp.verify()
        core2.verify()
    }

    private fun withToken(
        value: String,
        expiresIn: Long = 3600,
    ) = withSuccess(
        """{"access_token":"$value","token_type":"Bearer","expires_in":$expiresIn}""",
        MediaType.APPLICATION_JSON,
    )

    private class TestClock(
        private var now: Instant = Instant.parse("2026-01-01T00:00:00Z"),
    ) : Clock() {
        fun advance(duration: Duration) {
            now += duration
        }

        override fun instant(): Instant = now

        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this
    }

    companion object {
        const val TOKEN_URI = "http://idp/token?resourceServer=fint-api"
    }
}
