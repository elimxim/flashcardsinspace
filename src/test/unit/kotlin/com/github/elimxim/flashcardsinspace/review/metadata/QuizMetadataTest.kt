package com.github.elimxim.flashcardsinspace.review.metadata

import com.github.elimxim.flashcardsinspace.review.QuizMetadata
import com.github.elimxim.flashcardsinspace.review.ReviewSession
import com.github.elimxim.flashcardsinspace.review.ReviewSessionMetadata
import com.github.elimxim.flashcardsinspace.review.ReviewSessionType
import com.github.elimxim.flashcardsinspace.review.SelectedMetadata
import com.github.elimxim.flashcardsinspace.review.ValidQuizMetadata
import com.github.elimxim.flashcardsinspace.review.ValidReviewSessionCreateRequest
import com.github.elimxim.flashcardsinspace.review.ValidReviewSessionMetadata
import com.github.elimxim.flashcardsinspace.review.ValidSelectedMetadata
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.ZonedDateTime

class QuizMetadataTest {
    @Test
    fun `should start the first round with the requested flashcards and no results`() {
        val session = session(metadata = null)

        addQuizMetadata(
            session,
            createRequest(
                ValidQuizMetadata(
                    stages = setOf("S1", "S2"),
                    currRoundFlashcardIds = setOf(1, 2),
                    nextRoundFlashcardIds = setOf(3),
                    overallCorrectCount = 5,
                    overallIncorrectCount = 6,
                    elapsedTotalTime = 7,
                )
            ),
        )

        assertThat(session.metadata).isEqualTo(quiz(round = 1, current = setOf(1, 2)))
    }

    @Test
    fun `should start the next round with the flashcards left from the parent and its results`() {
        val parent = session(quiz(round = 2, current = setOf(1, 2, 3), next = setOf(2, 3), correct = 4, incorrect = 5, time = 6))
        val session = session(metadata = null)

        addQuizMetadata(session, createRequest(ValidQuizMetadata(currRoundFlashcardIds = setOf(9))), parent)

        assertThat(session.metadata)
            .isEqualTo(quiz(round = 3, current = setOf(2, 3), correct = 4, incorrect = 5, time = 6))
    }

    @Test
    fun `should add flashcards to the next round and replace the results`() {
        val session = session(quiz(next = setOf(1), correct = 1, incorrect = 1, time = 100))

        val changed = updateQuizMetadata(
            session,
            ValidQuizMetadata(
                nextRoundFlashcardIds = setOf(2),
                overallCorrectCount = 3,
                overallIncorrectCount = 2,
                elapsedTotalTime = 300,
            ),
        )

        assertThat(changed).isTrue()
        assertThat(session.metadata).isEqualTo(quiz(next = setOf(1, 2), correct = 3, incorrect = 2, time = 300))
    }

    @Test
    fun `should keep the results when an update has none or zeros`() {
        val before = quiz(next = setOf(1), correct = 3, incorrect = 2, time = 300)
        val session = session(before.copy())

        assertThat(updateQuizMetadata(session, null)).isFalse()
        assertThat(updateQuizMetadata(session, ValidQuizMetadata(nextRoundFlashcardIds = setOf(1)))).isFalse()
        assertThat(updateQuizMetadata(session, ValidQuizMetadata(setOf(), setOf(), setOf(), 0, 0, 0))).isFalse()

        assertThat(session.metadata).isEqualTo(before)
    }

    @Test
    fun `should refuse metadata that is not of a quiz`() {
        assertRefused(ApiErrorCode.SMM400) { addQuizMetadata(session(null), createRequest(ValidSelectedMetadata())) }
        assertRefused(ApiErrorCode.SMM400) {
            addQuizMetadata(session(null), createRequest(null), parentSession = session(SelectedMetadata()))
        }
        assertRefused(ApiErrorCode.SMM400) { updateQuizMetadata(session(quiz()), ValidSelectedMetadata()) }
        assertRefused(ApiErrorCode.NQM400) { updateQuizMetadata(session(SelectedMetadata()), ValidQuizMetadata()) }
        assertRefused(ApiErrorCode.SNM400) { updateQuizMetadata(session(null), ValidQuizMetadata()) }
    }

    private fun assertRefused(code: ApiErrorCode, action: () -> Unit) {
        assertThat(assertThrows<HttpBadRequestException> { action() }.apiErrorCode).isEqualTo(code)
    }

    private fun quiz(
        round: Int = 1,
        current: Set<Long> = emptySet(),
        next: Set<Long> = emptySet(),
        correct: Int = 0,
        incorrect: Int = 0,
        time: Long = 0,
    ) = QuizMetadata(
        stages = mutableSetOf("S1", "S2"),
        round = round,
        nextRoundFlashcardIds = next.toMutableSet(),
        currRoundFlashcardIds = current.toMutableSet(),
        overallCorrectCount = correct,
        overallIncorrectCount = incorrect,
        elapsedTotalTime = time,
    )

    private fun session(metadata: ReviewSessionMetadata?) = ReviewSession(
        type = ReviewSessionType.QUIZ,
        startedAt = ZonedDateTime.now(),
        metadata = metadata,
        flashcardSet = mockk(),
        reviewDay = mockk(),
    )

    private fun createRequest(metadata: ValidReviewSessionMetadata?) =
        ValidReviewSessionCreateRequest(ReviewSessionType.QUIZ, chronodayId = 1, metadata = metadata)
}
