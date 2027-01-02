package com.github.elimxim.flashcardsinspace.shared.dev

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DevPropertiesDiffTest {
    private val before = propertiesOf(
        ControllerLatencyProperties(
            name = "PictureController",
            methods = listOf(MethodLatencyProperties("fetchPicture", 3_000), MethodLatencyProperties("getMetadata", 0)),
        ),
    )

    @Test
    fun `should have nothing when nothing changed`() {
        assertThat(before.diffTo(before.copy())).isEmpty()
    }

    @Test
    fun `should have only the changed values, named as in the yaml`() {
        val after = DevProperties(before.responseLatency.copy(enabled = true, defaultDelayMs = 100))

        assertThat(before.diffTo(after)).containsExactly(
            "response-latency.enabled: false -> true",
            "response-latency.default-delay-ms: 0 -> 100",
        )
    }

    @Test
    fun `should name the controller and the method`() {
        val after = propertiesOf(
            ControllerLatencyProperties(
                name = "PictureController",
                delayMs = 700,
                methods = listOf(
                    MethodLatencyProperties("fetchPicture", 500),
                    MethodLatencyProperties("getMetadata", 0),
                ),
            ),
        )

        assertThat(before.diffTo(after)).containsExactlyInAnyOrder(
            "response-latency.controllers[PictureController].delay-ms: none -> 700",
            "response-latency.controllers[PictureController].methods[fetchPicture].delay-ms: 3000 -> 500",
        )
    }

    @Test
    fun `should have added and removed controllers`() {
        val after = propertiesOf(
            *before.responseLatency.controllers.toTypedArray(),
            ControllerLatencyProperties("AudioController", 200),
        )

        assertThat(before.diffTo(after)).containsExactly(
            "response-latency.controllers[AudioController].name: none -> AudioController",
            "response-latency.controllers[AudioController].delay-ms: none -> 200",
        )
        assertThat(after.diffTo(before)).containsExactly(
            "response-latency.controllers[AudioController].name: AudioController -> none",
            "response-latency.controllers[AudioController].delay-ms: 200 -> none",
        )
    }

    private fun propertiesOf(vararg controllers: ControllerLatencyProperties) =
        DevProperties(ResponseLatencyProperties(controllers = controllers.toList()))
}
