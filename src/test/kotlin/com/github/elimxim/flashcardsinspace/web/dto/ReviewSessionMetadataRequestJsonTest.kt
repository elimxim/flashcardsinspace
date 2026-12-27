package com.github.elimxim.flashcardsinspace.web.dto

import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import tools.jackson.databind.json.JsonMapper

@SpringBootTest
class ReviewSessionMetadataRequestJsonTest {
    @Autowired
    private lateinit var jsonMapper: JsonMapper

    @Autowired
    private lateinit var requestValidator: RequestValidator

    @Test
    fun `should read quiz metadata with ids and counts sent as numbers`() {
        val metadata = valid(
            """{ "type": "QUIZ", "nextRoundFlashcardIds": [3, 4], "overallCorrectCount": 2, "elapsedTotalTime": 9000 }"""
        )

        assertThat(metadata).isEqualTo(
            ValidQuizMetadata(nextRoundFlashcardIds = setOf(3L, 4L), overallCorrectCount = 2, elapsedTotalTime = 9000)
        )
    }

    @Test
    fun `should read every stage a quiz can be made of`() {
        val metadata = valid("""{ "type": "QUIZ", "stages": ["WR", "AT", "S1", "S7", "SP"] }""")

        assertThat((metadata as ValidQuizMetadata).stages).containsExactly("WR", "AT", "S1", "S7", "SP")
    }

    @Test
    fun `should read selected metadata`() {
        assertThat(valid("""{ "type": "SELECTED", "selectedFlashcardIds": [10, 12] }"""))
            .isEqualTo(ValidSelectedMetadata(setOf(10L, 12L)))
    }

    @Test
    fun `should reject counts and ids that are not numbers`() {
        val request = read("""{ "type": "QUIZ", "nextRoundFlashcardIds": ["abc"], "overallCorrectCount": "many" }""")

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            requestValidator.validate(request, ReviewSessionUpdateRequest::toValid)
        }

        assertThat(exception.fields).hasSize(2).contains("overallCorrectCount")
    }

    private fun valid(metadata: String) =
        requestValidator.validate(read(metadata), ReviewSessionUpdateRequest::toValid).metadata

    private fun read(metadata: String) =
        jsonMapper.readValue("""{ "elapsedTime": 42, "metadata": $metadata }""", ReviewSessionUpdateRequest::class.java)
}
