package no.novari.fint.core.bridge.sync

import no.fintlabs.adapter.models.sync.FullSyncPage
import no.fintlabs.adapter.models.sync.SyncPageEntry
import no.fintlabs.adapter.models.sync.SyncPageMetadata
import no.fintlabs.adapter.models.sync.SyncType
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import java.util.UUID
import kotlin.math.ceil

@Service
class Core2Sync(
    private val restClient: RestClient,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun fullsync(
        orgId: String,
        data: Map<String, Any>,
    ) {
        val id = UUID.randomUUID().toString()
        val totalPages = ceil(data.size / PAGING_SIZE.toDouble()).toInt() // Rounded up
        data.asSequence().chunked(PAGING_SIZE).forEachIndexed { index, chunk ->
            val syncPageEntries = chunk.toSyncPageEntries()
            val syncPage =
                FullSyncPage
                    .builder()
                    .metadata(
                        getSyncPageMetadata(orgId, id, chunk.size, totalPages, index, chunk.size),
                    ).resources(syncPageEntries)
                    .syncType(SyncType.FULL)
                    .build()
            val result =
                restClient
                    .post()
                    .body(syncPage)
                    .retrieve()
                    .toBodilessEntity()
            if (result.statusCode != HttpStatus.CREATED) {
                throw Exception("Something went wrong. Statuscode ${result.statusCode} instead of ${HttpStatus.CREATED} was received.")
            }
            logger.debug("Page {} completed with status {} ", index, result.statusCode)
        }
    }

    fun deltasync() {
    }

    fun deletsync() {
    }

    private fun List<Map.Entry<String, Any>>.toSyncPageEntries() = map { SyncPageEntry.of(it.key, it.value) }

    private fun getSyncPageMetadata(
        orgId: String,
        corrId: String,
        resourceAmount: Int,
        totalPages: Int,
        index: Int,
        size: Int,
    ): SyncPageMetadata? =
        SyncPageMetadata
            .builder()
            .orgId(orgId)
            .adapterId("fint-core-bridge")
            .corrId(corrId)
            .totalPages(totalPages.toLong())
            .totalSize(resourceAmount.toLong())
            .pageSize(size.toLong())
            .page((index / PAGING_SIZE.toLong()) + 1)
            .build()

    companion object {
        const val PAGING_SIZE = 1000
    }
}
