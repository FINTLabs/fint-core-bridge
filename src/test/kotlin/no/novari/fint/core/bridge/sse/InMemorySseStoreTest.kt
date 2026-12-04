package no.novari.fint.core.bridge.sse

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class InMemorySseStoreTest {
    private val store = InMemorySseStore()

    private fun key(
        orgId: String = "test.no",
        domainName: String = "administrasjon",
        packageName: String = "personal",
    ) = SubscriptionKey.of(domainName, packageName, orgId)

    private fun emitter(id: String = "123") = FintSseEmitter(id, "test")

    /** The emitters that the store holds for the [key]. */
    private fun stored(key: SubscriptionKey) =
        store
            .getByComponent(key.domainName, key.packageName)[key]
            ?.emitters
            ?.toList()
            .orEmpty()

    @Nested
    inner class Add {
        @Test
        fun `add stores the emitter under a new key`() {
            val emitter = emitter()

            store.add(key(), emitter)

            assertSame(emitter, stored(key()).single())
        }

        @Test
        fun `add puts a second emitter in the same collection`() {
            val first = emitter("1")
            val second = emitter("2")

            val collectionOfFirst = store.add(key(), first)
            val collectionOfSecond = store.add(key(), second)

            assertSame(collectionOfFirst, collectionOfSecond)
            assertEquals(setOf(first, second), stored(key()).toSet())
        }

        @Test
        fun `add keeps a separate collection for each org`() {
            val emitterA = emitter("a")
            val emitterB = emitter("b")

            val collectionA = store.add(key("a.no"), emitterA)
            val collectionB = store.add(key("b.no"), emitterB)

            assertNotSame(collectionA, collectionB)
            assertEquals(listOf(emitterA), stored(key("a.no")))
            assertEquals(listOf(emitterB), stored(key("b.no")))
        }

        @Test
        fun `add returns the collection that holds the emitter`() {
            val emitter = emitter()

            val collection = store.add(key(), emitter)

            assertTrue(emitter in collection.emitters)
        }
    }

    @Nested
    inner class GetByComponent {
        @Test
        fun `getByComponent returns every org of the component`() {
            store.add(key("a.no"), emitter())
            store.add(key("b.no"), emitter())

            val result = store.getByComponent("administrasjon", "personal")

            assertEquals(setOf(key("a.no"), key("b.no")), result.keys)
        }

        @Test
        fun `getByComponent leaves out another package of the same domain`() {
            store.add(key(), emitter())
            store.add(key(packageName = "kodeverk"), emitter())

            val result = store.getByComponent("administrasjon", "personal")

            assertEquals(setOf(key()), result.keys)
        }

        @Test
        fun `getByComponent leaves out the same package in another domain`() {
            store.add(key(), emitter())
            store.add(key(domainName = "arkiv"), emitter())

            val result = store.getByComponent("administrasjon", "personal")

            assertEquals(setOf(key()), result.keys)
        }

        @Test
        fun `getByComponent returns an empty map for a component without subscriptions`() {
            store.add(key(packageName = "kodeverk"), emitter())

            assertTrue(store.getByComponent("administrasjon", "personal").isEmpty())
        }

        @Test
        fun `getByComponent returns the live collections`() {
            store.add(key(), emitter("1"))
            val result = store.getByComponent("administrasjon", "personal")
            val later = emitter("2")

            store.add(key(), later)

            assertTrue(later in result.getValue(key()).emitters)
        }
    }

    @Nested
    inner class Get {
        @Test
        fun `get returns the emitter with the id`() {
            val emitter = emitter("123")
            store.add(key(), emitter)

            assertSame(emitter, store.get(key(), "123"))
        }

        @Test
        fun `get returns null for an unknown id`() {
            store.add(key(), emitter("123"))

            assertNull(store.get(key(), "unknown"))
        }

        @Test
        fun `get returns null for an unknown key`() {
            assertNull(store.get(key(), "123"))
        }

        @Test
        fun `get does not return an emitter from another key`() {
            store.add(key("a.no"), emitter("123"))

            assertNull(store.get(key("b.no"), "123"))
        }
    }
}
