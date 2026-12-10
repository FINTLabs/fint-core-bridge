package no.novari.fint.core.bridge

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest(
    properties = [
        "fint.bridge.org-id=test.no",
        "fint.bridge.adapter.username=bridge@novari.no",
        "fint.bridge.adapter.password=test-only-password",
    ],
)
class FintCoreBridgeApplicationTests {
    @Test
    fun contextLoads() {
    }
}
