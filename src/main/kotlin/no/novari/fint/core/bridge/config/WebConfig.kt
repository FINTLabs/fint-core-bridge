package no.novari.fint.core.bridge.config

import no.novari.fint.core.bridge.config.WebConfig.Companion.PROVIDER_PATH
import no.novari.fint.core.bridge.web.ComponentInterceptor
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.client.RestClient
import org.springframework.web.filter.UrlHandlerFilter
import org.springframework.web.method.HandlerTypePredicate
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import org.springframework.web.util.pattern.PathPatternParser

@Configuration
class WebConfig(
    private val componentInterceptor: ComponentInterceptor,
) : WebMvcConfigurer {
    @Value("\${fint.bridge.core.provider.url:https://beta.felleskomponent.no/provider}")
    private lateinit var baseUrl: String

    /**
     * Makes the path non-case sensitive along with adding a base-url of [PROVIDER_PATH] to all classes annotated with [RestController].
     */
    override fun configurePathMatch(configurer: PathMatchConfigurer) {
        configurer
            .setPatternParser(PathPatternParser().apply { isCaseSensitive = false })
            .addPathPrefix(PROVIDER_PATH, HandlerTypePredicate.forAnnotation(RestController::class.java))
    }

    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(componentInterceptor)
    }

    @Bean
    fun restClient(): RestClient = RestClient.builder().baseUrl(baseUrl).build()

    /**
     * Allows trailing slash on all endpoints.
     */
    @Bean
    fun trailingSlashFilter(): UrlHandlerFilter = UrlHandlerFilter.trailingSlashHandler("/**").wrapRequest().build()

    companion object {
        private const val PROVIDER_PATH = "/{domainName}/{packageName}/provider"
    }
}
