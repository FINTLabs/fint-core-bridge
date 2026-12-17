package no.novari.fint.core.bridge.sse

import no.novari.fint.core.bridge.sync.RegisterService
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

@Service
class SseService(
    private val sseStore: SseStore,
    private val registerService: RegisterService,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun subscribe(
        key: SubscriptionKey,
        id: String,
        client: String,
    ): SseEmitter =
        FintSseEmitter(id, client).also {
            val started = System.nanoTime()
            logger.debug("SSE subscription starting: key={}, id={}, client={}, emitterTimeoutMs={}", key, id, client, it.timeout)
            it.onTimeout {
                logger.warn("SSE subscription timed out: key={}, id={}, elapsedMs={}", key, id, elapsedMillis(started))
            }
            it.onError { error ->
                logger
                    .warn(
                        "SSE subscription error: key={}, id={}, elapsedMs={}, errorType={}",
                        key,
                        id,
                        elapsedMillis(started),
                        error.javaClass.name,
                    )
            }
            it.onCompletion {
                logger.debug("SSE subscription completed: key={}, id={}, elapsedMs={}", key, id, elapsedMillis(started))
            }
            try {
                registerService.register(key.orgId) // Register to core2 when the provider registers.
                it.send(SseEmitter.event().comment("Heartbeat").reconnectTime(5000L))
                sseStore.add(key, it)
                logger.debug("SSE subscription stored: key={}, id={}, elapsedMs={}", key, id, elapsedMillis(started))
            } catch (error: Exception) {
                logger
                    .warn(
                        "SSE subscription setup failed: key={}, id={}, elapsedMs={}, errorType={}",
                        key,
                        id,
                        elapsedMillis(started),
                        error.javaClass.name,
                    )
                throw error
            }
        }

    private fun elapsedMillis(started: Long) = (System.nanoTime() - started) / 1_000_000
}
