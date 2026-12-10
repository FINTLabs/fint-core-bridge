package no.novari.fint.core.bridge.config

import jakarta.servlet.DispatcherType
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import no.novari.fint.core.bridge.config.WebConfig.Companion.PROVIDER_PATH
import no.novari.fint.core.bridge.web.HeaderConstants
import no.novari.resource.server.authentication.CorePrincipal
import no.novari.resource.server.converter.CorePrincipalConverter
import no.novari.resource.server.enums.FintType
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.authorization.AuthorizationDecision
import org.springframework.security.authorization.AuthorizationDeniedException
import org.springframework.security.authorization.AuthorizationManager
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.intercept.RequestAuthorizationContext

@Configuration
@EnableWebSecurity
class SecurityConfiguration(
    private val bridgeProperties: BridgeProperties,
) {
    private val principalConverter = CorePrincipalConverter()

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain =
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { requests ->
                requests
                    // Without this rule, a 400 or a 415 from Spring MVC changes to a 403
                    .dispatcherTypeMatchers(DispatcherType.ERROR)
                    .permitAll()
                    .requestMatchers("$PROVIDER_PATH/**")
                    .access(adapterOfBridge())
                    .requestMatchers(*PERMITTED_ENDPOINTS)
                    .permitAll()
                    .anyRequest()
                    .denyAll()
            }.oauth2ResourceServer { oauth2 -> oauth2.jwt { it.jwtAuthenticationConverter(::corePrincipal) } }
            .exceptionHandling { it.accessDeniedHandler(::accessDenied) }
            .build()

    /** A token that is not a FINT credential gives 401. Without this, the converter throws and the caller gets 500. */
    private fun corePrincipal(jwt: Jwt): AbstractAuthenticationToken =
        try {
            principalConverter.convert(jwt)
        } catch (e: RuntimeException) {
            throw InvalidBearerTokenException("The token is not a FINT credentials", e)
        }

    private fun adapterOfBridge() =
        AuthorizationManager<RequestAuthorizationContext> { authentication, context ->
            val orgId = context.request.getHeader(HeaderConstants.ORG_ID)

            when {
                !isAdapterOfComponent(authentication.get(), context.variables) -> AuthorizationDecision(false)
                orgId == null -> AuthorizationDecision(false)
                !hasBridgeOrg(authentication.get(), orgId) -> InvalidOrg(orgId)
                else -> AuthorizationDecision(true)
            }
        }

    /** A denial because of the org of the request. */
    private class InvalidOrg(
        val orgId: String,
    ) : AuthorizationDecision(false)

    /** Core 1 answers a wrong org with a 403 and the x-Error header. The bridge gives the same answer. */
    private fun accessDenied(
        request: HttpServletRequest,
        response: HttpServletResponse,
        exception: AccessDeniedException,
    ) {
        val invalidOrg = (exception as? AuthorizationDeniedException)?.authorizationResult as? InvalidOrg
        invalidOrg?.let { response.setHeader("x-Error", "Invalid orgID ${it.orgId}") }

        BearerTokenAccessDeniedHandler().handle(request, response, exception)
    }

    /**
     * Core 1 adapters ask for the scope fint-client, so the scope does not tell if the caller is an adapter.
     * The type does, and it comes from the username.
     */
    private fun isAdapterOfComponent(
        authentication: Authentication,
        pathVariables: Map<String, String>,
    ): Boolean {
        val principal = authentication as? CorePrincipal ?: return false
        val domainName = pathVariables["domainName"]?.lowercase() ?: return false
        val packageName = pathVariables["packageName"]?.lowercase() ?: return false

        return principal.type == FintType.ADAPTER &&
            principal.scopes.isNotEmpty() &&
            principal.hasComponent(domainName, packageName)
    }

    /**
     * The org of the request must be the org of [BridgeProperties.orgId] or one of its sub-orgs.
     * The token must have the org of the request as an asset.
     */
    private fun hasBridgeOrg(
        authentication: Authentication,
        orgId: String,
    ): Boolean {
        val principal = authentication as? CorePrincipal ?: return false
        val requestOrg = orgId.toOrgId()

        return requestOrg.isOrgOrSubOrgOf(bridgeProperties.orgId.toOrgId()) && principal.assets.any { it.toOrgId() == requestOrg }
    }

    /** Gives one spelling of an org id, so foo-no and FOO.NO are the same org as foo.no. */
    private fun String.toOrgId() = trim().lowercase().replace('-', '.').replace('_', '.')

    /**
     * test.afk.no is a sub-org of afk.no. The dot before the org keeps out bafk.no.
     * afk.no.bfk.no is a sub-org of bfk.no, so it does not end with the org.
     */
    private fun String.isOrgOrSubOrgOf(org: String) = this == org || endsWith(".$org")

    companion object {
        val PERMITTED_ENDPOINTS = arrayOf("/actuator/health/**", "/actuator/prometheus")
    }
}
