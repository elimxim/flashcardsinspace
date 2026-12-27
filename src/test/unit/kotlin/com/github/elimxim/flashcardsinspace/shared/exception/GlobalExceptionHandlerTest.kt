package com.github.elimxim.flashcardsinspace.shared.exception

import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.context.request.WebRequest
import org.springframework.web.multipart.MaxUploadSizeExceededException
import org.springframework.web.servlet.resource.NoResourceFoundException

class GlobalExceptionHandlerTest {
    private val handler = GlobalExceptionHandler()
    private val request: WebRequest = mockk(relaxed = true)

    @Test
    fun `should return the status and the code of the exception`() {
        val response = handler.handleHttpException(HttpNotFoundException(ApiErrorCode.FSE404, "No set"), request)

        assertError(response, HttpStatus.NOT_FOUND, ApiErrorCode.FSE404)
        assertThat(response.body?.statusError).isEqualTo("Not Found")
    }

    @Test
    fun `should return 409 when the data was changed by another request`() {
        val response = handler.handleConcurrentModification(OptimisticLockingFailureException("Changed"), request)

        assertError(response, HttpStatus.CONFLICT, ApiErrorCode.CMD409)
    }

    @Test
    fun `should return 413 when an upload is too large`() {
        val response = handler.handleMaxUploadSizeExceeded(MaxUploadSizeExceededException(1), request)

        assertError(response, HttpStatus.CONTENT_TOO_LARGE, ApiErrorCode.FPI413)
    }

    @Test
    fun `should return 404 without a body when nothing is found at the path`() {
        val response = handler.handleNoResourceFoundException(NoResourceFoundException(HttpMethod.GET, "/x", "x"), request)

        assertThat(response.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(response.body).isNull()
    }

    @Test
    fun `should return 500 for any other exception`() {
        val response = handler.handleUnexpectedException(IllegalStateException("Secret detail"), request)

        assertError(response, HttpStatus.INTERNAL_SERVER_ERROR, ApiErrorCode.UNE500)
        assertThat(response.body.toString()).doesNotContain("Secret detail")
    }

    private fun assertError(response: ResponseEntity<ErrorResponseBody>, status: HttpStatus, code: ApiErrorCode) {
        assertThat(response.statusCode).isEqualTo(status)
        assertThat(response.body?.statusCode).isEqualTo(status.value())
        assertThat(response.body?.errorCode).isEqualTo(code.name)
    }
}
