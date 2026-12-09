package no.novari.fint.core.bridge.sync

import no.novari.fint.core.bridge.resource.ResourceHash
import no.novari.fint.core.bridge.resource.ResourceHasher
import no.novari.fint.core.bridge.resource.ResourceStore
import no.novari.fint.core.bridge.resource.SyncResult
import no.novari.fint.core.bridge.resource.mainIdField
import no.novari.fint.core.model.FintModel
import no.novari.fint.core.model.FintResourceRef
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyMap
import org.mockito.ArgumentMatchers.anySet
import org.mockito.ArgumentMatchers.anyString
import org.mockito.ArgumentMatchers.eq
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.willThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import java.time.Instant
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Unit test for the [SyncService].
 * The service reads the id of each resource and gives the hashes to the resource store.
 * It sends a full sync when the sync store tells that one is due, and the changes when not.
 */
class SyncServiceTest {
    private val resourceStore = mock(ResourceStore::class.java)
    private val resourceHasher = mock(ResourceHasher::class.java)
    private val syncSender = mock(SyncSender::class.java)
    private val syncStore = mock(SyncStore::class.java)
    private val syncService = SyncService(resourceStore, resourceHasher, syncSender, syncStore)

    private val key = FintResourceRef.of("administrasjon", "personal", "personalressurs")

    /** The test gets the id field from the same rule as the service. The rule has its own test. */
    private val idField = requireNotNull(FintModel.byPath(key)?.mainIdField())

    private val ola = resource("1", "Ola")
    private val kari = resource("2", "Kari")
    private val per = resource("3", "Per")

    private fun resource(
        id: Any?,
        navn: String = "Ola",
    ) = mapOf(idField to mapOf("identifikatorverdi" to id), "navn" to navn)

    private fun changes(
        new: Set<String> = emptySet(),
        changed: Set<String> = emptySet(),
        deleted: Set<String> = emptySet(),
    ) = SyncResult(new, changed, deleted)

    /** A matcher for any resource type. A Mockito matcher returns null, and Kotlin does not accept null here. */
    private fun anyKey() = any(FintResourceRef::class.java) ?: key

    private fun anyInstant() = any(Instant::class.java) ?: Instant.EPOCH

    /** Makes the resource store give [result] for all hashes. An unstubbed hasher gives the hash 0. */
    private fun storeGives(result: SyncResult) {
        given(resourceStore.replace(anyKey(), anyMap())).willReturn(result)
    }

    /** Makes the sync store tell that a full sync is due. Without this call, no full sync is due. */
    private fun fullSyncIsDue() {
        given(syncStore.add(anyKey(), anyInstant())).willReturn(true)
    }

    @BeforeEach
    fun `the resource store finds no changes`() {
        storeGives(changes())
    }

    @Nested
    inner class Hashes {
        @Test
        fun `the hash of each resource goes to the store with the id of the resource`() {
            given(resourceHasher.hash(ola)).willReturn(10)
            given(resourceHasher.hash(kari)).willReturn(20)

            syncService.sync("test.no", key, listOf(ola, kari))

            verify(resourceStore).replace(key, mapOf("1" to ResourceHash(10), "2" to ResourceHash(20)))
        }

        @Test
        fun `the last resource wins for a repeated id`() {
            val first = resource("1", "Ola")
            val last = resource("1", "Kari")
            fullSyncIsDue()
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
            fullSyncIsDue()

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
    inner class FullSyncDecision {
        @Test
        fun `the sync store gets the resource type and the current time`() {
            val timestamp = ArgumentCaptor.forClass(Instant::class.java)
            val before = Instant.now()

            syncService.sync("test.no", key, listOf(ola))

            verify(syncStore).add(eq(key) ?: key, timestamp.capture() ?: Instant.EPOCH)
            assertTrue(timestamp.value in before..Instant.now())
        }
    }

    @Nested
    inner class FullSync {
        @Test
        fun `a full sync that is due sends all resources, also the resources that did not change`() {
            fullSyncIsDue()

            syncService.sync("test.no", key, listOf(ola, kari))

            verify(syncSender).fullSync("test.no", key, mapOf("1" to ola, "2" to kari))
        }

        @Test
        fun `a full sync that is due sends no delta sync and no delete sync`() {
            fullSyncIsDue()
            storeGives(changes(new = setOf("1"), deleted = setOf("9")))

            syncService.sync("test.no", key, listOf(ola, kari))

            verify(syncSender, never()).deltaSync(anyString(), anyKey(), anyMap())
            verify(syncSender, never()).deleteSync(anyString(), anyKey(), anySet())
        }
    }

    @Nested
    inner class DeltaSync {
        @Test
        fun `the new and the changed resources go in a delta sync`() {
            storeGives(changes(new = setOf("1"), changed = setOf("2")))

            syncService.sync("test.no", key, listOf(ola, kari, per))

            verify(syncSender).deltaSync("test.no", key, mapOf("1" to ola, "2" to kari))
        }

        @Test
        fun `the deleted ids go in a delete sync`() {
            storeGives(changes(deleted = setOf("8", "9")))

            syncService.sync("test.no", key, listOf(ola))

            verify(syncSender).deleteSync("test.no", key, setOf("8", "9"))
        }

        @Test
        fun `a sync with no full sync due sends no full sync`() {
            storeGives(changes(new = setOf("1")))

            syncService.sync("test.no", key, listOf(ola))

            verify(syncSender, never()).fullSync(anyString(), anyKey(), anyMap())
        }
    }

    @Nested
    inner class FailedSend {
        private val error = IllegalStateException("Core 2 does not answer")

        @Test
        fun `a failed full sync removes the hashes of the resource type`() {
            fullSyncIsDue()
            willThrow(error).given(syncSender).fullSync(anyString(), anyKey(), anyMap())

            assertThrows<IllegalStateException> { syncService.sync("test.no", key, listOf(ola)) }

            verify(resourceStore).remove(key)
        }

        @Test
        fun `a failed delta sync removes the hashes of the resource type`() {
            willThrow(error).given(syncSender).deltaSync(anyString(), anyKey(), anyMap())

            assertThrows<IllegalStateException> { syncService.sync("test.no", key, listOf(ola)) }

            verify(resourceStore).remove(key)
        }

        @Test
        fun `a failed delete sync removes the hashes of the resource type`() {
            willThrow(error).given(syncSender).deleteSync(anyString(), anyKey(), anySet())

            assertThrows<IllegalStateException> { syncService.sync("test.no", key, listOf(ola)) }

            verify(resourceStore).remove(key)
        }

        @Test
        fun `a failed send throws the same error to the caller`() {
            fullSyncIsDue()
            willThrow(error).given(syncSender).fullSync(anyString(), anyKey(), anyMap())

            val thrown = assertThrows<IllegalStateException> { syncService.sync("test.no", key, listOf(ola)) }

            assertSame(error, thrown)
        }

        @Test
        fun `a sync that does not fail keeps the hashes`() {
            syncService.sync("test.no", key, listOf(ola))

            verify(resourceStore, never()).remove(anyKey())
        }
    }

    @Nested
    inner class UnknownResourceType {
        @Test
        fun `a resource type that is not in the model is ignored`() {
            val unknown = FintResourceRef.of("administrasjon", "personal", "unknown")

            syncService.sync("test.no", unknown, listOf(ola))

            verifyNoInteractions(resourceStore, resourceHasher, syncSender, syncStore)
        }
    }
}
