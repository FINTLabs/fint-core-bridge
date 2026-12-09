package no.novari.fint.core.bridge.resource

import no.novari.fint.core.model.FintResourceRef
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Unit test for the [InMemoryResourceStore].
 * The store compares the new hashes of a resource type with the hashes of the last replace.
 */
class InMemoryResourceStoreTest {
    private val store = InMemoryResourceStore()
    private val key = FintResourceRef("administrasjon", "personal", "personalressurs")
    private val otherKey = FintResourceRef("administrasjon", "personal", "arbeidsforhold")

    private fun hashes(vararg hashes: Pair<String, Long>) = hashes.associate { (id, hash) -> id to ResourceHash(hash) }

    @Nested
    inner class FirstReplace {
        @Test
        fun `the first replace is a full sync`() {
            val result = store.replace(key, hashes("1" to 10, "2" to 20))

            assertTrue(result.fullSync)
        }

        @Test
        fun `the first replace gives all ids as new`() {
            val result = store.replace(key, hashes("1" to 10, "2" to 20))

            assertEquals(setOf("1", "2"), result.new)
            assertEquals(emptySet(), result.changed)
            assertEquals(emptySet(), result.deleted)
        }
    }

    @Nested
    inner class NextReplace {
        @Test
        fun `the next replace is not a full sync`() {
            store.replace(key, hashes("1" to 10))

            val result = store.replace(key, hashes("1" to 10))

            assertFalse(result.fullSync)
        }

        @Test
        fun `an id with the same hash is in no set`() {
            store.replace(key, hashes("1" to 10))

            val result = store.replace(key, hashes("1" to 10))

            assertEquals(SyncResult(fullSync = false, new = emptySet(), changed = emptySet(), deleted = emptySet()), result)
        }

        @Test
        fun `an id that the last replace did not have is new`() {
            store.replace(key, hashes("1" to 10))

            val result = store.replace(key, hashes("1" to 10, "2" to 20))

            assertEquals(SyncResult(fullSync = false, new = setOf("2"), changed = emptySet(), deleted = emptySet()), result)
        }

        @Test
        fun `an id with another hash is changed`() {
            store.replace(key, hashes("1" to 10, "2" to 20))

            val result = store.replace(key, hashes("1" to 10, "2" to 21))

            assertEquals(SyncResult(fullSync = false, new = emptySet(), changed = setOf("2"), deleted = emptySet()), result)
        }

        @Test
        fun `an id that is not in the new hashes is deleted`() {
            store.replace(key, hashes("1" to 10, "2" to 20))

            val result = store.replace(key, hashes("1" to 10))

            assertEquals(SyncResult(fullSync = false, new = emptySet(), changed = emptySet(), deleted = setOf("2")), result)
        }

        @Test
        fun `a replace compares with the last replace only`() {
            store.replace(key, hashes("1" to 10))
            store.replace(key, hashes("2" to 20))

            val result = store.replace(key, hashes("1" to 10, "2" to 20))

            assertEquals(SyncResult(fullSync = false, new = setOf("1"), changed = emptySet(), deleted = emptySet()), result)
        }

        @Test
        fun `a replace with no hashes deletes all ids`() {
            store.replace(key, hashes("1" to 10, "2" to 20))

            val result = store.replace(key, emptyMap())

            assertEquals(SyncResult(fullSync = false, new = emptySet(), changed = emptySet(), deleted = setOf("1", "2")), result)
        }

        @Test
        fun `the replace after a replace with no hashes is a full sync`() {
            store.replace(key, hashes("1" to 10))
            store.replace(key, emptyMap())

            val result = store.replace(key, hashes("1" to 10))

            assertTrue(result.fullSync)
        }
    }

    @Nested
    inner class Remove {
        @Test
        fun `the replace after a remove is a full sync`() {
            store.replace(key, hashes("1" to 10))
            store.remove(key)

            val result = store.replace(key, hashes("1" to 10))

            assertEquals(SyncResult(fullSync = true, new = setOf("1"), changed = emptySet(), deleted = emptySet()), result)
        }

        @Test
        fun `a remove keeps the hashes of another resource type`() {
            store.replace(key, hashes("1" to 10))
            store.replace(otherKey, hashes("1" to 10))
            store.remove(key)

            val result = store.replace(otherKey, hashes("1" to 10))

            assertFalse(result.fullSync)
        }
    }

    @Nested
    inner class ResourceTypes {
        @Test
        fun `each resource type has its own first replace`() {
            store.replace(key, hashes("1" to 10))

            val result = store.replace(otherKey, hashes("1" to 10))

            assertTrue(result.fullSync)
        }

        @Test
        fun `a replace compares with the hashes of the same resource type`() {
            store.replace(key, hashes("1" to 10))
            store.replace(otherKey, hashes("2" to 20))

            val result = store.replace(key, hashes("1" to 11))

            assertEquals(SyncResult(fullSync = false, new = emptySet(), changed = setOf("1"), deleted = emptySet()), result)
        }
    }
}
