package nl.komenzie.pms.shared.notification

/** The kinds of notification PMS sends, with the keys of their `data`. */
object NotificationTypes {
    /** You were assigned to a task. data: `title` */
    const val TASK_ASSIGNED = "task.assigned"

    /** A task you watch moved to another stage. data: `title`, `fromStageId`, `toStageId`, `stageName`, `category` */
    const val TASK_STAGE_CHANGED = "task.stage_changed"

    /** Someone commented on a task you watch. data: `title`, `commentId` */
    const val COMMENT_ADDED = "comment.added"

    /** Someone mentioned you in a comment. data: `title`, `commentId` */
    const val COMMENT_MENTIONED = "comment.mentioned"

    val all = listOf(TASK_ASSIGNED, TASK_STAGE_CHANGED, COMMENT_ADDED, COMMENT_MENTIONED)
}

/** Personal settings (`PUT /me/settings/{key}`) that affect notifications. */
object NotificationSettings {
    /** JSON array of notification types the user doesn't want, e.g. `["task.stage_changed"]`. */
    const val MUTED_TYPES = "notifications.muted_types"
}
