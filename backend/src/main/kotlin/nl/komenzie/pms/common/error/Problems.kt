package nl.komenzie.pms.common.error

import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import jakarta.ws.rs.ext.ExceptionMapper
import jakarta.ws.rs.ext.Provider
import nl.komenzie.pms.shared.api.PmsJson
import nl.komenzie.pms.shared.api.ProblemDetails
import nl.komenzie.pms.shared.validation.ValidationError

const val PROBLEM_JSON = "application/problem+json"

/** Throw from anywhere in request handling to answer with RFC 9457 problem details. */
open class ProblemException(
    val status: Response.Status,
    val code: String,
    detail: String? = null,
    val errors: List<ValidationError> = emptyList(),
) : RuntimeException(detail ?: code)

class NotFoundProblem(
    code: String,
    detail: String? = null,
) : ProblemException(Response.Status.NOT_FOUND, code, detail)

class ForbiddenProblem(
    code: String = "forbidden",
    detail: String? = null,
) : ProblemException(Response.Status.FORBIDDEN, code, detail)

class ValidationProblem(
    errors: List<ValidationError>,
) : ProblemException(Response.Status.BAD_REQUEST, "validation_failed", "The request contains invalid values", errors)

/** Fails with a [ValidationProblem] if the shared validation rules found errors. */
fun List<ValidationError>.throwIfAny() {
    if (isNotEmpty()) throw ValidationProblem(this)
}

@Provider
class ProblemExceptionMapper : ExceptionMapper<ProblemException> {
    override fun toResponse(exception: ProblemException): Response {
        val body =
            ProblemDetails(
                title = exception.status.reasonPhrase,
                status = exception.status.statusCode,
                detail = exception.message,
                code = exception.code,
                errors = exception.errors,
            )
        // Serialised here because the problem+json media type is not handled by the JSON provider.
        return Response
            .status(exception.status)
            .type(MediaType.valueOf(PROBLEM_JSON))
            .entity(PmsJson.encodeToString(ProblemDetails.serializer(), body))
            .build()
    }
}
