package no.novari.fint.core.bridge.config

import jakarta.servlet.DispatcherType
import no.novari.fint.core.bridge.config.WebConfig.Companion.PROVIDER_PATH
import no.novari.resource.server.authentication.CorePrincipal
import no.novari.resource.server.converter.CorePrincipalConverter
import no.novari.resource.server.enums.FintType
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.authorization.AuthorizationDecision
import org.springframework.security.authorization.AuthorizationManager
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.intercept.RequestAuthorizationContext

@Configuration
@EnableWebSecurity
class SecurityConfiguration {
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
                    .access(adapterOfComponent())
                    .anyRequest()
                    .denyAll()
            }.oauth2ResourceServer { oauth2 -> oauth2.jwt { it.jwtAuthenticationConverter(::corePrincipal) } }
            .build()

    /** A token that is not a FINT credential gives 401. Without this, the converter throws and the caller gets 500. */
    private fun corePrincipal(jwt: Jwt): AbstractAuthenticationToken =
        try {
            principalConverter.convert(jwt)
        } catch (e: RuntimeException) {
            throw InvalidBearerTokenException("The token is not a FINT credentials", e)
        }

    private fun adapterOfComponent() =
        AuthorizationManager<RequestAuthorizationContext> { authentication, context ->
            AuthorizationDecision(isAdapterOfComponent(authentication.get(), context.variables))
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
}
