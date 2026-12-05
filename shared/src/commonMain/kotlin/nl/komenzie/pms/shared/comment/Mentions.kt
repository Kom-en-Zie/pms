package nl.komenzie.pms.shared.comment

import kotlin.uuid.Uuid

/**
 * @-mentions in AsciiDoc comments, written as an inline macro with the user id as target and the
 * name people see as text:
 *
 * ```asciidoc
 * Kun jij hiernaar kijken, mention:0193a6e2-7c1d-7b8e-9f00-3c4d5e6f7a8b[Anna]?
 * ```
 *
 * Renderers show it as "@Anna". The id is what counts: renaming a user never breaks a mention.
 * Mentioned people get a notification if they can see the task, and start watching it.
 */
object Mentions {
    const val SCHEME = "mention:"

    private val MENTION =
        Regex("(^|[^A-Za-z0-9_-])mention:([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})")

    fun extract(asciidoc: String): Set<Uuid> =
        MENTION
            .findAll(asciidoc)
            .map { Uuid.parse(it.groupValues[2].lowercase()) }
            .toCollection(LinkedHashSet())

    /** A whole macro on one line: group 1 is the id, group 2 the name (with `]` escaped). */
    val MACRO = Regex("""mention:([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})\[((?:\\]|[^\]\n])*)]""")

    /** The macro for a mention; `]` in the name is escaped so it can't end the macro early. */
    fun macro(
        userId: Uuid,
        displayName: String,
    ): String = "$SCHEME$userId[${displayName.replace("]", "\\]")}]"
}
