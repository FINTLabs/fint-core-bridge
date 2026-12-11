package no.novari.fint.core.bridge.sync

import no.fintlabs.adapter.models.AdapterCapability
import no.fintlabs.adapter.models.AdapterCapability.DeltaSyncInterval.IMMEDIATE
import no.novari.fint.core.bridge.config.AdapterProperties
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.mock.http.client.MockClientHttpRequest
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.anything
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest
import org.springframework.test.web.client.response.MockRestResponseCreators.withServerError
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.HttpServerErrorException
import org.springframework.web.client.RestClient
import tools.jackson.databind.json.JsonMapper
import kotlin.test.assertEquals

class RegisterServiceTest {
    private val builder = RestClient.builder().baseUrl("http://test.felleskomponent.no/provider")
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val jsonMapper = JsonMapper.builder().build()
    private val capability =
        AdapterCapability
            .builder()
            .domainName("administrasjon")
            .packageName("personal")
            .resourceName("personalressurs")
            .fullSyncIntervalInDays(7)
            .deltaSyncInterval(IMMEDIATE)
            .build()
    private val adapterProperties =
        AdapterProperties(
            adapterId = "https://novari.no/bridge",
            heartbeatIntervalInMinutes = 4,
            baseUrl = "http://test.felleskomponent.no/provider",
            credentials =
                AdapterProperties.Credentials(
                    username = "bridge@example.no",
                    password = "test-only-password",
                    clientId = "test-client",
                    clientSecret = "test-only-secret",
                ),
            capabilities = mapOf("personalressurs" to capability),
        )
    private val registerService = RegisterService(builder.build(), adapterProperties)

    @Test
    fun `registration sends a POST to the provider registration endpoint`() {
        server
            .expect(requestTo("http://test.felleskomponent.no/provider/register"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess())

        registerService.register("novari.no")

        server.verify()
    }

    @Test
    fun `registration sends all needed information`() {
        server
            .expect(anything())
            .andExpect { request ->
                assertEquals(MediaType.APPLICATION_JSON, request.headers.contentType)
                val body = jsonMapper.readTree((request as MockClientHttpRequest).bodyAsString)
                assertEquals("https://novari.no/bridge", body["adapterId"].asString())
                assertEquals("novari.no", body["orgId"].asString())
                assertEquals(4, body["heartbeatIntervalInMinutes"].asInt())
                assertEquals("bridge@example.no", body["username"].asString())
                val capabilities = body["capabilities"]
                assertEquals(1, capabilities.size())
                assertEquals("administrasjon", capabilities[0]["domainName"].asString())
                assertEquals("personal", capabilities[0]["packageName"].asString())
                assertEquals("personalressurs", capabilities[0]["resourceName"].asString())
                assertEquals(7, capabilities[0]["fullSyncIntervalInDays"].asInt())
                assertEquals("IMMEDIATE", capabilities[0]["deltaSyncInterval"].asString())
            }.andRespond(withSuccess())

        registerService.register("novari.no")

        server.verify()
    }

    @Test
    fun `registration propagates a client error from core2`() {
        server.expect(anything()).andRespond(withBadRequest())

        assertThrows<HttpClientErrorException> { registerService.register("novari.no") }

        server.verify()
    }

    @Test
    fun `registration propagates a server error from core2`() {
        server.expect(anything()).andRespond(withServerError())

        assertThrows<HttpServerErrorException> { registerService.register("novari.no") }

        server.verify()
    }
}
