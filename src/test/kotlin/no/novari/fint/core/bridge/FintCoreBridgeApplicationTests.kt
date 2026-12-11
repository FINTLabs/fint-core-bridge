package no.novari.fint.core.bridge

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest(
    properties = [
        "fint.bridge.org-id=test.no",
        "fint.bridge.adapter.base-url=http://test.felleskomponent.no/provider",
        "fint.bridge.adapter.credentials.username=bridge@novari.no",
        "fint.bridge.adapter.credentials.password=test-only-password",
        "fint.bridge.adapter.credentials.client-id=test-client",
        "fint.bridge.adapter.credentials.client-secret=test-only-secret",
    ],
)
class FintCoreBridgeApplicationTests {
    @Test
    fun contextLoads() {
    }
}
