package no.novari.fint.core.bridge.response

import no.fint.event.model.Event
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.web.OAuth2ResourceServerWebSecurityAutoConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockHttpServletRequestDsl
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

@WebMvcTest(
    ResponseController::class,
    excludeAutoConfiguration = [OAuth2ResourceServerWebSecurityAutoConfiguration::class],
)
class ResponseControllerTest(
    @Autowired private val mockMvc: MockMvc,
) {
    @MockitoBean
    private lateinit var responseService: ResponseService

    /** Posts a valid response. The [change] block changes the request for one test. */
    private fun postResponse(
        orgId: String? = "test.no",
        client: String? = "test",
        path: String = "/administrasjon/personal/provider/response",
        change: MockHttpServletRequestDsl.() -> Unit = {},
    ) = mockMvc.post(path) {
        orgId?.let { header("x-org-id", it) }
        client?.let { header("x-client", it) }
        contentType = MediaType.APPLICATION_JSON
        content = """{"corrId": "123", "action": "GET_ALL_PERSONALRESSURS"}"""
        change()
    }

    private fun event(
        client: String = "test",
        data: List<Any>? = null,
    ) = Event<Any>().also { event ->
        event.corrId = "123"
        event.action = "GET_ALL_PERSONALRESSURS"
        event.orgId = "test.no"
        event.client = client
        data?.let { event.data = it }
    }

    @Test
    fun `a response for a stored event returns 200`() {
        given(responseService.handleResponse("administrasjon", "personal", event())).willReturn(true)

        postResponse().andExpect { status { isOk() } }
    }

    @Test
    fun `a response for an unknown event returns 410`() {
        postResponse().andExpect {
            status { isGone() }
            content { string("Unknown Event object from adapter") }
        }
    }

    @Test
    fun `the domain and the package of the path go to the service`() {
        postResponse(path = "/utdanning/elev/provider/response")

        verify(responseService).handleResponse("utdanning", "elev", event())
    }

    @Test
    fun `the source header is added to the client`() {
        postResponse { header("x-source", "vis") }

        verify(responseService).handleResponse("administrasjon", "personal", event("test vis"))
    }

    @Test
    fun `the org and the client of the headers replace those of the body`() {
        postResponse {
            content = """{"corrId": "123", "action": "GET_ALL_PERSONALRESSURS", "orgId": "body.no", "client": "body"}"""
        }

        verify(responseService).handleResponse("administrasjon", "personal", event())
    }

    @Test
    fun `the data of the body goes to the service`() {
        postResponse {
            content =
                """
                {
                  "corrId": "123",
                  "action": "GET_ALL_PERSONALRESSURS",
                  "data": [{"ansattnummer": {"identifikatorverdi": "1"}}]
                }
                """.trimIndent()
        }

        val resources = listOf(mapOf("ansattnummer" to mapOf("identifikatorverdi" to "1")))
        verify(responseService).handleResponse("administrasjon", "personal", event(data = resources))
    }

    @Test
    fun `a body that is not an event returns 400`() {
        postResponse { content = "not an event" }.andExpect { status { isBadRequest() } }

        verifyNoInteractions(responseService)
    }

    @Test
    fun `a content type that is not JSON returns 415`() {
        postResponse { contentType = MediaType.TEXT_PLAIN }.andExpect { status { isUnsupportedMediaType() } }

        verifyNoInteractions(responseService)
    }

    @Test
    fun `a request without the org header returns 400`() {
        postResponse(orgId = null).andExpect { status { isBadRequest() } }

        verifyNoInteractions(responseService)
    }

    @Test
    fun `a request without the client header returns 400`() {
        postResponse(client = null).andExpect { status { isBadRequest() } }

        verifyNoInteractions(responseService)
    }
}
