package no.novari.fint.core.bridge.config

import no.fintlabs.adapter.models.AdapterCapability
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class AdapterPropertiesTest {
    private val credentials =
        AdapterProperties.Credentials(
            username = "bridge@example.no",
            password = "test-only-password",
            clientId = "test-client",
            clientSecret = "test-only-secret",
        )

    @Test
    fun `each configured capability is included regardless of its map key`() {
        val personalressurs = AdapterCapability.builder().resourceName("personalressurs").build()
        val arbeidsforhold = AdapterCapability.builder().resourceName("arbeidsforhold").build()
        val properties =
            AdapterProperties(
                baseUrl = "http://test.felleskomponent.no/provider",
                credentials = credentials,
                capabilities = mapOf("first" to personalressurs, "second" to arbeidsforhold),
            )

        assertEquals(setOf(personalressurs, arbeidsforhold), properties.adapterCapabilityToSet())
    }

    @Test
    fun `the same capability under two keys is included once`() {
        val capability = AdapterCapability.builder().resourceName("personalressurs").build()
        val properties =
            AdapterProperties(
                baseUrl = "http://test.felleskomponent.no/provider",
                credentials = credentials,
                capabilities = mapOf("first" to capability, "second" to capability),
            )

        assertEquals(setOf(capability), properties.adapterCapabilityToSet())
    }

    @Test
    fun `no configured capabilities gives an empty set`() {
        val properties =
            AdapterProperties(
                baseUrl = "http://test.felleskomponent.no/provider",
                credentials = credentials,
                capabilities = emptyMap(),
            )

        assertEquals(emptySet(), properties.adapterCapabilityToSet())
    }
}
