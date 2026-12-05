package nl.komenzie.pms.shared.access

import kotlinx.serialization.Serializable

/**
 * Access level in a space. **Order matters:** every level includes all levels declared before it.
 */
@Serializable
enum class PermissionLevel {
    /** Read everything in the space. */
    VIEW,

    /** VIEW, plus write comments. */
    COMMENT,

    /** COMMENT, plus create and change lists and tasks. */
    EDIT,

    /** EDIT, plus the space itself: settings, workflows, properties, sub-spaces and access. */
    MANAGE,
    ;

    fun includes(required: PermissionLevel): Boolean = ordinal >= required.ordinal

    companion object {
        fun max(
            a: PermissionLevel?,
            b: PermissionLevel?,
        ): PermissionLevel? =
            when {
                a == null -> b
                b == null -> a
                else -> if (a.ordinal >= b.ordinal) a else b
            }
    }
}
