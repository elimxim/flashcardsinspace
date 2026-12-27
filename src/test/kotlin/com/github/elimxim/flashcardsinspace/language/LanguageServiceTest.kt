package com.github.elimxim.flashcardsinspace.language

import com.github.elimxim.flashcardsinspace.shared.CacheConfig
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.util.Optional

class LanguageServiceTest {
    private val spanish = Language(id = 1, name = "Spanish", code = "es")
    private val french = Language(id = 2, name = "French", code = "fr")

    private val languageRepository = mockk<LanguageRepository>()
    private val service = LanguageService(languageRepository, CacheConfig().cacheManager())

    @Test
    fun `should return all languages sorted by name`() {
        every { languageRepository.findAll() } returns listOf(spanish, french)

        assertThat(service.getAllLanguages()).containsExactly(french, spanish)
    }

    @Test
    fun `should read all languages from the database only once`() {
        every { languageRepository.findAll() } returns listOf(spanish, french)
        val languages = service.getAllLanguages()

        assertThat(service.getAllLanguages()).isEqualTo(languages)
        verify(exactly = 1) { languageRepository.findAll() }
    }

    @Test
    fun `should read a language from the database only once`() {
        every { languageRepository.findById(1) } returns Optional.of(spanish)

        assertThat(service.getEntity(1)).isEqualTo(spanish)
        assertThat(service.getEntity(1)).isEqualTo(spanish)
        verify(exactly = 1) { languageRepository.findById(1) }
    }

    @Test
    fun `should reject an unknown language`() {
        every { languageRepository.findById(3) } returns Optional.empty()

        assertThatThrownBy { service.getEntity(3) }
            .isInstanceOf(HttpNotFoundException::class.java)
            .extracting("apiErrorCode").isEqualTo(ApiErrorCode.LAN404)
    }
}
