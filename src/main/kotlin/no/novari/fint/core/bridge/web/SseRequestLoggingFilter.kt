package no.novari.fint.core.bridge.web

import jakarta.servlet.AsyncContext
import jakarta.servlet.AsyncEvent
import jakarta.servlet.AsyncListener
import jakarta.servlet.FilterChain
import jakarta.servlet.ServletRequest
import jakarta.servlet.ServletResponse
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletRequestWrapper
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/** Runs before security so rejected SSE requests can also be traced, without logging credentials. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
class SseRequestLoggingFilter : OncePerRequestFilter() {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun shouldNotFilter(request: HttpServletRequest): Boolean = !request.requestURI.contains("/provider/sse/", ignoreCase = true)

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val traceId = UUID.randomUUID().toString()
        val started = System.nanoTime()

        fun elapsedMillis() = (System.nanoTime() - started) / 1_000_000
        val attached = AtomicBoolean()
        val listener =
            object : AsyncListener {
                override fun onComplete(event: AsyncEvent) {
                    log.debug("SSE request completed: traceId={}, status={}, elapsedMs={}", traceId, response.status, elapsedMillis())
                }

                override fun onTimeout(event: AsyncEvent) {
                    log
                        .warn(
                            "SSE request async timeout: traceId={}, timeoutMs={}, elapsedMs={}",
                            traceId,
                            event.asyncContext.timeout,
                            elapsedMillis(),
                        )
                }

                override fun onError(event: AsyncEvent) {
                    log
                        .warn(
                            "SSE request async error: traceId={}, elapsedMs={}, errorType={}",
                            traceId,
                            elapsedMillis(),
                            event.throwable?.javaClass?.name,
                        )
                }

                override fun onStartAsync(event: AsyncEvent) {
                    event.asyncContext.addListener(this)
                }
            }
        val wrapped =
            object : HttpServletRequestWrapper(request) {
                private fun observe(context: AsyncContext): AsyncContext {
                    if (attached.compareAndSet(false, true)) context.addListener(listener)
                    return context
                }

                override fun startAsync(): AsyncContext = observe(super.startAsync())

                override fun startAsync(
                    request: ServletRequest,
                    response: ServletResponse,
                ): AsyncContext = observe(super.startAsync(request, response))
            }
        log.debug(
            "SSE request received: traceId={}, method={}, path={}, orgId={}, client={}, authorizationPresent={}",
            traceId,
            request.method,
            request.requestURI,
            request.getHeader(HeaderConstants.ORG_ID),
            request.getHeader(HeaderConstants.CLIENT),
            request.getHeader("Authorization") != null,
        )
        try {
            filterChain.doFilter(wrapped, response)
        } catch (error: Exception) {
            log.warn("SSE request failed: traceId={}, elapsedMs={}, errorType={}", traceId, elapsedMillis(), error.javaClass.name)
            throw error
        } finally {
            if (wrapped.isAsyncStarted) {
                val timeout = runCatching { wrapped.asyncContext.timeout }.getOrNull()
                log.debug("SSE request async started: traceId={}, timeoutMs={}, elapsedMs={}", traceId, timeout, elapsedMillis())
            } else {
                log.debug("SSE request dispatch ended: traceId={}, status={}, elapsedMs={}", traceId, response.status, elapsedMillis())
            }
        }
    }
}
