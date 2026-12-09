package no.novari.fint.core.bridge.resource

import no.novari.fint.core.model.FintResourceRef
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/**
 * Unit test for the [InMemoryResourceStore].
 * The store compares the new hashes of a resource type with the hashes of the last replace.
 */
class InMemoryResourceStoreTest {
    private val store = InMemoryResourceStore()
    private val key = FintResourceRef.of("administrasjon", "personal", "personalressurs")
    private val otherKey = FintResourceRef.of("administrasjon", "personal", "arbeidsforhold")

    private fun hashes(vararg hashes: Pair<String, Long>) = hashes.associate { (id, hash) -> id to ResourceHash(hash) }

    private fun syncResult(
        new: Set<String> = emptySet(),
        changed: Set<String> = emptySet(),
        deleted: Set<String> = emptySet(),
    ) = SyncResult(new, changed, deleted)

    @Nested
    inner class FirstReplace {
        @Test
        fun `the first replace gives all ids as new`() {
            val result = store.replace(key, hashes("1" to 10, "2" to 20))

            assertEquals(syncResult(new = setOf("1", "2")), result)
        }
    }

    @Nested
    inner class NextReplace {
        @Test
        fun `an id with the same hash is in no set`() {
            store.replace(key, hashes("1" to 10))

            val result = store.replace(key, hashes("1" to 10))

            assertEquals(syncResult(), result)
        }

        @Test
        fun `an id that the last replace did not have is new`() {
            store.replace(key, hashes("1" to 10))

            val result = store.replace(key, hashes("1" to 10, "2" to 20))

            assertEquals(syncResult(new = setOf("2")), result)
        }

        @Test
        fun `an id with another hash is changed`() {
            store.replace(key, hashes("1" to 10, "2" to 20))

            val result = store.replace(key, hashes("1" to 10, "2" to 21))

            assertEquals(syncResult(changed = setOf("2")), result)
        }

        @Test
        fun `an id that is not in the new hashes is deleted`() {
            store.replace(key, hashes("1" to 10, "2" to 20))

            val result = store.replace(key, hashes("1" to 10))

            assertEquals(syncResult(deleted = setOf("2")), result)
        }

        @Test
        fun `a replace compares with the last replace only`() {
            store.replace(key, hashes("1" to 10))
            store.replace(key, hashes("2" to 20))

            val result = store.replace(key, hashes("1" to 10, "2" to 20))

            assertEquals(syncResult(new = setOf("1")), result)
        }

        @Test
        fun `a replace with no hashes deletes all ids`() {
            store.replace(key, hashes("1" to 10, "2" to 20))

            val result = store.replace(key, emptyMap())

            assertEquals(syncResult(deleted = setOf("1", "2")), result)
        }

        @Test
        fun `the replace after a replace with no hashes gives all ids as new`() {
            store.replace(key, hashes("1" to 10))
            store.replace(key, emptyMap())

            val result = store.replace(key, hashes("1" to 10))

            assertEquals(syncResult(new = setOf("1")), result)
        }
    }

    @Nested
    inner class Remove {
        @Test
        fun `the replace after a remove gives all ids as new`() {
            store.replace(key, hashes("1" to 10))
            store.remove(key)

            val result = store.replace(key, hashes("1" to 10))

            assertEquals(syncResult(new = setOf("1")), result)
        }

        @Test
        fun `a remove keeps the hashes of another resource type`() {
            store.replace(key, hashes("1" to 10))
            store.replace(otherKey, hashes("1" to 10))
            store.remove(key)

            val result = store.replace(otherKey, hashes("1" to 10))

            assertEquals(syncResult(), result)
        }
    }

    @Nested
    inner class ResourceTypes {
        @Test
        fun `the first replace of another resource type gives all ids as new`() {
            store.replace(key, hashes("1" to 10))

            val result = store.replace(otherKey, hashes("1" to 10))

            assertEquals(syncResult(new = setOf("1")), result)
        }

        @Test
        fun `a replace compares with the hashes of the same resource type`() {
            store.replace(key, hashes("1" to 10))
            store.replace(otherKey, hashes("2" to 20))

            val result = store.replace(key, hashes("1" to 11))

            assertEquals(syncResult(changed = setOf("1")), result)
        }
    }
}
