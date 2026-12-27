package com.github.elimxim.flashcardsinspace.shared.validation

import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.security.escapeJava
import jakarta.validation.ConstraintViolation
import jakarta.validation.ElementKind
import jakarta.validation.Validator
import org.springframework.stereotype.Service

@Service
class RequestValidator(private val validator: Validator) {
    /** Checks the request's constraints, then converts it with [toValid], which may rely on them */
    fun <R : Any, V : Any> validate(request: R, toValid: (R) -> V): V {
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

        return toValid(request)
    }
}

private data class Violation(
    val field: String?,
    val message: String?,
    val invalidValue: String?,
)

private fun <T> ConstraintViolation<T>.toViolation(): Violation {
    return Violation(
        // a constraint on a list element, like List<@ValidScheduleTime String>, names the list
        field = propertyPath.lastOrNull { it.kind != ElementKind.CONTAINER_ELEMENT }?.name,
        message = message,
        invalidValue = invalidValue?.toString()?.escapeJava(),
    )
}

private fun fields(violations: List<Violation>) = violations
    .filter { !it.field.isNullOrBlank() }
    .map { it.field.toString() }
    .distinct()
