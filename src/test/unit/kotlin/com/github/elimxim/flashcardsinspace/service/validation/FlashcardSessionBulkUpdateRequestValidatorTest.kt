package com.github.elimxim.flashcardsinspace.service.validation

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardReviewUpdateRequest
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardStage
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardSessionBulkUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ReviewSessionUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.time.LocalDate

@SpringBootTest
class FlashcardSessionBulkUpdateRequestValidatorTest {
    @Autowired
    private lateinit var validator: RequestValidator

    @Test
    fun `should pass validation if request is valid`() {
        val request = request(item("1", "2025-01-01", "S1"), item("2", "2025-01-02", "S2"))

        val validRequest = validator.validate(request, FlashcardSessionBulkUpdateRequest::toValid)

        assertThat(validRequest.items.map { it.id }).containsExactly(1L, 2L)
        assertThat(validRequest.items.map { it.reviewRequest.toStage })
            .containsExactly(FlashcardStage.S1, FlashcardStage.S2)
        assertThat(validRequest.items.map { it.reviewRequest.reviewDate })
            .containsExactly(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 2))
        assertThat(validRequest.sessionRequest.elapsedTime).isEqualTo(42)
    }

    @Test
    fun `should require the items and the session request`() {
        assertThat(invalidFields(FlashcardSessionBulkUpdateRequest())).containsOnly("items", "sessionRequest")
        assertThat(invalidFields(request())).containsOnly("items")
    }

    @Test
    fun `should require an id and a review request in an item`() {
        assertThat(invalidFields(request(FlashcardSessionBulkUpdateRequest.Item()))).containsOnly("id", "reviewRequest")
    }

    @Test
    fun `should require a review date and both stages`() {
        assertThat(invalidFields(request(item("1", null, null)))).containsOnly("reviewDate", "fromStage", "toStage")
        assertThat(invalidFields(request(item("1", "01.01.2025", "S9")))).containsOnly("reviewDate", "fromStage", "toStage")
    }

    private fun invalidFields(request: FlashcardSessionBulkUpdateRequest) =
        assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, FlashcardSessionBulkUpdateRequest::toValid)
        }.fields

    private fun request(vararg items: FlashcardSessionBulkUpdateRequest.Item) = FlashcardSessionBulkUpdateRequest(
        items = items.toList(),
        sessionRequest = ReviewSessionUpdateRequest(elapsedTime = "42"),
    )

    private fun item(id: String, reviewDate: String?, toStage: String?) = FlashcardSessionBulkUpdateRequest.Item(
        id = id,
        reviewRequest = FlashcardReviewUpdateRequest(reviewDate = reviewDate, fromStage = toStage, toStage = toStage),
    )
}
