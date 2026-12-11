package no.novari.fint.core.bridge.sync

import no.novari.fint.core.model.FintResourceRef
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpMethod
import org.springframework.mock.http.client.MockClientHttpRequest
import org.springframework.test.web.client.ExpectedCount
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.anything
import org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest
import org.springframework.test.web.client.response.MockRestResponseCreators.withServerError
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.HttpServerErrorException
import org.springframework.web.client.RestClient
import tools.jackson.databind.json.JsonMapper
import java.net.URI
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * Unit test for the [SyncSender].
 * The sender makes the sync pages and sends each page to Core 2.
 * A mock server takes the place of Core 2 and keeps each request, so a test can read the pages.
 */
class SyncSenderTest {
    private val builder = RestClient.builder().baseUrl("http://test.felleskomponent.no/provider")
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val syncSender = SyncSender(builder.build())
    private val jsonMapper = JsonMapper.builder().build()

    private val key = FintResourceRef.of("administrasjon", "personal", "personalressurs")
    private val requests = mutableListOf<MockClientHttpRequest>()

    /** Makes the server answer 200 to each request. Without this call, a request fails the test. */
    private fun acceptRequests() {
        server
            .expect(ExpectedCount.manyTimes()) { requests += it as MockClientHttpRequest }
            .andRespond(withSuccess())
    }

    private fun resources(count: Int) = (1..count).associate { "$it" to mapOf("navn" to "navn $it") }

    /** The JSON body of each request, in the order that the server got them. */
    private fun pages(): List<Map<*, *>> = requests.map { jsonMapper.readValue(it.bodyAsString, Map::class.java) }

    private fun Map<*, *>.metadata() = this["metadata"] as Map<*, *>

    private fun Map<*, *>.resources() = (this["resources"] as List<*>).map { it as Map<*, *> }

    @Nested
    inner class Request {
        @Test
        fun `a full sync is a POST with the sync type FULL`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(1))

            assertEquals(HttpMethod.POST, requests.single().method)
            assertEquals("FULL", pages().single()["syncType"])
        }

        @Test
        fun `a delta sync is a PATCH with the sync type DELTA`() {
            acceptRequests()

            syncSender.deltaSync("test.no", key, resources(1))

            assertEquals(HttpMethod.PATCH, requests.single().method)
            assertEquals("DELTA", pages().single()["syncType"])
        }

        @Test
        fun `a delete sync is a DELETE with the sync type DELETE`() {
            acceptRequests()

            syncSender.deleteSync("test.no", key, setOf("1"))

            assertEquals(HttpMethod.DELETE, requests.single().method)
            assertEquals("DELETE", pages().single()["syncType"])
        }

        @Test
        fun `the request goes to the path of the resource type`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(1))

            assertEquals(
                URI("http://test.felleskomponent.no/provider/administrasjon/personal/personalressurs"),
                requests.single().uri,
            )
        }
    }

    @Nested
    inner class Entries {
        @Test
        fun `each resource is an entry with its id`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, mapOf("1" to mapOf("navn" to "Ola"), "2" to mapOf("navn" to "Kari")))

            val entries = pages().single().resources()
            assertEquals(listOf("1", "2"), entries.map { it["identifier"] })
            assertEquals(listOf(mapOf("navn" to "Ola"), mapOf("navn" to "Kari")), entries.map { it["resource"] })
        }

        @Test
        fun `a delete sync sends each id without a resource`() {
            acceptRequests()

            syncSender.deleteSync("test.no", key, setOf("1", "2"))

            val entries = pages().single().resources()
            assertEquals(listOf("1", "2"), entries.map { it["identifier"] })
            assertTrue(entries.all { it["resource"] == null })
        }
    }

    @Nested
    inner class Metadata {
        @Test
        fun `the metadata has the org of the sync`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(1))

            assertEquals("test.no", pages().single().metadata()["orgId"])
        }

        @Test
        fun `the metadata has the adapter id of the bridge`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(1))

            assertEquals("fint-core-bridge", pages().single().metadata()["adapterId"])
        }

        @Test
        fun `a sync of one page has the sizes of that page`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(3))

            val metadata = pages().single().metadata()
            assertEquals(1, metadata["page"])
            assertEquals(1, metadata["totalPages"])
            assertEquals(3, metadata["pageSize"])
            assertEquals(3, metadata["totalSize"])
        }

        @Test
        fun `two syncs have different corrIds`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(1))
            syncSender.fullSync("test.no", key, resources(1))

            val (first, second) = pages().map { it.metadata()["corrId"] }
            assertNotEquals(first, second)
        }
    }

    @Nested
    inner class Paging {
        private val onePage = SyncSender.PAGING_SIZE
        private val twoPages = SyncSender.PAGING_SIZE + 1

        @Test
        fun `resources that fill one page go in one request`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(onePage))

            assertEquals(1, requests.size)
        }

        @Test
        fun `one resource more than a page goes in a second request`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(twoPages))

            assertEquals(2, requests.size)
        }

        @Test
        fun `each page has its page number and its size`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(twoPages))

            val metadata = pages().map { it.metadata() }
            assertEquals(listOf(1, 2), metadata.map { it["page"] })
            assertEquals(listOf(onePage, 1), metadata.map { it["pageSize"] })
        }

        @Test
        fun `each page has the totals of the sync`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(twoPages))

            val metadata = pages().map { it.metadata() }
            assertEquals(listOf(2, 2), metadata.map { it["totalPages"] })
            assertEquals(listOf(twoPages, twoPages), metadata.map { it["totalSize"] })
        }

        @Test
        fun `all pages of one sync have the same corrId`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(twoPages))

            val (first, second) = pages().map { it.metadata()["corrId"] }
            assertEquals(first, second)
        }

        @Test
        fun `the pages hold all resources in the order of the sync`() {
            acceptRequests()

            syncSender.fullSync("test.no", key, resources(twoPages))

            val ids = pages().flatMap { page -> page.resources().map { it["identifier"] } }
            assertEquals((1..twoPages).map { "$it" }, ids)
        }

        @Test
        fun `a delete sync is paged in the same way`() {
            acceptRequests()

            syncSender.deleteSync("test.no", key, (1..twoPages).map { "$it" }.toSet())

            assertEquals(listOf(onePage, 1), pages().map { it.metadata()["pageSize"] })
        }
    }

    @Nested
    inner class NoResources {
        @Test
        fun `a full sync without resources sends no request`() {
            syncSender.fullSync("test.no", key, emptyMap())

            server.verify()
        }

        @Test
        fun `a delta sync without resources sends no request`() {
            syncSender.deltaSync("test.no", key, emptyMap())

            server.verify()
        }

        @Test
        fun `a delete sync without ids sends no request`() {
            syncSender.deleteSync("test.no", key, emptySet())

            server.verify()
        }
    }

    @Nested
    inner class Failure {
        @Test
        fun `a server error from Core 2 throws`() {
            server.expect(anything()).andRespond(withServerError())

            assertThrows<HttpServerErrorException> { syncSender.fullSync("test.no", key, resources(1)) }
        }

        @Test
        fun `a client error from Core 2 throws`() {
            server.expect(anything()).andRespond(withBadRequest())

            assertThrows<HttpClientErrorException> { syncSender.fullSync("test.no", key, resources(1)) }
        }

        /** The server expects one request only. A second request fails the test with another error type. */
        @Test
        fun `the pages after a failed page are not sent`() {
            server.expect(anything()).andRespond(withServerError())

            assertThrows<HttpServerErrorException> {
                syncSender.fullSync("test.no", key, resources(SyncSender.PAGING_SIZE + 1))
            }
        }
    }
}
