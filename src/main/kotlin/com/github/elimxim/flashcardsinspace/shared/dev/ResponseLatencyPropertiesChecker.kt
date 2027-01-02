package com.github.elimxim.flashcardsinspace.shared.dev

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping

private val log = LoggerFactory.getLogger(ResponseLatencyPropertiesChecker::class.java)

@Component
@Profile("dev")
class ResponseLatencyPropertiesChecker(
    @Qualifier("requestMappingHandlerMapping")
    private val handlerMapping: RequestMappingHandlerMapping,
) : DevPropertiesLoadListener {
    override fun onLoad(properties: DevProperties) {
        warnAboutUnknownHandlers(properties.responseLatency)
    }

    private fun warnAboutUnknownHandlers(properties: ResponseLatencyProperties) {
        val known = knownHandlers()
        val configured = configuredHandlers(properties)
        configured.filterNot { it in known }.forEach {
            log.warn("Nothing to delay: there is no controller or method $it")
        }
    }

    private fun knownHandlers() = handlerMapping.handlerMethods.values.flatMap {
        listOf(it.beanType.simpleName, "${it.beanType.simpleName}#${it.method.name}")
    }

    private fun configuredHandlers(properties: ResponseLatencyProperties) =
        properties.controllers.flatMap { controller ->
            listOf(controller.name) + controller.methods.map { "${controller.name}#${it.name}" }
        }
}
