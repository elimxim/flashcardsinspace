package com.github.elimxim.flashcardsinspace

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardBulkCreationRequest
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardCreationRequest
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardId
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardLaunchRequest
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardService
import com.github.elimxim.flashcardsinspace.flashcards.audio.FlashcardAudioService
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronoService
import com.github.elimxim.flashcardsinspace.flashcards.picture.FlashcardPictureService
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetCreationRequest
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetService
import com.github.elimxim.flashcardsinspace.language.LanguageRepository
import com.github.elimxim.flashcardsinspace.review.ReviewSessionCreateRequest
import com.github.elimxim.flashcardsinspace.review.ReviewSessionMetadataRequest
import com.github.elimxim.flashcardsinspace.review.ReviewSessionService
import com.github.elimxim.flashcardsinspace.tasks.FlashcardsLaunchOrderRequest
import com.github.elimxim.flashcardsinspace.tasks.FlashcardsLaunchSettingsRequest
import com.github.elimxim.flashcardsinspace.tasks.UserTaskCreateRequest
import com.github.elimxim.flashcardsinspace.tasks.UserTaskScheduleDayRequest
import com.github.elimxim.flashcardsinspace.tasks.UserTaskScheduleRequest
import com.github.elimxim.flashcardsinspace.tasks.UserTaskService
import com.github.elimxim.flashcardsinspace.tasks.UserTaskUpdateRequest
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.UserRepository
import org.springframework.boot.test.context.TestComponent
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockMultipartFile
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.time.ZonedDateTime
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import javax.imageio.ImageIO

/** Starts all actions at the same moment and returns their results */
fun <T> simultaneously(times: Int, action: () -> T): List<T> {
    val start = CountDownLatch(1)
    return Executors.newFixedThreadPool(times).use { executor ->
        val results = List(times) {
            executor.submit<T> {
                start.await()
                action()
            }
        }
        start.countDown()
        results.map { it.get() }
    }
}

@TestComponent
class TestData(
    private val userRepository: UserRepository,
    private val languageRepository: LanguageRepository,
    private val flashcardSetService: FlashcardSetService,
    private val flashcardService: FlashcardService,
    private val flashcardAudioService: FlashcardAudioService,
    private val flashcardPictureService: FlashcardPictureService,
    private val chronoService: ChronoService,
    private val reviewSessionService: ReviewSessionService,
    private val userTaskService: UserTaskService,
    private val jdbcTemplate: JdbcTemplate,
) {
    fun user(timezone: String = "UTC", roles: String = "ASTRONAUT"): User = userRepository.save(
        User(
            email = "${UUID.randomUUID()}@test.com",
            emailVerified = true,
            name = "Stacy",
            secret = "secret",
            roles = roles,
            registeredAt = ZonedDateTime.now(),
            timezone = timezone,
            language = languageRepository.findAll().first(),
        )
    )

    fun flashcardSet(user: User): Long =
        flashcardSetService.create(user, FlashcardSetCreationRequest("Planets", user.language.id.toString())).id

    fun flashcards(setId: Long, count: Int): List<Long> {
        val requests = (1..count).map { FlashcardCreationRequest("front $it", "back $it", "WR", "2026-12-01") }
        return flashcardService.addBulk(setId, FlashcardBulkCreationRequest(requests)).flashcards.map { it.id }
    }

    fun audio(setId: Long, flashcardId: Long): Long {
        val file = MockMultipartFile("file", "audio.webm", "audio/webm", byteArrayOf(1, 2, 3))
        return flashcardAudioService.saveOrUpdateAudio(setId, flashcardId, "FRONT", file).id
    }

    /** Its thumbnail is made too */
    fun picture(setId: Long, flashcardId: Long): Long {
        val file = MockMultipartFile("file", "picture.webp", "image/webp", webp())
        return flashcardPictureService.saveOrUpdatePicture(setId, flashcardId, "FRONT", file).id
    }

    fun webp(width: Int = 8, height: Int = 6): ByteArray {
        val bytes = ByteArrayOutputStream()
        check(ImageIO.write(BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "webp", bytes)) { "No WebP writer" }
        return bytes.toByteArray()
    }

    fun launch(setId: Long, ids: List<Long>) {
        flashcardService.launch(setId, FlashcardLaunchRequest(ids.map { FlashcardId(it.toString()) }))
    }

    fun reviewSession(
        setId: Long,
        type: String = "LIGHTSPEED",
        metadata: ReviewSessionMetadataRequest? = null,
    ): Long = reviewSessionService.createReviewSession(
        setId, ReviewSessionCreateRequest(type, lastChronodayId(setId).toString(), metadata)
    ).id

    fun launchTask(setId: Long, count: Int = 2): Long =
        userTaskService.create(setId, launchTaskCreateRequest(count)).id

    fun launchTaskCreateRequest(count: Int = 2, time: String = "12:00") = UserTaskCreateRequest(
        type = "FLASHCARDS_LAUNCH",
        schedule = UserTaskScheduleRequest(
            listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
                .map { UserTaskScheduleDayRequest(it, listOf(time)) }
        ),
        settings = FlashcardsLaunchSettingsRequest(
            count = count.toString(),
            order = FlashcardsLaunchOrderRequest("CREATED", "ASC"),
        ),
    )

    fun launchTaskUpdateRequest(count: Int = 2, time: String = "12:00") =
        launchTaskCreateRequest(count, time).let { UserTaskUpdateRequest(type = it.type, schedule = it.schedule, settings = it.settings) }

    /** The task engine is off in the tests, so nothing else adds runs */
    fun taskRun(taskId: Long) {
        jdbcTemplate.update(
            """
            INSERT INTO user_task_run (status, attempt, scheduled_at, started_at, finished_at, user_task_id)
            VALUES ('SUCCEEDED', 1, now(), now(), now(), ?)
            """,
            taskId,
        )
    }

    fun lastChronodayId(setId: Long): Long =
        number("SELECT id FROM chronoday WHERE flashcard_set_id = ? ORDER BY chronodate DESC, id DESC LIMIT 1", setId)

    fun moveToPast(setId: Long, days: Int) {
        jdbcTemplate.update("UPDATE chronoday SET chronodate = chronodate - ? WHERE flashcard_set_id = ?", days, setId)
    }

    /** The day streak appears with the first day after INITIAL, so the set must be launched */
    fun dayStreak(user: User, setId: Long) {
        moveToPast(setId, days = 1)
        chronoService.sync(user, setId)
    }

    @Suppress("SqlSourceToSinkFlow")
    fun number(sql: String, vararg args: Any): Long =
        checkNotNull(jdbcTemplate.queryForObject(sql, Long::class.java, *args))

    @Suppress("SqlSourceToSinkFlow")
    fun text(sql: String, vararg args: Any): String? =
        jdbcTemplate.queryForObject(sql, String::class.java, *args)
}
