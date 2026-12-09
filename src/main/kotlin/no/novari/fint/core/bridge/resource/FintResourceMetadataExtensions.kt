package no.novari.fint.core.bridge.resource

import no.novari.fint.core.model.FintResourceMetadata

/**
 * Of all the Core 1 Administrasjon resources this is the only one that needs it's id specified.
 * The rest can choose its required attribute -> systemId fallback function below.
 */
private val mainIdOverrides = mapOf("variabellonn" to "kildesystemId")

/**
 * The id field that identifies a resource of this type.
 * It is the override, or the id field that the model requires, or systemId.
 * This has been tested against all 33 resources in Administrasjon Core 1.
 */
fun FintResourceMetadata.mainIdField(): String? {
    val required = attributes.filterNot { it.optional }.map { it.name }.toSet()
    return mainIdOverrides[name]
        ?: idFields.firstOrNull { it in required }
        ?: idFields.firstOrNull { it.equals("systemId", ignoreCase = true) }
}
