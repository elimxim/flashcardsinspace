package com.github.elimxim.flashcardsinspace.auth.security

import com.github.elimxim.flashcardsinspace.auth.token.JwtAuthFilter
import com.github.elimxim.flashcardsinspace.auth.token.JwtService
import com.github.elimxim.flashcardsinspace.shared.exception.HttpException
import com.github.elimxim.flashcardsinspace.shared.web.RequestLoggingFilter
import com.github.elimxim.flashcardsinspace.user.UserRepository
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authorization.AuthorizationManager
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.config.web.PathPatternRequestMatcherBuilderFactoryBean
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.intercept.RequestAuthorizationContext
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.security.web.header.writers.XXssProtectionHeaderWriter
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.UrlBasedCorsConfigurationSource
import org.springframework.web.servlet.HandlerExceptionResolver

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(SecurityProperties::class)
class SecurityConfig(
    private val securityProperties: SecurityProperties,
    private val requestLoggingFilter: RequestLoggingFilter,
) {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun userDetailsService(userRepository: UserRepository): UserDetailsService =
        UserDetailsService { email ->
            userRepository.findByEmail(email)
                .orElseThrow {
                    UsernameNotFoundException("User not found by email: $email")
                }
        }

    @Bean
    fun requestMatcherBuilder() = PathPatternRequestMatcherBuilderFactoryBean()

    @Bean
    fun authenticationManager(config: AuthenticationConfiguration): AuthenticationManager =
        config.authenticationManager

    @Bean
    fun jwtAuthFilter(jwtService: JwtService, userDetailsService: UserDetailsService) =
        JwtAuthFilter(jwtService, userDetailsService)

    @Bean
    @ConditionalOnBooleanProperty("app.security.enabled", matchIfMissing = true)
    fun apiSecurityFilterChain(
        http: HttpSecurity,
        jwtAuthFilter: JwtAuthFilter,
        @Qualifier("canUseFlashcardSet") canUseFlashcardSet: AuthorizationManager<RequestAuthorizationContext>,
        @Qualifier("ownsFlashcardSet") ownsFlashcardSet: AuthorizationManager<RequestAuthorizationContext>,
        @Qualifier("handlerExceptionResolver") exceptionResolver: HandlerExceptionResolver,
    ): SecurityFilterChain = http
        .cors { it.configurationSource(corsConfigurationSource()) }
        .csrf { it.disable() }
        .logout { it.disable() }
        .authorizeHttpRequests { auth ->
            auth
                .requestMatchers(EndpointRequest.to(HealthEndpoint::class.java)).permitAll()
                .requestMatchers("/api/flashcard-sets", "/api/flashcard-sets/extra").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/flashcard-sets/{setId}").access(ownsFlashcardSet)
                .requestMatchers("/api/flashcard-sets/{setId}/**").access(canUseFlashcardSet)
                .requestMatchers("/api/users/**", "/api/properties/**").authenticated()
                // a new path stays closed until it has a rule above
                .requestMatchers("/api/**").denyAll()
                .requestMatchers("/api-public/**").permitAll()
                .requestMatchers("/auth/**").permitAll()
                .anyRequest().permitAll()
        }
        .exceptionHandling { handling ->
            handling.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
            handling.accessDeniedHandler { request, response, e ->
                exceptionResolver.resolveException(request, response, null, e.cause as? HttpException ?: e)
            }
        }
        .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
        .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter::class.java)
        .addFilterAfter(requestLoggingFilter, UsernamePasswordAuthenticationFilter::class.java)
        .headers { headers ->
            headers
                .xssProtection { xss -> xss.headerValue(XXssProtectionHeaderWriter.HeaderValue.ENABLED_MODE_BLOCK) }
                .contentSecurityPolicy { csp -> csp.policyDirectives("script-src 'self' 'wasm-unsafe-eval'") }
        }
        .build()

    @Bean
    @ConditionalOnBooleanProperty("app.security.enabled", havingValue = false)
    fun disabledApiSecurityFilterChain(
        http: HttpSecurity,
    ): SecurityFilterChain = http
        .cors { it.disable() }
        .csrf { it.disable() }
        .logout { it.disable() }
        .authorizeHttpRequests { auth ->
            auth.anyRequest().permitAll()
        }
        .build()

    private fun corsConfigurationSource() = UrlBasedCorsConfigurationSource().apply {
        val configuration = CorsConfiguration()
        configuration.allowedOrigins = securityProperties.cors.allowedOrigins
        configuration.allowedMethods = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        configuration.allowedHeaders = listOf("*")
        configuration.allowCredentials = true
        registerCorsConfiguration("/**", configuration)
    }

}
