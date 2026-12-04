package no.novari.fint.core.bridge.status

import no.fint.event.model.Event
import no.novari.fint.core.bridge.web.HeaderConstants
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/status")
class StatusController {
    @GetMapping
    fun status(
        @RequestHeader(HeaderConstants.ORG_ID) orgId: String,
        @RequestHeader(HeaderConstants.CLIENT) client: String,
        @RequestHeader(name = "x-source", required = false) source: String,
        @RequestBody event: Event<*>,
    ) {
    }
}
