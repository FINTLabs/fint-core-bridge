package no.novari.fint.core.bridge.sync

import no.novari.fint.core.bridge.resource.ResourceHash
import no.novari.fint.core.bridge.resource.ResourceHasher
import no.novari.fint.core.bridge.resource.ResourceStore
import no.novari.fint.core.bridge.resource.SyncResult
import no.novari.fint.core.bridge.resource.mainIdField
import no.novari.fint.core.model.FintModel
import no.novari.fint.core.model.FintResourceRef
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyMap
import org.mockito.ArgumentMatchers.anySet
import org.mockito.ArgumentMatchers.anyString
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.willThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import kotlin.test.assertSame

/**
 * Unit test for the [SyncService].
 * The service reads the id of each resource, gives the hashes to the store and sends what the store tells it to send.
 */
class SyncServiceTest {
    private val resourceStore = mock(ResourceStore::class.java)
    private val resourceHasher = mock(ResourceHasher::class.java)
    private val syncSender = mock(SyncSender::class.java)
    private val syncService = SyncService(resourceStore, resourceHasher, syncSender)

    private val key = FintResourceRef("administrasjon", "personal", "personalressurs")

    /** The test gets the id field from the same rule as the service. The rule has its own test. */
    private val idField = requireNotNull(FintModel.byPath(key)?.mainIdField())

    private val ola = resource("1", "Ola")
    private val kari = resource("2", "Kari")
    private val per = resource("3", "Per")

    private fun resource(
        id: Any?,
        navn: String = "Ola",
    ) = mapOf(idField to mapOf("identifikatorverdi" to id), "navn" to navn)

    private fun fullSync(vararg ids: String) = SyncResult(fullSync = true, new = ids.toSet(), changed = emptySet(), deleted = emptySet())

    private fun delta(
        new: Set<String> = emptySet(),
        changed: Set<String> = emptySet(),
        deleted: Set<String> = emptySet(),
    ) = SyncResult(fullSync = false, new, changed, deleted)

    /** A matcher for any resource type. A Mockito matcher returns null, and Kotlin does not accept null here. */
    private fun anyKey() = any(FintResourceRef::class.java) ?: key

    /** Makes the store give [result] for all hashes. An unstubbed hasher gives the hash 0 for each resource. */
    private fun storeGives(result: SyncResult) {
        given(resourceStore.replace(anyKey(), anyMap())).willReturn(result)
    }

    @Nested
    inner class Hashes {
        @Test
        fun `the hash of each resource goes to the store with the id of the resource`() {
            storeGives(fullSync("1", "2"))
            given(resourceHasher.hash(ola)).willReturn(10)
            given(resourceHasher.hash(kari)).willReturn(20)

            syncService.sync("test.no", key, listOf(ola, kari))

            verify(resourceStore).replace(key, mapOf("1" to ResourceHash(10), "2" to ResourceHash(20)))
        }

        @Test
        fun `the last resource wins for a repeated id`() {
            val first = resource("1", "Ola")
            val last = resource("1", "Kari")
            storeGives(fullSync("1"))
            given(resourceHasher.hash(first)).willReturn(10)
            given(resourceHasher.hash(last)).willReturn(20)

            syncService.sync("test.no", key, listOf(first, last))

            verify(resourceStore).replace(key, mapOf("1" to ResourceHash(20)))
            verify(syncSender).fullSync("test.no", key, mapOf("1" to last))
        }
    }

    @Nested
    inner class ResourceWithoutId {
        /** Syncs [resource] together with a valid resource, and checks that only the valid resource is used. */
        private fun assertSkipped(resource: Any?) {
            storeGives(fullSync("1"))

            syncService.sync("test.no", key, listOf(ola, resource))

            verify(resourceStore).replace(key, mapOf("1" to ResourceHash(0)))
            verify(syncSender).fullSync("test.no", key, mapOf("1" to ola))
        }

        @Test
        fun `a resource without the id field is skipped`() {
            assertSkipped(mapOf("navn" to "Kari"))
        }

        @Test
        fun `a resource with an id field that is not an object is skipped`() {
            assertSkipped(mapOf(idField to "2", "navn" to "Kari"))
        }

        @Test
        fun `a resource without an id value is skipped`() {
            assertSkipped(resource(id = null))
        }

        @Test
        fun `a resource with a blank id value is skipped`() {
            assertSkipped(resource(id = " "))
        }

        @Test
        fun `a resource that is not an object is skipped`() {
            assertSkipped("not an object")
        }

        @Test
        fun `a null in the data is skipped`() {
            assertSkipped(null)
        }
    }

    @Nested
    inner class FullSync {
        @Test
        fun `a full sync result sends all resources as a full sync`() {
            storeGives(fullSync("1", "2"))

            syncService.sync("test.no", key, listOf(ola, kari))

            verify(syncSender).fullSync("test.no", key, mapOf("1" to ola, "2" to kari))
        }

        @Test
        fun `a full sync result sends no delta sync and no delete sync`() {
            storeGives(fullSync("1", "2"))

            syncService.sync("test.no", key, listOf(ola, kari))

            verify(syncSender, never()).deltaSync(anyString(), anyKey(), anyMap())
            verify(syncSender, never()).deleteSync(anyString(), anyKey(), anySet())
        }
    }

    @Nested
    inner class DeltaSync {
        @Test
        fun `the new and the changed resources go in a delta sync`() {
            storeGives(delta(new = setOf("1"), changed = setOf("2")))

            syncService.sync("test.no", key, listOf(ola, kari, per))

            verify(syncSender).deltaSync("test.no", key, mapOf("1" to ola, "2" to kari))
        }

        @Test
        fun `the deleted ids go in a delete sync`() {
            storeGives(delta(deleted = setOf("8", "9")))

            syncService.sync("test.no", key, listOf(ola))

            verify(syncSender).deleteSync("test.no", key, setOf("8", "9"))
        }

        @Test
        fun `a result that is not a full sync sends no full sync`() {
            storeGives(delta(new = setOf("1")))

            syncService.sync("test.no", key, listOf(ola))

            verify(syncSender, never()).fullSync(anyString(), anyKey(), anyMap())
        }
    }

    @Nested
    inner class FailedSend {
        private val error = IllegalStateException("Core 2 does not answer")

        @Test
        fun `a failed full sync removes the hashes of the resource type`() {
            storeGives(fullSync("1"))
            willThrow(error).given(syncSender).fullSync(anyString(), anyKey(), anyMap())

            assertThrows<IllegalStateException> { syncService.sync("test.no", key, listOf(ola)) }

            verify(resourceStore).remove(key)
        }

        @Test
        fun `a failed delta sync removes the hashes of the resource type`() {
            storeGives(delta(new = setOf("1")))
            willThrow(error).given(syncSender).deltaSync(anyString(), anyKey(), anyMap())

            assertThrows<IllegalStateException> { syncService.sync("test.no", key, listOf(ola)) }

            verify(resourceStore).remove(key)
        }

        @Test
        fun `a failed delete sync removes the hashes of the resource type`() {
            storeGives(delta(deleted = setOf("9")))
            willThrow(error).given(syncSender).deleteSync(anyString(), anyKey(), anySet())

            assertThrows<IllegalStateException> { syncService.sync("test.no", key, listOf(ola)) }

            verify(resourceStore).remove(key)
        }

        @Test
        fun `a failed send throws the same error to the caller`() {
            storeGives(fullSync("1"))
            willThrow(error).given(syncSender).fullSync(anyString(), anyKey(), anyMap())

            val thrown = assertThrows<IllegalStateException> { syncService.sync("test.no", key, listOf(ola)) }

            assertSame(error, thrown)
        }

        @Test
        fun `a sync that does not fail keeps the hashes`() {
            storeGives(fullSync("1"))

            syncService.sync("test.no", key, listOf(ola))

            verify(resourceStore, never()).remove(anyKey())
        }
    }

    @Nested
    inner class UnknownResourceType {
        @Test
        fun `a resource type that is not in the model is ignored`() {
            val unknown = FintResourceRef("administrasjon", "personal", "unknown")

            syncService.sync("test.no", unknown, listOf(ola))

            verifyNoInteractions(resourceStore, resourceHasher, syncSender)
        }
    }
}
