package no.novari.fint.core.bridge.jackson

import org.springframework.stereotype.Component
import tools.jackson.databind.DeserializationContext
import tools.jackson.databind.deser.DeserializationProblemHandler
import tools.jackson.databind.module.SimpleModule

/**
 * Reads an enum index with a leading zero, such as "03".
 * Core 1 accepts that value, and Jackson 3 rejects it without this module.
 */
@Component
class LeadingZeroEnumIndexModule : SimpleModule() {
    override fun setupModule(context: SetupContext) {
        super.setupModule(context)
        context.addHandler(LeadingZeroEnumIndexHandler())
    }
}

private class LeadingZeroEnumIndexHandler : DeserializationProblemHandler() {
    override fun handleWeirdStringValue(
        ctxt: DeserializationContext,
        targetType: Class<*>,
        valueToConvert: String,
        failureMsg: String?,
    ): Any? {
        val index = valueToConvert.takeIf { it.startsWith("0") }?.toIntOrNull()
        return index?.let { targetType.enumConstants?.getOrNull(it) } ?: NOT_HANDLED
    }
}
