package no.novari.fint.core.bridge

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@ConfigurationPropertiesScan
@SpringBootApplication
class FintCoreBridgeApplication

fun main(args: Array<String>) {
    runApplication<FintCoreBridgeApplication>(*args)
}
