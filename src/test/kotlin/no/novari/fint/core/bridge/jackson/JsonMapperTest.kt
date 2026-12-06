package no.novari.fint.core.bridge.jackson

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.json.JsonTest
import tools.jackson.databind.json.JsonMapper
import kotlin.test.assertEquals

/** Tests the Jackson rules that make the bridge read JSON as Core 1 does */
@JsonTest
class JsonMapperTest(
    @Autowired private val jsonMapper: JsonMapper,
) {
    private enum class Color { BLUE }

    private data class Holder(
        val time: Long,
    )

    private inline fun <reified T> read(json: String): T = jsonMapper.readValue(json, T::class.java)

    @Test
    fun `a null number is read as 0`() {
        val holder = read<Holder>("""{"time": null}""")

        assertEquals(0, holder.time)
    }

    @Test
    fun `text after the JSON value is ignored`() {
        val holder = read<Holder>("""{"time": 1}foo bar""")

        assertEquals(1, holder.time)
    }

    @Test
    fun `an enum name with spaces is read`() {
        val color = read<Color>("\" BLUE \"")

        assertEquals(Color.BLUE, color)
    }
}
