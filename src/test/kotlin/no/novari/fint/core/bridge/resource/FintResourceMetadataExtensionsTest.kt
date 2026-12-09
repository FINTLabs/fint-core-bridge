package no.novari.fint.core.bridge.resource

import no.novari.fint.core.model.FintAttribute
import no.novari.fint.core.model.FintModel
import no.novari.fint.core.model.FintResourceMetadata
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Tests the rule of [mainIdField] on metadata that the test makes.
 * Then a change in the information model does not change the result of these tests.
 */
class FintResourceMetadataExtensionsTest {
    /** Makes the metadata of a resource. An id field that is not in [required] is optional. */
    private fun metadata(
        name: String = "personalressurs",
        idFields: List<String>,
        required: List<String> = emptyList(),
    ): FintResourceMetadata {
        val attributes =
            (idFields + required).distinct().map {
                FintAttribute(it, String::class, list = false, optional = it !in required)
            }

        return mock(FintResourceMetadata::class.java).also {
            given(it.name).willReturn(name)
            given(it.idFields).willReturn(idFields)
            given(it.attributes).willReturn(attributes)
        }
    }

    @Test
    fun `the required id field is the main id`() {
        val metadata =
            metadata(idFields = listOf("brukernavn", "ansattnummer", "systemId"), required = listOf("ansattnummer"))

        assertEquals("ansattnummer", metadata.mainIdField())
    }

    @Test
    fun `the first id field wins when the model requires two`() {
        val metadata =
            metadata(idFields = listOf("ansattnummer", "systemId"), required = listOf("systemId", "ansattnummer"))

        assertEquals("ansattnummer", metadata.mainIdField())
    }

    @Test
    fun `a required field that is not an id field is not the main id`() {
        val metadata = metadata(idFields = listOf("brukernavn", "systemId"), required = listOf("navn"))

        assertEquals("systemId", metadata.mainIdField())
    }

    @Test
    fun `systemId is the main id when the model requires no id field`() {
        val metadata = metadata(idFields = listOf("brukernavn", "systemId"))

        assertEquals("systemId", metadata.mainIdField())
    }

    @Test
    fun `systemId is found in any letter case`() {
        val metadata = metadata(idFields = listOf("brukernavn", "systemid"))

        assertEquals("systemid", metadata.mainIdField())
    }

    @Test
    fun `there is no main id without a required id field and without systemId`() {
        val metadata = metadata(idFields = listOf("brukernavn"))

        assertNull(metadata.mainIdField())
    }

    @Test
    fun `there is no main id without id fields`() {
        val metadata = metadata(idFields = emptyList(), required = listOf("navn"))

        assertNull(metadata.mainIdField())
    }

    @Test
    fun `the override of variabellonn wins over a required id field`() {
        val metadata =
            metadata("variabellonn", idFields = listOf("kildesystemId", "systemId"), required = listOf("systemId"))

        assertEquals("kildesystemId", metadata.mainIdField())
    }

    /** This test uses the real model. It fails if the name in the override does not match the model. */
    @Test
    fun `variabellonn in the information model gets kildesystemId`() {
        val metadata = FintModel.byPath("administrasjon", "personal", "variabellonn")

        assertEquals("kildesystemId", metadata?.mainIdField())
    }
}
