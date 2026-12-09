package no.novari.fint.core.bridge.sse

import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.web.OAuth2ResourceServerWebSecurityAutoConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

@WebMvcTest(SseController::class, excludeAutoConfiguration = [OAuth2ResourceServerWebSecurityAutoConfiguration::class])
class SseControllerTest(
    @Autowired private val mockMvc: MockMvc,
) {
    @MockitoBean
    private lateinit var sseService: SseService

    @Test
    fun `subscribe the adapter with id, org and client`() {
        val dummyKey = SubscriptionKey.of("administrasjon", "personal", "test.no")
        given(sseService.subscribe(dummyKey, "123", "test")).willReturn(SseEmitter())

        mockMvc
            .get("/administrasjon/personal/provider/sse/123") {
                header("x-org-id", "test.no")
                header("x-client", "test")
            }.andExpect {
                status { isOk() }
                request { asyncStarted() }
            }

        verify(sseService).subscribe(dummyKey, "123", "test")
    }
}
