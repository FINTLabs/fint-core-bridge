package no.novari.fint.core.bridge.sse

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.util.concurrent.ThreadLocalRandom
import java.util.concurrent.TimeUnit

data class FintSseEmitter(
    val id: String,
    val client: String,
) : SseEmitter(TimeUnit.MINUTES.toMillis(17 + ThreadLocalRandom.current().nextLong(2_000)))
