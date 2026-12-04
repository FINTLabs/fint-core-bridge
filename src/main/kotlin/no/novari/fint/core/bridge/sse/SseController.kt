package no.novari.fint.core.bridge.sse

import no.novari.fint.core.bridge.web.HeaderConstants
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

@RestController
@RequestMapping("/sse", produces = [MediaType.APPLICATION_JSON_VALUE])
class SseController(
    private val sseService: SseService,
) {
    @GetMapping("/{id}", produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun subscribe(
        @RequestHeader("x-allowed-asset-ids") allowedAssetIds: Array<String>,
        @RequestHeader(HeaderConstants.ORG_ID) orgId: String,
        @RequestHeader(HeaderConstants.CLIENT) client: String,
        @PathVariable domainName: String,
        @PathVariable packageName: String,
        @PathVariable id: String,
    ): ResponseEntity<SseEmitter> {
        if (!allowedAssetIds.contains(orgId)) {
            return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .header("x-Error", "Invalid orgID $orgId")
                .build()
        }

        return ResponseEntity.ok(sseService.subscribe(SubscriptionKey.of(domainName, packageName, orgId), id, client))
    }
}
