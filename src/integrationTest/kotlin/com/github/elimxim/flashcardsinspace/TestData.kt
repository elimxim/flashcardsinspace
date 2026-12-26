package com.github.elimxim.flashcardsinspace

import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.repository.LanguageRepository
import com.github.elimxim.flashcardsinspace.entity.repository.UserRepository
import com.github.elimxim.flashcardsinspace.service.FlashcardService
import com.github.elimxim.flashcardsinspace.service.FlashcardSetService
import com.github.elimxim.flashcardsinspace.service.ReviewSessionService
import com.github.elimxim.flashcardsinspace.service.task.UserTaskService
import com.github.elimxim.flashcardsinspace.web.dto.*
import org.springframework.boot.test.context.TestComponent
import org.springframework.jdbc.core.JdbcTemplate
import java.time.ZonedDateTime
import java.util.UUID

@TestComponent
class TestData(
    private val userRepository: UserRepository,
    private val languageRepository: LanguageRepository,
    private val flashcardSetService: FlashcardSetService,
    private val flashcardService: FlashcardService,
    private val reviewSessionService: ReviewSessionService,
    private val userTaskService: UserTaskService,
    private val jdbcTemplate: JdbcTemplate,
) {
    fun user(timezone: String = "UTC"): User = userRepository.save(
        User(
            email = "${UUID.randomUUID()}@test.com",
            emailVerified = true,
            name = "Stacy",
            secret = "secret",
            roles = "ASTRONAUT",
            registeredAt = ZonedDateTime.now(),
            timezone = timezone,
            language = languageRepository.findAll().first(),
        )
    )

    fun flashcardSet(user: User): Long =
        flashcardSetService.create(user, FlashcardSetCreationRequest("Planets", user.language.id.toString())).id

    fun flashcards(user: User, setId: Long, count: Int): List<Long> {
        val requests = (1..count).map { FlashcardCreationRequest("front $it", "back $it", "WR", "2026-12-01") }
        return flashcardService.addBulk(user, setId, FlashcardBulkCreationRequest(requests)).flashcards.map { it.id }
    }

    fun launch(user: User, setId: Long, ids: List<Long>) {
        flashcardService.launch(user, setId, FlashcardLaunchRequest(ids.map { FlashcardId(it.toString()) }))
    }

    fun reviewSession(
        user: User,
        setId: Long,
        type: String = "LIGHTSPEED",
        metadata: ReviewSessionMetadataRequest? = null,
    ): Long = reviewSessionService.createReviewSession(
        user, setId, ReviewSessionCreateRequest(type, lastChronodayId(setId).toString(), metadata)
    ).id

    fun launchTask(user: User, setId: Long, count: Int = 2): Long =
        userTaskService.create(user, setId, launchTaskRequest(count)).id

    fun launchTaskRequest(count: Int = 2) = UserTaskRequest(
        type = "FLASHCARDS_LAUNCH",
        schedule = UserTaskRequest.Schedule(
            listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
                .map { UserTaskRequest.Day(it, listOf("12:00")) }
        ),
        settings = UserTaskRequest.FlashcardsLaunchSettings(
            count = count.toString(),
            order = UserTaskRequest.FlashcardsLaunchOrder("CREATED", "ASC"),
        ),
    )

    fun lastChronodayId(setId: Long): Long =
        number("SELECT id FROM chronoday WHERE flashcard_set_id = ? ORDER BY chronodate DESC, id DESC LIMIT 1", setId)

    fun moveToPast(setId: Long, days: Int) {
        jdbcTemplate.update("UPDATE chronoday SET chronodate = chronodate - ? WHERE flashcard_set_id = ?", days, setId)
    }

    fun number(sql: String, vararg args: Any): Long =
        checkNotNull(jdbcTemplate.queryForObject(sql, Long::class.java, *args))

    fun text(sql: String, vararg args: Any): String? =
        jdbcTemplate.queryForObject(sql, String::class.java, *args)
}
