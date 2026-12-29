package com.github.elimxim.flashcardsinspace

import org.springframework.boot.runApplication
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.testcontainers.postgresql.PostgreSQLContainer

fun main(args: Array<String>) {
    runApplication<App>(*args)
}

@Configuration(proxyBeanMethods = false)
class PostgresConfiguration {

    @Bean
    @ServiceConnection
    fun postgres() = PostgreSQLContainer("postgres:16-alpine")
}
