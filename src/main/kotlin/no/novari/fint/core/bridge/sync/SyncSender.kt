package no.novari.fint.core.bridge.sync

import no.fintlabs.adapter.models.sync.SyncPage
import no.fintlabs.adapter.models.sync.SyncPageEntry
import no.fintlabs.adapter.models.sync.SyncPageMetadata
import no.fintlabs.adapter.models.sync.SyncType
import no.novari.fint.core.model.FintResourceRef
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import java.util.UUID

@Service
class SyncSender(
    private val restClient: RestClient,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun fullSync(
        orgId: String,
        resourceRef: FintResourceRef,
        resources: Map<String, Any>,
    ) = send(SyncType.FULL, orgId, resourceRef, resources.toEntries())

    fun deltaSync(
        orgId: String,
        resourceRef: FintResourceRef,
        resources: Map<String, Any>,
    ) = send(SyncType.DELTA, orgId, resourceRef, resources.toEntries())

    fun deleteSync(
        orgId: String,
        resourceRef: FintResourceRef,
        ids: Set<String>,
    ) = send(SyncType.DELETE, orgId, resourceRef, ids.map { SyncPageEntry.of(it, null) })

    private fun send(
        syncType: SyncType,
        orgId: String,
        resourceRef: FintResourceRef,
        entries: List<SyncPageEntry>,
    ) {
        syncPages(syncType, orgId, entries).forEach { page ->
            val response =
                restClient
                    .method(syncType.httpMethod)
                    .uri(
                        "/{domainName}/{packageName}/{resourceName}",
                        resourceRef.domainName,
                        resourceRef.packageName,
                        resourceRef.resourceName,
                    ).body(page)
                    .retrieve()
                    .toBodilessEntity()
            logger.debug("{} sync page {} returned {}", syncType, page.metadata, response.statusCode)
        }
    }

    private fun syncPages(
        syncType: SyncType,
        orgId: String,
        entries: List<SyncPageEntry>,
    ): List<SyncPage> {
        val corrId = UUID.randomUUID().toString()
        val chunks = entries.chunked(PAGING_SIZE)

        return chunks.mapIndexed { index, chunk ->
            val metadata =
                SyncPageMetadata
                    .builder()
                    .adapterId(ADAPTER_ID)
                    .corrId(corrId)
                    .orgId(orgId)
                    .totalSize(entries.size.toLong())
                    .totalPages(chunks.size.toLong())
                    .page(index + 1L)
                    .pageSize(chunk.size.toLong())
                    .build()
            SyncPage
                .builder()
                .metadata(metadata)
                .resources(chunk)
                .syncType(syncType)
                .build()
        }
    }

    private fun Map<String, Any>.toEntries() = map { (id, resource) -> SyncPageEntry.of(id, resource) }

    companion object {
        const val PAGING_SIZE = 1000
        private const val ADAPTER_ID = "fint-core-bridge"
    }
}
