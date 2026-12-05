package nl.komenzie.pms.shared.property

import kotlinx.serialization.Serializable

@Serializable
enum class PropertyType {
    TEXT,

    /** AsciiDoc, may reference attachments. */
    RICH_TEXT,
    NUMBER,
    CHECKBOX,
    DATE,

    /** Wall-clock date and time in the organisation's time zone (`general.time_zone`). */
    DATE_TIME,
    SELECT,
    MULTI_SELECT,
    USERS,
    URL,
    EMAIL,
    PHONE,
    ATTACHMENTS,
}
