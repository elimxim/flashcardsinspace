package com.github.elimxim.flashcardsinspace.shared.dev

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ResponseLatencyPropertiesTest {
    private val properties = ResponseLatencyProperties(
        enabled = true,
        defaultDelayMs = 100,
        controllers = listOf(
            ControllerLatencyProperties(
                name = "FlashcardPictureController",
                delayMs = 2_000,
                methods = listOf(
                    MethodLatencyProperties("getMetadata", 0),
                    MethodLatencyProperties("getThumbnails"),
                ),
            ),
            ControllerLatencyProperties(
                name = "FlashcardAudioController",
                methods = listOf(MethodLatencyProperties("fetchFlashcardAudio", 3_000)),
            ),
            ControllerLatencyProperties("FlashcardSetController"),
        ),
    )

    @Test
    fun `should delay a method by its own delay`() {
        assertThat(properties.delayMsOf("FlashcardPictureController", "getMetadata")).isZero()
        assertThat(properties.delayMsOf("FlashcardAudioController", "fetchFlashcardAudio")).isEqualTo(3_000)
    }

    @Test
    fun `should delay the other methods by the delay of the controller`() {
        assertThat(properties.delayMsOf("FlashcardPictureController", "fetchFlashcardPicture")).isEqualTo(2_000)
        assertThat(properties.delayMsOf("FlashcardPictureController", "getThumbnails")).isEqualTo(2_000)
    }

    @Test
    fun `should delay by the default delay when the controller has none`() {
        assertThat(properties.delayMsOf("FlashcardAudioController", "getMetadata")).isEqualTo(100)
        assertThat(properties.delayMsOf("FlashcardSetController", "getAll")).isEqualTo(100)
    }

    @Test
    fun `should delay controllers that are not listed by the default delay`() {
        assertThat(properties.delayMsOf("FlashcardController", "getMetadata")).isEqualTo(100)
    }
}
