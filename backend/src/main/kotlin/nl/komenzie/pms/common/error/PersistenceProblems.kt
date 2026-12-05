package nl.komenzie.pms.common.error

import jakarta.persistence.OptimisticLockException
import jakarta.persistence.PersistenceException
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import jakarta.ws.rs.ext.ExceptionMapper
import jakarta.ws.rs.ext.Provider
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.api.ProblemDetails
import org.hibernate.StaleStateException
import org.jboss.logging.Logger
import java.sql.SQLException

class ConflictProblem(
    code: String,
    detail: String? = null,
) : ProblemException(Response.Status.CONFLICT, code, detail)

/** Fails with 409 when the client's copy is older than the stored record. */
fun checkVersion(
    current: Long,
    expected: Long?,
) {
    if (expected != null && expected != current) {
        throw ConflictProblem("conflict.stale", "Someone else changed this in the meantime. Reload and try again.")
    }
}

/**
 * Turns database rule violations into problem details: lost updates and constraint violations
 * become 409 with a stable code, so clients can explain them. Services flush before returning,
 * so these surface here rather than at commit.
 */
@Provider
class PersistenceExceptionMapper : ExceptionMapper<PersistenceException> {
    private val log = Logger.getLogger(PersistenceExceptionMapper::class.java)

    override fun toResponse(exception: PersistenceException): Response {
        val chain = generateSequence(exception as Throwable) { it.cause }.toList()
        val sql = chain.filterIsInstance<SQLException>().firstOrNull()
        val (status, code) =
            when {
                chain.any { it is OptimisticLockException || it is StaleStateException } -> {
                    Response.Status.CONFLICT to "conflict.stale"
                }

                sql?.sqlState == "23505" -> {
                    Response.Status.CONFLICT to "conflict.duplicate"
                }

                sql?.sqlState == "23503" -> {
                    Response.Status.CONFLICT to "conflict.in_use"
                }

                sql?.sqlState == "23514" -> {
                    Response.Status.CONFLICT to "conflict.rule"
                }

                else -> {
                    log.error("Unexpected persistence error", exception)
                    Response.Status.INTERNAL_SERVER_ERROR to "internal_error"
                }
            }
        val body =
            ProblemDetails(
                title = status.reasonPhrase,
                status = status.statusCode,
                // The database message names the constraint; useful, and contains no data values.
                detail = if (status == Response.Status.CONFLICT) sql?.message?.lineSequence()?.firstOrNull() else null,
                code = code,
            )
        return Response
            .status(status)
            .type(MediaType.valueOf(PROBLEM_JSON))
            .entity(PmsJson.encodeToString(ProblemDetails.serializer(), body))
            .build()
    }
}
