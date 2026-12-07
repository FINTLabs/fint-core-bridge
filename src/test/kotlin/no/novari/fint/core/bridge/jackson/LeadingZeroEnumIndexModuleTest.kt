package no.novari.fint.core.bridge.jackson

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.json.JsonTest
import tools.jackson.databind.DatabindException
import tools.jackson.databind.json.JsonMapper
import kotlin.test.assertEquals

@JsonTest
class LeadingZeroEnumIndexModuleTest(
    @Autowired private val jsonMapper: JsonMapper,
) {
    private enum class Color { RED, GREEN, BLUE }

    private fun read(json: String) = jsonMapper.readValue(json, Color::class.java)

    @Test
    fun `an index with a leading zero is read`() {
        assertEquals(Color.BLUE, read("\"02\""))
    }

    @Test
    fun `an index with a leading zero outside the enum is rejected`() {
        assertThrows<DatabindException> { read("\"09\"") }
    }
}
