package nl.komenzie.pms.common.persistence

import io.quarkus.hibernate.orm.JsonFormat
import io.quarkus.hibernate.orm.PersistenceUnitExtension
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Version
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import nl.komenzie.pms.shared.api.PmsJson
import org.hibernate.type.descriptor.WrapperOptions
import org.hibernate.type.descriptor.java.JavaType
import org.hibernate.type.format.FormatMapper
import java.time.Instant
import java.util.UUID
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid
import kotlin.uuid.toKotlinUuid

/** New primary keys are UUIDv7: unique everywhere, and time-ordered for index locality. */
@OptIn(kotlin.uuid.ExperimentalUuidApi::class)
fun newId(): UUID = Uuid.generateV7().toJavaUuid()

fun UUID.toShared(): Uuid = toKotlinUuid()

fun Uuid.toJava(): UUID = toJavaUuid()

/** JSON columns are mapped as raw JSON text; use this to read an object column. */
fun String.asJsonObject(): JsonObject = PmsJson.parseToJsonElement(this).jsonObject

/**
 * Columns every editable record has: who created and last changed it, when, and an optimistic-lock
 * version. The version protects against lost updates when two devices edit the same record.
 */
@MappedSuperclass
abstract class AuditedEntity : PanacheEntityBase {
    var createdAt: Instant = Instant.now()
    var createdBy: UUID? = null
    var updatedAt: Instant = Instant.now()
    var updatedBy: UUID? = null

    @Version
    var version: Long = 0

    @PrePersist
    fun onPersist() {
        updatedAt = createdAt
    }

    @PreUpdate
    fun onUpdate() {
        updatedAt = Instant.now()
    }
}

/**
 * Maps `jsonb` columns. Entities keep JSON as raw text (`String`) and the mapping to
 * `:shared` types happens with [PmsJson] in the mappers, so the stored JSON matches the API
 * exactly. Replaces Hibernate's default Jackson/JSON-B mapper, which this project doesn't use.
 */
@JsonFormat
@PersistenceUnitExtension
class RawJsonFormatMapper : FormatMapper {
    override fun <T : Any?> fromString(
        charSequence: CharSequence?,
        javaType: JavaType<T>,
        wrapperOptions: WrapperOptions,
    ): T {
        require(javaType.javaTypeClass == String::class.java) { "JSON columns must be mapped as String, got ${javaType.javaTypeClass}" }
        @Suppress("UNCHECKED_CAST")
        return charSequence?.toString() as T
    }

    override fun <T : Any?> toString(
        value: T,
        javaType: JavaType<T>,
        wrapperOptions: WrapperOptions,
    ): String? {
        require(javaType.javaTypeClass == String::class.java) { "JSON columns must be mapped as String, got ${javaType.javaTypeClass}" }
        return value as String?
    }
}
