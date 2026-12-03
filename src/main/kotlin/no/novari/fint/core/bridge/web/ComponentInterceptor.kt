package no.novari.fint.core.bridge.web

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import no.novari.fint.core.model.FintModel
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.servlet.HandlerInterceptor
import org.springframework.web.servlet.HandlerMapping

/**
 * Intercepts each request and verifies that the domain and package name of the path is a valid component in FINT.
 */
@Component
class ComponentInterceptor : HandlerInterceptor {
    override fun preHandle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        handler: Any,
    ): Boolean {
        val variables =
            request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE) as? Map<*, *> ?: return true
        val domainName = variables["domainName"] as? String ?: return true
        val packageName = variables["packageName"] as? String ?: return true

        if (FintModel.refsIn(domainName, packageName).isNotEmpty()) return true

        response.sendError(HttpStatus.NOT_FOUND.value())
        return false
    }
}
