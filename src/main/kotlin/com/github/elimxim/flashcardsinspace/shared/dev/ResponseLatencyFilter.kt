package com.github.elimxim.flashcardsinspace.shared.dev

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.method.HandlerMethod
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import org.springframework.web.util.ServletRequestPathUtils

private val log = LoggerFactory.getLogger(ResponseLatencyFilter::class.java)

@Component
@Profile("dev")
class ResponseLatencyFilter(
    @Qualifier("requestMappingHandlerMapping")
    private val handlerMapping: RequestMappingHandlerMapping,
    private val devPropertiesLiveSource: DevPropertiesLiveSource,
) : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val delayMs = delayMsOf(request)
        if (delayMs > 0) {
            log.info("Delaying response ${request.method} ${request.requestURI} by ${delayMs}ms")
            Thread.sleep(delayMs)
        }

        filterChain.doFilter(request, response)
    }

    fun delayMsOf(request: HttpServletRequest): Long {
        val properties = devPropertiesLiveSource.properties.responseLatency

        if (!properties.enabled) return 0

        val handler = findHandler(request)
            ?: return properties.defaultDelayMs

        return properties.delayMsOf(
            controller = handler.beanType.simpleName,
            method = handler.method.name,
        )
    }

    private fun findHandler(request: HttpServletRequest): HandlerMethod? {
        ServletRequestPathUtils.parseAndCache(request)
        return runCatching { handlerMapping.getHandler(request)?.handler as? HandlerMethod }.getOrNull()
    }
}
