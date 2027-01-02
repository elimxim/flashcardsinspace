package com.github.elimxim.flashcardsinspace.shared.dev

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.core.env.SimpleCommandLinePropertySource
import org.springframework.core.env.StandardEnvironment
import java.nio.file.Path
import kotlin.io.path.writeText

@ExtendWith(OutputCaptureExtension::class)
class DevPropertiesLiveSourceTest {
    @TempDir
    private lateinit var props: Path

    private val loaded = mutableListOf<DevProperties>()

    private val startupProperties = propertiesOf(defaultDelayMs = 100)

    private val liveSource by lazy {
        val arguments = arrayOf("--spring.config.additional-location=file:$props/", "--spring.profiles.active=dev")
        val environment = StandardEnvironment().apply {
            propertySources.addFirst(SimpleCommandLinePropertySource(*arguments))
        }
        val listener = object : DevPropertiesLoadListener {
            override fun onLoad(properties: DevProperties) {
                loaded += properties
            }
        }
        DevPropertiesLiveSource(startupProperties, environment, listOf(listener))
    }

    @Test
    fun `should have the properties of the startup before the first reload`() {
        writeProperties(defaultDelay = "200")

        assertThat(liveSource.properties).isEqualTo(startupProperties)
        assertThat(loaded).containsExactly(startupProperties)
    }

    @Test
    fun `should have the new properties after the file changed`() {
        writeProperties(defaultDelay = "200")
        liveSource.reload()
        assertThat(liveSource.properties).isEqualTo(propertiesOf(defaultDelayMs = 200))

        writeProperties(defaultDelay = "300")
        liveSource.reload()
        assertThat(liveSource.properties).isEqualTo(propertiesOf(defaultDelayMs = 300))

        assertThat(loaded).containsExactly(
            startupProperties,
            propertiesOf(defaultDelayMs = 200),
            propertiesOf(defaultDelayMs = 300),
        )
    }

    @Test
    fun `should read controllers and their methods`() {
        propertiesFile().writeText(
            """
            app:
              dev:
                response-latency:
                  enabled: true
                  controllers:
                    - name: PictureController
                      delay-ms: 500
                      methods:
                        - name: fetchPicture
                          delay-ms: 3000
                        - name: getMetadata
                    - name: AudioController
            """.trimIndent()
        )
        liveSource.reload()

        assertThat(liveSource.properties.responseLatency.controllers).containsExactly(
            ControllerLatencyProperties(
                name = "PictureController",
                delayMs = 500,
                methods = listOf(MethodLatencyProperties("fetchPicture", 3_000), MethodLatencyProperties("getMetadata")),
            ),
            ControllerLatencyProperties("AudioController"),
        )
    }

    @Test
    fun `should go back to the defaults when the properties are removed from the file`() {
        propertiesFile().writeText("app:")
        liveSource.reload()

        assertThat(liveSource.properties).isEqualTo(DevProperties())
    }

    @Test
    fun `should tell about a change only once`(output: CapturedOutput) {
        writeProperties(defaultDelay = "200")
        repeat(3) { liveSource.reload() }

        assertThat(loaded).containsExactly(startupProperties, propertiesOf(defaultDelayMs = 200))
        assertThat(output).containsOnlyOnce("Dev properties changed")
        assertThat(output).containsOnlyOnce("response-latency.default-delay-ms: 100 -> 200")
    }

    @Test
    fun `should keep the old properties while the file can't be read`(output: CapturedOutput) {
        writeProperties(defaultDelay = "soon")
        liveSource.reload()
        assertThat(liveSource.properties).isEqualTo(startupProperties)

        propertiesFile().writeText("app: [")
        liveSource.reload()
        assertThat(liveSource.properties).isEqualTo(startupProperties)
        assertThat(loaded).containsExactly(startupProperties)
        assertThat(output).contains("Keeping the old dev properties")

        writeProperties(defaultDelay = "200")
        liveSource.reload()
        assertThat(liveSource.properties).isEqualTo(propertiesOf(defaultDelayMs = 200))
    }

    private fun propertiesFile() = props.resolve("application-dev.yaml")

    private fun writeProperties(defaultDelay: String) = propertiesFile().writeText(
        """
        app:
          dev:
            response-latency:
              enabled: true
              default-delay-ms: $defaultDelay
        """.trimIndent()
    )

    private fun propertiesOf(defaultDelayMs: Long) =
        DevProperties(ResponseLatencyProperties(enabled = true, defaultDelayMs = defaultDelayMs))
}
