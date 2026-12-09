package no.novari.fint.core.bridge.resource

import org.springframework.stereotype.Component
import tools.jackson.databind.SerializationFeature
import tools.jackson.databind.json.JsonMapper
import java.nio.ByteBuffer
import java.security.MessageDigest

@Component
class ResourceHasher(
    jsonMapper: JsonMapper,
) {
    private val writer = jsonMapper.writer(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)

    fun hash(resource: Any): Long {
        val bytes = writer.writeValueAsBytes(resource)
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return ByteBuffer.wrap(digest).getLong()
    }
}
