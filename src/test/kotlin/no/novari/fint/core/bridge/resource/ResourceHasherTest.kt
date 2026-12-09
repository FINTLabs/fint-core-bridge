package no.novari.fint.core.bridge.resource

import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** A resource is a map here, because that is how the bridge reads the data of an event. */
class ResourceHasherTest {
    private val hasher = ResourceHasher(JsonMapper.builder().build())

    @Test
    fun `two resources with the same content have the same hash`() {
        val first = mapOf("navn" to "Ola", "alder" to 30)
        val second = mapOf("navn" to "Ola", "alder" to 30)

        assertEquals(hasher.hash(first), hasher.hash(second))
    }

    @Test
    fun `the order of the fields does not change the hash`() {
        val first = linkedMapOf("navn" to "Ola", "alder" to 30)
        val second = linkedMapOf("alder" to 30, "navn" to "Ola")

        assertEquals(hasher.hash(first), hasher.hash(second))
    }

    @Test
    fun `the order of the fields in a nested object does not change the hash`() {
        val first = mapOf("systemId" to linkedMapOf("identifikatorverdi" to "1", "gyldighetsperiode" to null))
        val second = mapOf("systemId" to linkedMapOf("gyldighetsperiode" to null, "identifikatorverdi" to "1"))

        assertEquals(hasher.hash(first), hasher.hash(second))
    }

    @Test
    fun `another value gives another hash`() {
        val first = mapOf("navn" to "Ola")
        val second = mapOf("navn" to "Kari")

        assertNotEquals(hasher.hash(first), hasher.hash(second))
    }

    @Test
    fun `another field name gives another hash`() {
        val first = mapOf("navn" to "Ola")
        val second = mapOf("fornavn" to "Ola")

        assertNotEquals(hasher.hash(first), hasher.hash(second))
    }

    @Test
    fun `another value in a nested object gives another hash`() {
        val first = mapOf("systemId" to mapOf("identifikatorverdi" to "1"))
        val second = mapOf("systemId" to mapOf("identifikatorverdi" to "2"))

        assertNotEquals(hasher.hash(first), hasher.hash(second))
    }

    @Test
    fun `the order of a list changes the hash`() {
        val first = mapOf("roller" to listOf("a", "b"))
        val second = mapOf("roller" to listOf("b", "a"))

        assertNotEquals(hasher.hash(first), hasher.hash(second))
    }
}
