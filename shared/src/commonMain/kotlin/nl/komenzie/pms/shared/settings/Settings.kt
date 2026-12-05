package nl.komenzie.pms.shared.settings

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.serializers.DayOfWeekSerializer
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonElement
import nl.komenzie.pms.shared.api.PmsJson
import kotlin.uuid.Uuid

/** Where a setting may be set. */
enum class SettingScope {
    /** Any space; sub-spaces override their ancestors. */
    ANY_SPACE,

    /** Only on the GLOBAL space (organisation-wide). */
    GLOBAL_ONLY,
}

/** A typed setting. [key] is what is stored in `space_setting.key`. */
class SettingKey<T>(
    val key: String,
    val serializer: KSerializer<T>,
    val default: T,
    val scope: SettingScope = SettingScope.ANY_SPACE,
) {
    fun decode(json: JsonElement): T = PmsJson.decodeFromJsonElement(serializer, json)

    fun encode(value: T): JsonElement = PmsJson.encodeToJsonElement(serializer, value)
}

/**
 * Every space setting. Add new ones here. The defaults are the values in effect when no space on
 * the path sets the key.
 */
object SpaceSettings {
    /** The workflow new lists get. Seeded on GLOBAL as the 'Standaard' workflow. */
    val DEFAULT_WORKFLOW = SettingKey("workflow.default", Uuid.serializer().nullable, null)

    /** Time zone for dates and times without a zone (task due times, DATE_TIME properties). */
    val TIME_ZONE = SettingKey("general.time_zone", String.serializer(), "Europe/Amsterdam", SettingScope.GLOBAL_ONLY)

    val WEEK_STARTS_ON = SettingKey("general.week_starts_on", DayOfWeekSerializer, DayOfWeek.MONDAY)

    /** Who may log in with Planning Center: everyone in the organisation, or only people with access to a space. */
    val LOGIN_POLICY =
        SettingKey("access.login_policy", LoginPolicy.serializer(), LoginPolicy.ORGANIZATION_MEMBERS, SettingScope.GLOBAL_ONLY)

    /** Days a completed project stays in the normal list views before it is only shown as archived. */
    val COMPLETED_PROJECT_VISIBLE_DAYS = SettingKey("lists.completed_project_visible_days", Int.serializer(), 30)

    val all: List<SettingKey<*>> = listOf(DEFAULT_WORKFLOW, TIME_ZONE, WEEK_STARTS_ON, LOGIN_POLICY, COMPLETED_PROJECT_VISIBLE_DAYS)

    fun byKey(key: String): SettingKey<*>? = all.firstOrNull { it.key == key }
}

@Serializable
enum class LoginPolicy {
    /** Everyone in the configured Planning Center organisation (they see nothing until granted). */
    ORGANIZATION_MEMBERS,

    /** Only people who have access to at least one space. */
    GRANTED_USERS_ONLY,
}

/**
 * Resolves inherited settings. [pathFromRoot] holds the stored settings of each space from GLOBAL
 * down to the space being asked about; the deepest space that sets a key wins.
 */
class SettingsResolver(
    private val pathFromRoot: List<Map<String, JsonElement>>,
) {
    fun <T> get(key: SettingKey<T>): T = pathFromRoot.lastOrNull { key.key in it }?.let { key.decode(it.getValue(key.key)) } ?: key.default

    /** The index in [pathFromRoot] that supplies the value, or null for the code default. */
    fun sourceIndex(key: SettingKey<*>): Int? = pathFromRoot.indexOfLast { key.key in it }.takeIf { it >= 0 }
}
