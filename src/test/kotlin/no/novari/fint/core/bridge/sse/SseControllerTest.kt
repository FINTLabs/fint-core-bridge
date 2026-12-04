package no.novari.fint.core.bridge.sse

import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.BDDMockito.given
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

@WebMvcTest(SseController::class)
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
                header("x-allowed-asset-ids", "test.no", "other.no")
                header("x-org-id", "test.no")
                header("x-client", "test")
            }.andExpect {
                status { isOk() }
                request { asyncStarted() }
            }

        verify(sseService).subscribe(dummyKey, "123", "test")
    }

    @Test
    fun `subscribing with an orgId that is not in assetIds returns 403`() {
        mockMvc
            .get("/administrasjon/personal/provider/sse/321") {
                header("x-allowed-asset-ids", "test.no", "other.no")
                header("x-org-id", "not.test.no")
                header("x-client", "test")
            }.andExpect {
                status { isForbidden() }
                header { string("x-Error", "Invalid orgID not.test.no") }
            }

        verifyNoInteractions(sseService)
    }
}
