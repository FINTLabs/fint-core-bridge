package no.novari.fint.core.bridge.status

import no.fint.event.model.Event
import no.novari.fint.core.bridge.web.HeaderConstants
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageConversionException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/status", consumes = [MediaType.APPLICATION_JSON_VALUE])
class StatusController(
    private val statusService: StatusService,
) {
    @PostMapping
    fun status(
        @RequestHeader(HeaderConstants.ORG_ID) orgId: String,
        @RequestHeader(HeaderConstants.CLIENT) client: String,
        @RequestHeader(name = "x-source", required = false) source: String?,
        @RequestBody event: Event<*>,
    ): ResponseEntity<Any> =
        if (statusService.updateStatus(event.withCaller(orgId, client, source))) {
            ResponseEntity.ok().build()
        } else {
            ResponseEntity.status(HttpStatus.GONE).body("Unknown Event object from adapter")
        }

    /** Sets the org and client of the event from the request headers, as Core 1 does. */
    fun Event<*>.withCaller(
        orgId: String,
        client: String,
        source: String?,
    ) = apply {
        this.orgId = orgId
        this.client = if (source.isNullOrBlank()) client else "$client $source"
    }

    /** Happens when the event is not as we expected, same as Core 1 */
    @ExceptionHandler(HttpMessageConversionException::class)
    fun handleInvalidEvent(): ResponseEntity<String> = ResponseEntity.badRequest().body("Invalid Event object from adapter")
}
