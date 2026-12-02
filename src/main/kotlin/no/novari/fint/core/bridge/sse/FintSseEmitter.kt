package no.novari.fint.core.bridge.sse

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

data class FintSseEmitter(
    val id: String,
    val client: String,
) : SseEmitter()
