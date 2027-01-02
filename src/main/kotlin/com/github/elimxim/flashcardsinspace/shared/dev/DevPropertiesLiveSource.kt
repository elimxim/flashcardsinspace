package com.github.elimxim.flashcardsinspace.shared.dev

import org.slf4j.LoggerFactory
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor
import org.springframework.boot.context.properties.bind.Binder
import org.springframework.boot.context.properties.source.ConfigurationPropertySources
import org.springframework.context.annotation.Profile
import org.springframework.core.env.CommandLinePropertySource.COMMAND_LINE_PROPERTY_SOURCE_NAME
import org.springframework.core.env.ConfigurableEnvironment
import org.springframework.core.env.StandardEnvironment
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

private val log = LoggerFactory.getLogger(DevPropertiesLiveSource::class.java)

@Component
@Profile("dev")
class DevPropertiesLiveSource(
    devProperties: DevProperties,
    private val environment: ConfigurableEnvironment,
    private val listeners: List<DevPropertiesLoadListener>,
) {
    @Volatile
    final var properties = devProperties
        private set

    init {
        listeners.forEach { it.onLoad(properties) }
    }

    @Scheduled(fixedDelay = 10 * 1000) // every 10 seconds
    @Synchronized
    fun reload() {
        val reloaded = try {
            readDevProperties(environment)
        } catch (e: Exception) {
            log.warn("Keeping the old dev properties, the properties can't be read: ${e.message}")
            properties
        }

        if (reloaded != properties) {
            val diff = properties.diffTo(reloaded).ifEmpty { listOf("only the order") }
            properties = reloaded
            log.info("Dev properties changed:${diff.joinToString("") { "\n  $it" }}")
            listeners.forEach { it.onLoad(reloaded) }
        }
    }
}

interface DevPropertiesLoadListener {
    fun onLoad(properties: DevProperties)
}

private fun readDevProperties(startupEnvironment: ConfigurableEnvironment): DevProperties {
    val environment = StandardEnvironment()
    val cliPropertySource = startupEnvironment.propertySources.get(COMMAND_LINE_PROPERTY_SOURCE_NAME)

    cliPropertySource?.let { environment.propertySources.addFirst(it) }

    ConfigurationPropertySources.attach(environment)
    ConfigDataEnvironmentPostProcessor.applyTo(environment)

    return Binder.get(environment).bindOrCreate("app.dev", DevProperties::class.java)
}
