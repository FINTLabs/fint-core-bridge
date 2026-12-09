package no.novari.fint.core.bridge.status

import no.fint.event.model.Event
import no.fint.event.model.Status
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
    StatusController::class,
    excludeAutoConfiguration = [OAuth2ResourceServerWebSecurityAutoConfiguration::class],
)
class StatusControllerTest(
    @Autowired private val mockMvc: MockMvc,
) {
    @MockitoBean
    private lateinit var statusService: StatusService

    /** Posts a valid status. The [change] block changes the request for one test. */
    private fun postStatus(
        orgId: String? = "test.no",
        client: String? = "test",
        change: MockHttpServletRequestDsl.() -> Unit = {},
    ) = mockMvc.post("/administrasjon/personal/provider/status") {
        orgId?.let { header("x-org-id", it) }
        client?.let { header("x-client", it) }
        contentType = MediaType.APPLICATION_JSON
        content = """{"corrId": "123", "status": "ADAPTER_ACCEPTED"}"""
        change()
    }

    private fun event(client: String = "test") =
        Event<Any>().apply {
            corrId = "123"
            status = Status.ADAPTER_ACCEPTED
            orgId = "test.no"
            this.client = client
        }

    @Test
    fun `a status for a stored event returns 200`() {
        given(statusService.updateStatus(event())).willReturn(true)

        postStatus().andExpect { status { isOk() } }
    }

    @Test
    fun `the source header is added to the client`() {
        given(statusService.updateStatus(event("test vis"))).willReturn(true)

        postStatus { header("x-source", "vis") }.andExpect { status { isOk() } }
    }

    @Test
    fun `a status for an unknown event returns 410`() {
        postStatus().andExpect {
            status { isGone() }
            content { string("Unknown Event object from adapter") }
        }
    }

    @Test
    fun `a body that is not an event returns 400`() {
        postStatus { content = "not an event" }.andExpect { status { isBadRequest() } }

        verifyNoInteractions(statusService)
    }

    @Test
    fun `a content type that is not JSON returns 415`() {
        postStatus { contentType = MediaType.TEXT_PLAIN }.andExpect { status { isUnsupportedMediaType() } }

        verifyNoInteractions(statusService)
    }

    @Test
    fun `the org and the client of the headers replace those of the body`() {
        postStatus {
            content = """{"corrId": "123", "status": "ADAPTER_ACCEPTED", "orgId": "body.no", "client": "body"}"""
        }

        verify(statusService).updateStatus(event())
    }

    @Test
    fun `a badly formatted event returns 400 with error message in body`() {
        postStatus { content = """{"corrId": "123", "status": "NOPE"}""" }.andExpect {
            status { isBadRequest() }
            content { string("Invalid Event object from adapter") }
        }
    }

    @Test
    fun `a request without the org header returns 400`() {
        postStatus(orgId = null).andExpect { status { isBadRequest() } }

        verifyNoInteractions(statusService)
    }

    @Test
    fun `a request without the client header returns 400`() {
        postStatus(client = null).andExpect { status { isBadRequest() } }

        verifyNoInteractions(statusService)
    }
}
