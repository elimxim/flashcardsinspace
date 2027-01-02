package com.github.elimxim.flashcardsinspace.flashcards.picture

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.simultaneously
import com.github.elimxim.flashcardsinspace.user.User
import com.jayway.jsonpath.JsonPath
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockMultipartFile
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.multipart
import org.springframework.test.web.servlet.request
import javax.imageio.ImageIO

@IntegrationTest
class FlashcardPictureIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
    private val jdbcTemplate: JdbcTemplate,
) {
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)
    private val flashcardId = testData.flashcards(setId, 1).single()
    private val pictures = "/flashcards/$flashcardId/picture"
    private val thumbnails = "/pictures/thumbnails?ids=$flashcardId&side="

    @Test
    fun `should return an uploaded picture by its side and its id`() {
        val picture = testData.webp(1000, 500)
        val id = uploadedId("FRONT", picture)

        listOf("$pictures?side=FRONT", "$pictures/$id").forEach { path ->
            get(path).andExpect {
                status { isOk() }
                content {
                    contentType("image/webp")
                    bytes(picture)
                }
                header { string("X-Picture-Id", "$id") }
            }
        }
        get("$pictures?side=BACK").andExpect { status { isNoContent() } }
        get("/pictures/metadata").andExpect {
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].pictureId") { value(id) }
            jsonPath("$[0].flashcardId") { value(flashcardId) }
            jsonPath("$[0].flashcardSide") { value("FRONT") }
            jsonPath("$[0].width") { value(1000) }
            jsonPath("$[0].height") { value(500) }
        }
    }

    @Test
    fun `should make a thumbnail and replace it with its picture`() {
        val id = uploadedId("FRONT", testData.webp(1000, 500))
        assertThat(thumbnailSizes()).containsExactly("400x200")

        val newPicture = testData.webp(500, 1000)
        assertThat(uploadedId("FRONT", newPicture)).isEqualTo(id)

        assertThat(thumbnailSizes()).containsExactly("200x400")
        get("$pictures/$id").andExpect { content { bytes(newPicture) } }
        get("/pictures/metadata").andExpect {
            jsonPath("$[0].width") { value(500) }
            jsonPath("$[0].height") { value(1000) }
        }
        assertThat(count()).isEqualTo(1)
    }

    @Test
    fun `should return the thumbnails of one side and one set`() {
        uploadedId("FRONT", testData.webp())
        val anotherSetId = testData.flashcardSet(owner)
        val anotherId = testData.flashcards(anotherSetId, 1).single()
        testData.picture(anotherSetId, anotherId)

        val body = get("${thumbnails}FRONT&ids=$anotherId").andExpect { status { isOk() } }
            .andReturn().response.contentAsString
        assertThat(body).contains("""filename="$flashcardId.webp"""").doesNotContain("""filename="$anotherId.webp"""")
        get("${thumbnails}BACK").andExpect { status { isNoContent() } }
    }

    @Test
    fun `should remove a picture with its thumbnail and keep the other side`() {
        val frontId = uploadedId("FRONT", testData.webp(1000, 500))
        val backId = uploadedId("BACK", testData.webp(500, 1000))

        send(HttpMethod.DELETE, "$pictures/$frontId").andExpect { status { isNoContent() } }
        send(HttpMethod.DELETE, "$pictures/$frontId").andExpect {
            status { isNotFound() }
            jsonPath("$.errorCode") { value("FPI404") }
        }

        get("$pictures/$frontId").andExpect { status { isNotFound() } }
        get("${thumbnails}FRONT").andExpect { status { isNoContent() } }
        get("$pictures/$backId").andExpect { status { isOk() } }
        assertThat(thumbnailSizes()).containsExactly("200x400")
    }

    @Test
    fun `should keep the old picture when a new one is refused`() {
        val picture = testData.webp()
        val id = uploadedId("FRONT", picture)

        assertRefused(upload("FRONT", "not a picture".toByteArray()), 400, "FPI400")
        assertRefused(upload("FRONT", ByteArray(500 * 1024 + 1)), 413, "FPI413")
        assertRefused(upload("FRONT", testData.webp(1601, 10)), 422, "FPI422")
        assertRefused(upload("TOP", testData.webp()), 400, "WFS400")
        assertRefused(upload("FRONT", testData.webp(20, 20), by = testData.user()), 403, "FSU403")

        get("$pictures/$id").andExpect { content { bytes(picture) } }
        assertThat(thumbnailSizes()).containsExactly("8x6")
        assertThat(count()).isEqualTo(1)
    }

    @Test
    fun `should save one picture when several are uploaded at the same moment`() {
        val picture = testData.webp()

        val statuses = simultaneously(times = 5) { upload("FRONT", picture).andReturn().response.status }

        assertThat(statuses).containsOnly(201)
        assertThat(count()).isEqualTo(1)
        assertThat(thumbnailSizes()).containsExactly("8x6")
    }

    private fun uploadedId(side: String, data: ByteArray): Long {
        val response = upload(side, data).andExpect {
            status { isCreated() }
            jsonPath("$.side") { value(side) }
            jsonPath("$.pictureSize") { value(data.size) }
        }.andReturn().response.contentAsString
        return JsonPath.read<Number>(response, "$.id").toLong()
    }

    private fun upload(side: String, data: ByteArray, by: User = owner) =
        mockMvc.multipart("/api/flashcard-sets/$setId$pictures") {
            with(user(by))
            param("side", side)
            file(MockMultipartFile("file", "picture.webp", "image/webp", data))
        }

    private fun assertRefused(result: ResultActionsDsl, status: Int, code: String) {
        result.andExpect {
            status { isEqualTo(status) }
            jsonPath("$.errorCode") { value(code) }
        }
    }

    private fun get(path: String) = send(HttpMethod.GET, path)

    private fun send(method: HttpMethod, path: String): ResultActionsDsl =
        mockMvc.request(method, "/api/flashcard-sets/$setId$path") { with(user(owner)) }

    private fun thumbnailSizes(): List<String> = jdbcTemplate.queryForList(
        "SELECT thumbnail_data FROM flashcard_picture_thumbnail WHERE flashcard_id = ?",
        ByteArray::class.java,
        flashcardId,
    ).map { data -> ImageIO.read(data!!.inputStream()).let { "${it.width}x${it.height}" } }

    private fun count() = testData.number("SELECT count(*) FROM flashcard_picture WHERE flashcard_id = ?", flashcardId)
}
