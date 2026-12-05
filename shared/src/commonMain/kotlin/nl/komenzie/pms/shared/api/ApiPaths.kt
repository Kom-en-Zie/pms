package nl.komenzie.pms.shared.api

import kotlin.uuid.Uuid

/**
 * HTTP paths shared by the backend (resource definitions) and the clients (API calls),
 * so a route can never drift between the two sides.
 *
 * REST paths are relative to [BASE] (the backend mounts every resource under it). [LIVE_SOCKET] is
 * a full path because WebSocket endpoints are not mounted below the REST root.
 *
 * The constants are the resource roots; the functions build the concrete paths clients call.
 * The full endpoint list is in docs/api.md.
 */
object ApiPaths {
    /** Prefix for every REST endpoint. Must match `quarkus.rest.path` in the backend. */
    const val BASE = "/api"

    const val AUTH = "/auth"

    /** GET: which login options the server offers (see `AuthOptionsDto`). */
    const val AUTH_OPTIONS = "$AUTH/options"

    /** POST: log in as the development user. Only exists when the server enables it. */
    const val AUTH_DEV_LOGIN = "$AUTH/dev-login"

    const val AUTH_PLANNING_CENTER = "$AUTH/planning-center"

    /** GET (browser navigation): start the Planning Center login. */
    const val AUTH_PLANNING_CENTER_LOGIN = "$AUTH_PLANNING_CENTER/login"

    /** POST: end the current session. */
    const val AUTH_LOGOUT = "$AUTH/logout"

    /** GET: the logged-in user. */
    const val ME = "/me"
    const val USERS = "/users"
    const val DIRECTORY = "/directory"
    const val SPACES = "/spaces"
    const val WORKFLOWS = "/workflows"
    const val PROPERTIES = "/properties"
    const val LISTS = "/lists"
    const val TASKS = "/tasks"
    const val COMMENTS = "/comments"
    const val ATTACHMENTS = "/attachments"
    const val VIEWS = "/views"
    const val LINKS = "/links"

    /** WebSocket for live updates (full path, see the class comment). */
    const val LIVE_SOCKET = "$BASE/live"

    // --- Me -----------------------------------------------------------------------------------
    const val MY_SETTINGS = "$ME/settings"
    const val MY_SESSIONS = "$ME/sessions"
    const val MY_NOTIFICATIONS = "$ME/notifications"

    /** GET: tasks assigned to you, in spaces you can see. */
    const val MY_TASKS = "$ME/tasks"

    fun mySetting(key: String) = "$MY_SETTINGS/$key"

    fun mySession(id: Uuid) = "$MY_SESSIONS/$id"

    fun myNotificationRead(id: Uuid) = "$MY_NOTIFICATIONS/$id/read"

    const val MY_NOTIFICATIONS_READ_ALL = "$MY_NOTIFICATIONS/read-all"

    // --- Users & directory --------------------------------------------------------------------
    fun user(id: Uuid) = "$USERS/$id"

    const val DIRECTORY_GROUPS = "$DIRECTORY/groups"

    fun directoryGroup(id: Uuid) = "$DIRECTORY_GROUPS/$id"

    fun directoryGroupMembers(id: Uuid) = "${directoryGroup(id)}/members"

    fun directoryGroupMember(
        id: Uuid,
        userId: Uuid,
    ) = "${directoryGroupMembers(id)}/$userId"

    // --- Spaces -------------------------------------------------------------------------------
    fun space(id: Uuid) = "$SPACES/$id"

    fun spaceMove(id: Uuid) = "${space(id)}/move"

    fun spaceSettings(id: Uuid) = "${space(id)}/settings"

    fun spaceSetting(
        id: Uuid,
        key: String,
    ) = "${spaceSettings(id)}/$key"

    fun spaceGrants(id: Uuid) = "${space(id)}/grants"

    fun spaceGrant(
        id: Uuid,
        grantId: Uuid,
    ) = "${spaceGrants(id)}/$grantId"

    fun spaceWorkflows(id: Uuid) = "${space(id)}/workflows"

    fun spaceProperties(id: Uuid) = "${space(id)}/properties"

    fun spaceLists(id: Uuid) = "${space(id)}/lists"

    fun spaceViews(id: Uuid) = "${space(id)}/views"

    fun spaceAttachments(id: Uuid) = "${space(id)}/attachments"

    fun spaceDeletedAttachments(id: Uuid) = "${spaceAttachments(id)}/deleted"

    fun spaceActivity(id: Uuid) = "${space(id)}/activity"

    // --- Workflows ----------------------------------------------------------------------------
    fun workflow(id: Uuid) = "$WORKFLOWS/$id"

    fun workflowStages(id: Uuid) = "${workflow(id)}/stages"

    fun workflowStage(
        id: Uuid,
        stageId: Uuid,
    ) = "${workflowStages(id)}/$stageId"

    fun workflowStageMove(
        id: Uuid,
        stageId: Uuid,
    ) = "${workflowStage(id, stageId)}/move"

    // --- Properties ---------------------------------------------------------------------------
    fun property(id: Uuid) = "$PROPERTIES/$id"

    fun propertyMove(id: Uuid) = "${property(id)}/move"

    fun propertyOptions(id: Uuid) = "${property(id)}/options"

    fun propertyOption(
        id: Uuid,
        optionId: Uuid,
    ) = "${propertyOptions(id)}/$optionId"

    fun propertyOptionMove(
        id: Uuid,
        optionId: Uuid,
    ) = "${propertyOption(id, optionId)}/move"

    // --- Lists (sections and projects) --------------------------------------------------------
    fun list(id: Uuid) = "$LISTS/$id"

    fun listMove(id: Uuid) = "${list(id)}/move"

    fun listWorkflow(id: Uuid) = "${list(id)}/workflow"

    fun listProperties(id: Uuid) = "${list(id)}/properties"

    fun listProperty(
        id: Uuid,
        propertyId: Uuid,
    ) = "${listProperties(id)}/$propertyId"

    fun listTasks(id: Uuid) = "${list(id)}/tasks"

    fun listViews(id: Uuid) = "${list(id)}/views"

    fun listLinks(id: Uuid) = "${list(id)}/links"

    fun listActivity(id: Uuid) = "${list(id)}/activity"

    // --- Tasks --------------------------------------------------------------------------------
    fun task(id: Uuid) = "$TASKS/$id"

    fun taskByNumber(number: Long) = "$TASKS/number/$number"

    fun taskMove(id: Uuid) = "${task(id)}/move"

    fun taskStage(id: Uuid) = "${task(id)}/stage"

    fun taskAssignee(
        id: Uuid,
        userId: Uuid,
    ) = "${task(id)}/assignees/$userId"

    fun taskWatcher(
        id: Uuid,
        userId: Uuid,
    ) = "${task(id)}/watchers/$userId"

    fun taskPropertyValue(
        id: Uuid,
        propertyId: Uuid,
    ) = "${task(id)}/properties/$propertyId"

    fun taskRelations(id: Uuid) = "${task(id)}/relations"

    fun taskRelation(
        id: Uuid,
        relationId: Uuid,
    ) = "${taskRelations(id)}/$relationId"

    fun taskComments(id: Uuid) = "${task(id)}/comments"

    /** GET, PUT: up to when the caller has read the comments (the unread dot). */
    fun taskCommentsRead(id: Uuid) = "${taskComments(id)}/read"

    /** GET: people who can be @-mentioned on this task (they can see it). */
    fun taskMentionable(id: Uuid) = "${task(id)}/mentionable"

    fun taskAttachments(id: Uuid) = "${task(id)}/attachments"

    fun taskAttachment(
        id: Uuid,
        attachmentId: Uuid,
    ) = "${taskAttachments(id)}/$attachmentId"

    fun taskLinks(id: Uuid) = "${task(id)}/links"

    fun taskActivity(id: Uuid) = "${task(id)}/activity"

    // --- Comments, attachments, views, links --------------------------------------------------
    fun comment(id: Uuid) = "$COMMENTS/$id"

    fun attachment(id: Uuid) = "$ATTACHMENTS/$id"

    fun attachmentContent(id: Uuid) = "${attachment(id)}/content"

    fun attachmentRestore(id: Uuid) = "${attachment(id)}/restore"

    /** DELETE: remove a file for good, right away (no restore). */
    fun attachmentPermanently(id: Uuid) = "${attachment(id)}?permanent=true"

    fun view(id: Uuid) = "$VIEWS/$id"

    fun link(id: Uuid) = "$LINKS/$id"
}
