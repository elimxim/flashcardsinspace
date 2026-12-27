package com.github.elimxim.flashcardsinspace.shared.validation

import jakarta.validation.Constraint
import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import jakarta.validation.Payload
import org.hibernate.validator.constraintvalidation.HibernateConstraintValidatorContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.zone.ZoneRulesException
import kotlin.reflect.KClass

const val NUMBER_PATTERN = "^\\d{1,18}$"

@Target(
    AnnotationTarget.FIELD,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.VALUE_PARAMETER
)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [LocalDateFormatValidator::class])
annotation class IsoLocalDate(
    val message: String = "{jakarta.validation.constraints.localDate.invalid.message}",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class LocalDateFormatValidator : ConstraintValidator<IsoLocalDate, String> {
    override fun isValid(value: String?, context: ConstraintValidatorContext?): Boolean {
        if (value == null) return true
        try {
            LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE)
            return true
        } catch (_: DateTimeParseException) {
            return false
        }
    }
}

@Target(
    AnnotationTarget.FIELD,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.VALUE_PARAMETER
)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [ZonedDateTimeFormatValidator::class])
annotation class IsoZonedDateTime(
    val message: String = "{jakarta.validation.constraints.zonedDateTime.invalid.message}",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class ZonedDateTimeFormatValidator : ConstraintValidator<IsoZonedDateTime, String> {
    override fun isValid(value: String?, context: ConstraintValidatorContext?): Boolean {
        if (value == null) return true
        try {
            ZonedDateTime.parse(value, DateTimeFormatter.ISO_ZONED_DATE_TIME)
            return true
        } catch (_: DateTimeParseException) {
            return false
        }
    }
}

@Target(
    AnnotationTarget.FIELD,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.VALUE_PARAMETER
)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [TimezoneValidator::class])
annotation class ValidTimezone(
    val message: String = "{jakarta.validation.constraints.timezone.invalid.message}",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class TimezoneValidator : ConstraintValidator<ValidTimezone, String> {
    override fun isValid(value: String?, context: ConstraintValidatorContext?): Boolean {
        if (value.isNullOrBlank()) return true
        try {
            ZoneId.of(value)
            return true
        } catch (_: ZoneRulesException) {
            return false
        } catch (_: Exception) {
            // Catch all exceptions including DateTimeException, IllegalArgumentException, etc.
            return false
        }
    }
}

@Target(
    AnnotationTarget.TYPE,
    AnnotationTarget.FIELD,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.VALUE_PARAMETER
)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [ScheduleTimeValidator::class])
annotation class ValidScheduleTime(
    val message: String = "{jakarta.validation.constraints.scheduleTime.invalid.message}",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

class ScheduleTimeValidator : ConstraintValidator<ValidScheduleTime, String> {
    private val timePattern = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")

    override fun isValid(value: String?, context: ConstraintValidatorContext?): Boolean {
        return value == null || timePattern.matches(value)
    }
}

@Target(
    AnnotationTarget.FIELD,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.VALUE_PARAMETER,
    AnnotationTarget.TYPE,
)
@Retention(AnnotationRetention.RUNTIME)
@Constraint(validatedBy = [EnumValidator::class])
annotation class ValidEnum(
    val value: KClass<out Enum<*>>,
    val exclude: Array<KClass<out EnumExclusion>> = [],
    val message: String = "{jakarta.validation.constraints.enum.invalid.message}",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = [],
)

abstract class EnumExclusion(vararg val values: Enum<*>)

class EnumValidator : ConstraintValidator<ValidEnum, String> {
    private lateinit var names: Set<String>

    override fun initialize(annotation: ValidEnum) {
        val constants = annotation.value.java.enumConstants.toSet()
        val excluded = annotation.exclude.flatMap {
            requireNotNull(it.objectInstance) { "${it.simpleName} must be an object" }.values.toList()
        }.toSet()
        require(constants.containsAll(excluded)) { "$excluded are not all values of ${annotation.value.simpleName}" }
        names = (constants - excluded).map { it.name }.toSet()
    }

    override fun isValid(value: String?, context: ConstraintValidatorContext?): Boolean {
        if (value == null || value in names) return true
        context?.unwrap(HibernateConstraintValidatorContext::class.java)
            ?.addMessageParameter("rejected", value)
            ?.addMessageParameter("allowed", names.joinToString())
        return false
    }
}
