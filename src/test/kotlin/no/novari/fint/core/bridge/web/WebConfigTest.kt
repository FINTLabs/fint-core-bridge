package no.novari.fint.core.bridge.web

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.web.OAuth2ResourceServerWebSecurityAutoConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@WebMvcTest(
    WebConfigTest.PingController::class,
    excludeAutoConfiguration = [OAuth2ResourceServerWebSecurityAutoConfiguration::class],
)
@Import(WebConfigTest.PingController::class)
class WebConfigTest(
    @Autowired private val mockMvc: MockMvc,
) {
    @RestController
    class PingController {
        @GetMapping("/ping")
        fun ping() = "pong"
    }

    @Test
    fun `a rest-controller gets the provider path as prefix`() {
        mockMvc.get("/utdanning/vurdering/provider/ping").andExpect {
            status { isOk() }
            content { string("pong") }
        }
    }

    @Test
    fun `an unknown domain gives 404`() {
        mockMvc.get("/foo/vurdering/provider/ping").andExpect { status { isNotFound() } }
    }

    @Test
    fun `a trailing slash is accepted`() {
        mockMvc.get("/administrasjon/personal/provider/ping/").andExpect {
            status { isOk() }
            content { string("pong") }
        }
    }
}
