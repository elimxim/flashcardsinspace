package com.github.elimxim.flashcardsinspace.service.validation

import com.github.elimxim.flashcardsinspace.security.escapeJava
import com.github.elimxim.flashcardsinspace.web.dto.ValidatableRequest
import com.github.elimxim.flashcardsinspace.web.exception.HttpInvalidRequestFieldsException
import jakarta.validation.ConstraintViolation
import jakarta.validation.Validator
import org.springframework.stereotype.Service

@Service
class RequestValidator(private val validator: Validator) {
    fun <V : Any> validate(request: ValidatableRequest<V>): V {
        val violations = validator.validate(request)
            .map { it.toViolation() }
            .toSet()
            .sortedBy { it.field }

        if (violations.isNotEmpty()) {
            throw HttpInvalidRequestFieldsException(
                fields(violations),
                "Request ${request::class.simpleName} is invalid, violations: $violations",
            )
        }

        return request.toValidRequest()
    }
}

private data class Violation(
    val field: String?,
    val message: String?,
    val invalidValue: String?,
)

private fun <T> ConstraintViolation<T>.toViolation(): Violation {
    return Violation(
        field = propertyPath.last().name,
        message = message,
        invalidValue = invalidValue?.toString()?.escapeJava(),
    )
}

private fun fields(violations: List<Violation>) = violations
    .filter { !it.field.isNullOrBlank() }
    .map { it.field.toString() }
    .distinct()
