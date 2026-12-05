package nl.komenzie.pms.common.persistence

import io.quarkus.hibernate.orm.JsonFormat
import io.quarkus.hibernate.orm.PersistenceUnitExtension
import io.quarkus.hibernate.orm.panache.kotlin.PanacheEntityBase
import jakarta.enterprise.context.ApplicationScoped
import jakarta.persistence.EntityManager
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import jakarta.persistence.Version
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalTime
import kotlinx.datetime.toKotlinLocalDate
import kotlinx.datetime.toKotlinLocalTime
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import nl.komenzie.pms.common.error.ValidationProblem
import nl.komenzie.pms.shared.api.Ordering
import nl.komenzie.pms.shared.api.Placement
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.validation.ValidationError
import org.hibernate.type.descriptor.WrapperOptions
import org.hibernate.type.descriptor.java.JavaType
import org.hibernate.type.format.FormatMapper
import java.time.Instant
import java.util.UUID
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant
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

fun Instant.toShared(): kotlin.time.Instant = toKotlinInstant()

fun kotlin.time.Instant.toJava(): Instant = toJavaInstant()

fun java.time.LocalDate.toShared(): kotlinx.datetime.LocalDate = toKotlinLocalDate()

fun kotlinx.datetime.LocalDate.toJava(): java.time.LocalDate = toJavaLocalDate()

fun java.time.LocalTime.toShared(): kotlinx.datetime.LocalTime = toKotlinLocalTime()

fun kotlinx.datetime.LocalTime.toJava(): java.time.LocalTime = toJavaLocalTime()

/** Encodes a `:shared` value as raw JSON text for a `jsonb` column. */
fun <T> KSerializer<T>.toJsonText(value: T): String = PmsJson.encodeToString(this, value)

/**
 * Places an item among [siblings] (which must not include the item itself) and applies any
 * renumbering to them. Returns the new position and the siblings whose position changed.
 */
fun <E> place(
    siblings: List<E>,
    placement: Placement,
    idOf: (E) -> UUID,
    positionOf: (E) -> Double,
    setPosition: (E, Double) -> Unit,
): Pair<Double, List<E>> {
    val result =
        try {
            Ordering.place(siblings.map { idOf(it).toShared() to positionOf(it) }, placement)
        } catch (_: IllegalArgumentException) {
            throw ValidationProblem(listOf(ValidationError("placement", "unknown_sibling")))
        }
    val changed =
        result.renumbered.map { (id, position) ->
            siblings.first { idOf(it).toShared() == id }.also { setPosition(it, position) }
        }
    return result.position to changed
}

/** Flushes pending changes, so database rule violations surface inside the service call. */
@ApplicationScoped
class Db(
    val em: EntityManager,
) {
    fun flush() = em.flush()
}
