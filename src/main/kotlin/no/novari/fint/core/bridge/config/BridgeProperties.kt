package no.novari.fint.core.bridge.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("fint.bridge")
data class BridgeProperties(
    val orgId: String,
    val adapterId: String = "fint-core-bridge",
)
