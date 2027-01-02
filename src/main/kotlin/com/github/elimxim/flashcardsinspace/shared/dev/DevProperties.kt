package com.github.elimxim.flashcardsinspace.shared.dev

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.NestedConfigurationProperty

@ConfigurationProperties(prefix = "app.dev")
data class DevProperties(
    @NestedConfigurationProperty
    val responseLatency: ResponseLatencyProperties = ResponseLatencyProperties()
)

data class ResponseLatencyProperties(
    val enabled: Boolean = false,
    val defaultDelayMs: Long = 0,
    val controllers: List<ControllerLatencyProperties> = emptyList(),
)

data class ControllerLatencyProperties(
    val name: String,
    val delayMs: Long? = null,
    val methods: List<MethodLatencyProperties> = emptyList(),
)

data class MethodLatencyProperties(
    val name: String,
    val delayMs: Long? = null,
)

fun ResponseLatencyProperties.delayMsOf(controller: String, method: String): Long {
    val controllerLatency = controllers.find { it.name == controller }
    val methodLatency = controllerLatency?.methods?.find { it.name == method }
    return methodLatency?.delayMs ?: controllerLatency?.delayMs ?: defaultDelayMs
}

