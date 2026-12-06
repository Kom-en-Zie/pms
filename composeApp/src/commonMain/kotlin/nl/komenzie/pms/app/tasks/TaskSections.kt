package nl.komenzie.pms.app.tasks

import androidx.compose.runtime.mutableStateMapOf

/** The parts of a task that can be folded away. Lists start folded when they have nothing in them. */
enum class TaskSection(
    internal val foldedWhenEmpty: Boolean,
) {
    DESCRIPTION(false),
    PROPERTIES(false),
    SUBTASKS(true),
    ATTACHMENTS(true),
    RELATIONS(true),
    LINKS(true),
}

/**
 * Which sections of the open task are expanded. A section follows its default until it is opened
 * or closed, by hand or by getting content, and then stays that way: removing the last file doesn't
 * fold the section away under someone's hands. Kept in [TaskModel], so it survives opening the
 * conversation and resizing the window.
 */
class TaskSections {
    private val chosen = mutableStateMapOf<TaskSection, Boolean>()

    fun isExpanded(
        section: TaskSection,
        empty: Boolean,
    ): Boolean = chosen[section] ?: !(section.foldedWhenEmpty && empty)

    fun toggle(
        section: TaskSection,
        empty: Boolean,
    ) {
        chosen[section] = !isExpanded(section, empty)
    }

    fun expand(section: TaskSection) {
        chosen[section] = true
    }

    /** Keeps a section open once it has content, unless it was closed by hand. */
    fun contentShown(section: TaskSection) {
        if (section !in chosen) chosen[section] = true
    }
}
