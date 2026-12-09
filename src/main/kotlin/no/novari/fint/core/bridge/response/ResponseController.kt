package no.novari.fint.core.bridge.response

import no.fint.event.model.Event
import no.novari.fint.core.bridge.event.withCaller
import no.novari.fint.core.bridge.web.HeaderConstants
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/response", consumes = [MediaType.APPLICATION_JSON_VALUE])
class ResponseController(
    private val responseService: ResponseService,
) {
    @PostMapping
    fun response(
        @RequestHeader(HeaderConstants.ORG_ID) orgId: String,
        @RequestHeader(HeaderConstants.CLIENT) client: String,
        @RequestHeader(HeaderConstants.SOURCE, required = false) source: String?,
        @PathVariable domainName: String,
        @PathVariable packageName: String,
        @RequestBody event: Event<Any>,
    ) = if (responseService.handleResponse(domainName, packageName, event.withCaller(orgId, client, source))) {
        ResponseEntity.ok().build()
    } else {
        ResponseEntity.status(HttpStatus.GONE).body("Unknown Event object from adapter")
    }
}
