package no.novari.fint.core.bridge.config

import no.novari.fint.core.bridge.config.SecurityConfigurationTest.PingController
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.BDDMockito.given
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockHttpServletRequestDsl
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@WebMvcTest(PingController::class, properties = ["fint.bridge.org-id=test.no"])
@Import(SecurityConfiguration::class, PingController::class)
@EnableConfigurationProperties(BridgeProperties::class)
class SecurityConfigurationTest(
    @Autowired private val mockMvc: MockMvc,
) {
    @MockitoBean
    private lateinit var jwtDecoder: JwtDecoder

    @RestController
    class PingController {
        @GetMapping("/ping")
        fun pong() = "pong"
    }

    /**
     * Sends the request of an adapter that has access.
     * A test changes only the part that it is about.
     */
    private fun ping(
        path: String = "/administrasjon/personal/provider/ping",
        orgId: String? = "test.no",
        token: Jwt? = token(),
    ) = mockMvc.get(path) {
        orgId?.let { header("x-org-id", it) }
        token?.let { bearer(it) }
    }

    private fun MockHttpServletRequestDsl.bearer(token: Jwt) {
        given(jwtDecoder.decode(token.tokenValue)).willReturn(token)
        header("Authorization", "Bearer ${token.tokenValue}")
    }

    private fun token(
        cn: String = "test@adapter.fintlabs.no",
        scope: String = "fint-client",
        role: String = "FINT_Adapter_administrasjon_personal",
        assets: String = "test.no",
    ) = Jwt
        .withTokenValue("token")
        .header("alg", "none")
        .claim("cn", cn)
        .claim("fintAssetIDs", assets)
        .claim("scope", listOf(scope))
        .claim("Roles", listOf(role))
        .build()

    @Nested
    inner class Token {
        @Test
        fun `a bearer token of an adapter gets access`() {
            ping().andExpect { status { isOk() } }
        }

        @Test
        fun `a request without a token returns 401`() {
            ping(token = null).andExpect { status { isUnauthorized() } }
        }

        @Test
        fun `a bearer token that is not a FINT credential returns 401`() {
            ping(token = token(cn = "someone")).andExpect { status { isUnauthorized() } }
        }

        @Test
        fun `a POST without a token returns 401`() {
            // With the CSRF check on, this request returns 403
            mockMvc.post("/administrasjon/personal/provider/ping").andExpect { status { isUnauthorized() } }
        }
    }

    @Nested
    inner class AdapterOfComponent {
        @Test
        fun `an adapter with the scope fint-client and the role of the component gets access`() {
            ping(
                path = "/administrasjon/kodeverk/provider/ping",
                token = token(scope = "fint-client", role = "FINT_Adapter_administrasjon_kodeverk"),
            ).andExpect { status { isOk() } }
        }

        @Test
        fun `an adapter with the scope fint-adapter gets access`() {
            ping(token = token(scope = "fint-adapter")).andExpect { status { isOk() } }
        }

        @Test
        fun `a FINT-client with the same component returns 403`() {
            ping(token = token(cn = "test@client.fintlabs.no")).andExpect { status { isForbidden() } }
        }

        @Test
        fun `an adapter with the role of another component returns 403`() {
            ping(
                path = "/administrasjon/personal/provider/ping",
                token = token(role = "FINT_Adapter_administrasjon_kodeverk"),
            ).andExpect { status { isForbidden() } }
        }

        @Test
        fun `an adapter without a FINT scope returns 403`() {
            ping(token = token(scope = "not-fint-adapter-or-fint-client")).andExpect { status { isForbidden() } }
        }

        @Test
        fun `a domain in upper case gets access`() {
            ping(path = "/ADMINISTRASJON/personal/provider/ping").andExpect { status { isOk() } }
        }

        @Test
        fun `a package in upper case gets access`() {
            ping(path = "/administrasjon/PERSONAL/provider/ping").andExpect { status { isOk() } }
        }
    }

    @Nested
    inner class BridgeOrg {
        @Test
        fun `an adapter of the org of the bridge gets access`() {
            ping(orgId = "test.no", token = token(assets = "test.no")).andExpect { status { isOk() } }
        }

        @Test
        fun `an adapter of another org returns 403`() {
            ping(orgId = "other.no", token = token(assets = "other.no")).andExpect { status { isForbidden() } }
        }

        @Test
        fun `an org that is not an asset of the token returns 403`() {
            ping(orgId = "test.no", token = token(assets = "other.no")).andExpect { status { isForbidden() } }
        }

        @Test
        fun `a request without the org header returns 403`() {
            ping(orgId = null).andExpect { status { isForbidden() } }
        }

        @Test
        fun `a token with several assets gets access when one of them is the org`() {
            ping(token = token(assets = "other.no, test.no")).andExpect { status { isOk() } }
        }

        @Test
        fun `an org header in another spelling gets access`() {
            ping(orgId = " TEST-NO ").andExpect { status { isOk() } }
            ping(orgId = "test_no").andExpect { status { isOk() } }
        }

        @Test
        fun `an asset in another spelling gets access`() {
            ping(token = token(assets = "TEST-NO")).andExpect { status { isOk() } }
            ping(token = token(assets = "test_no")).andExpect { status { isOk() } }
        }

        @Test
        fun `a sub-org of the org of the bridge gets access`() {
            ping(orgId = "sub.test.no", token = token(assets = "sub.test.no")).andExpect { status { isOk() } }
            ping(orgId = "dev.sub.test.no", token = token(assets = "dev.sub.test.no")).andExpect { status { isOk() } }
        }

        @Test
        fun `a sub-org that is not an asset of the token returns 403`() {
            ping(orgId = "sub.test.no", token = token(assets = "test.no")).andExpect { status { isForbidden() } }
        }

        @Test
        fun `a sub-org of another org that has the org of the bridge in its name returns 403`() {
            ping(orgId = "test.no.other.no", token = token(assets = "test.no.other.no"))
                .andExpect { status { isForbidden() } }
        }

        @Test
        fun `an org that ends with the same letters as the org of the bridge returns 403`() {
            ping(orgId = "mytest.no", token = token(assets = "mytest.no")).andExpect { status { isForbidden() } }
        }
    }

    @Nested
    @TestPropertySource(properties = ["fint.bridge.org-id=TEST-NO"])
    inner class BridgeOrgInAnotherSpelling {
        @Test
        fun `an adapter of the org of the bridge gets access`() {
            ping(orgId = "test.no", token = token(assets = "test.no")).andExpect { status { isOk() } }
        }
    }

    @Nested
    inner class ErrorHeader {
        @Test
        fun `an adapter of another org gets the error header of Core 1`() {
            ping(orgId = "other.no", token = token(assets = "other.no")).andExpect {
                status { isForbidden() }
                header { string("x-Error", "Invalid orgID other.no") }
            }
        }

        @Test
        fun `an org that is not an asset of the token gets the error header`() {
            ping(orgId = "test.no", token = token(assets = "other.no")).andExpect {
                status { isForbidden() }
                header { string("x-Error", "Invalid orgID test.no") }
            }
        }

        @Test
        fun `the error header has the org as the request wrote it`() {
            ping(orgId = "Other-NO").andExpect {
                status { isForbidden() }
                header { string("x-Error", "Invalid orgID Other-NO") }
            }
        }

        @Test
        fun `a 403 for the org keeps the bearer challenge header`() {
            ping(orgId = "other.no").andExpect {
                status { isForbidden() }
                header { exists("WWW-Authenticate") }
            }
        }

        @Test
        fun `an adapter with the role of another component gets no error header`() {
            ping(token = token(role = "FINT_Adapter_utdanning_elev")).andExpect {
                status { isForbidden() }
                header { doesNotExist("x-Error") }
            }
        }

        @Test
        fun `a request without the org header gets no error header`() {
            ping(orgId = null).andExpect {
                status { isForbidden() }
                header { doesNotExist("x-Error") }
            }
        }
    }

    @Nested
    inner class Paths {
        @Test
        fun `a path outside the provider paths returns 403 for an adapter`() {
            ping(path = "/ping").andExpect { status { isForbidden() } }
            ping(path = "/administrasjon/personal/ping").andExpect { status { isForbidden() } }
        }

        @ParameterizedTest
        @ValueSource(
            strings = [
                "/actuator/health",
                "/actuator/health/liveness",
                "/actuator/health/readiness",
                "/actuator/prometheus",
            ],
        )
        fun `a permitted endpoint needs no token`(path: String) {
            // This test has no actuator, so a 404 shows that the request got through
            ping(path = path, orgId = null, token = null).andExpect { status { isNotFound() } }
        }

        @ParameterizedTest
        @ValueSource(strings = ["/actuator", "/actuator/env", "/actuator/loggers", "/actuator/heapdump"])
        fun `another actuator path returns 401 without a token`(path: String) {
            ping(path = path, orgId = null, token = null).andExpect { status { isUnauthorized() } }
        }
    }
}
