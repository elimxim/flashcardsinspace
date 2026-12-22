package com.github.elimxim.flashcardsinspace.web.exception

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnore
import com.github.elimxim.flashcardsinspace.util.getHttpStatus
import com.github.elimxim.flashcardsinspace.util.printApplicationStackTrace
import com.github.elimxim.flashcardsinspace.util.withLoggingContext
import org.slf4j.LoggerFactory
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.context.request.WebRequest
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.servlet.resource.NoResourceFoundException
import java.time.LocalDateTime

private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

@ControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNoResourceFoundException(e: NoResourceFoundException, request: WebRequest): ResponseEntity<Any> =
        withLoggingContext {
            log.debug("Resource not found for request {}: {}", request.getDescription(false), e.message)
            ResponseEntity.notFound().build()
        }

    @ExceptionHandler(Exception::class)
    fun handleUnexpectedException(e: Exception, request: WebRequest): ResponseEntity<ErrorResponseBody> =
        withLoggingContext {
            log.error("UNEXPECTED exception occurred: ${e.message}", e)
            e.printStackTrace(System.err)
            val body = buildErrorBody(
                status = HttpStatus.INTERNAL_SERVER_ERROR,
                exception = HttpInternalServerErrorException(ApiErrorCode.UNE500, "Unexpected error occurred", e)
            )

            ResponseEntity(body, body.httpStatus)
        }

    // Thrown by Spring during multipart parsing when an upload exceeds spring.servlet.multipart.max-file-size
    @ExceptionHandler(MaxUploadSizeExceededException::class)
    fun handleMaxUploadSizeExceeded(e: MaxUploadSizeExceededException, request: WebRequest): ResponseEntity<ErrorResponseBody> =
        withLoggingContext {
            log.info("Upload exceeded the multipart size limit: ${e.message}")
            val body = buildErrorBody(
                status = HttpStatus.CONTENT_TOO_LARGE,
                exception = HttpPayloadTooLargeException(ApiErrorCode.FPI413, "Upload exceeds the maximum allowed size"),
            )

            ResponseEntity(body, body.httpStatus)
        }

    @ExceptionHandler(OptimisticLockingFailureException::class)
    fun handleConcurrentModification(e: OptimisticLockingFailureException, request: WebRequest): ResponseEntity<ErrorResponseBody> =
        withLoggingContext {
            log.info("Concurrent modification: ${e.message}")
            val body = buildErrorBody(
                status = HttpStatus.CONFLICT,
                exception = HttpConflictException(ApiErrorCode.CMD409, "The data was changed by another request"),
            )

            ResponseEntity(body, body.httpStatus)
        }

    @ExceptionHandler(HttpException::class)
    fun handleHttpException(e: HttpException, request: WebRequest): ResponseEntity<ErrorResponseBody> =
        withLoggingContext {
            val httpStatus = getHttpStatus(e)
            log.info("${httpStatus.name} exception occurred: ${e.message}", e.cause)
            e.printStackTrace(System.err)
            val body = buildErrorBody(
                status = httpStatus,
                exception = e,
            )

            ResponseEntity(body, httpStatus)
        }

}

private fun buildErrorBody(
    status: HttpStatus,
    exception: HttpException,
): ErrorResponseBody {
    return ErrorResponseBody(
        timestamp = LocalDateTime.now(),
        httpStatus = status,
        statusCode = status.value(),
        statusError = status.reasonPhrase,
        errorCode = exception.apiErrorCode.name,
    )
}

data class ErrorResponseBody(
    @field:JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    val timestamp: LocalDateTime,
    @field:JsonIgnore
    val httpStatus: HttpStatus,
    val statusCode: Int,
    val statusError: String,
    val errorCode: String,
)
