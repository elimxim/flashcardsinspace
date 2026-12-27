package com.github.elimxim.flashcardsinspace

import com.github.elimxim.flashcardsinspace.auth.security.SecurityPropertiesValidator
import com.github.elimxim.flashcardsinspace.shared.dev.DevProperties
import com.github.elimxim.flashcardsinspace.shared.mail.MailProperties
import com.github.elimxim.flashcardsinspace.shared.mail.MailPropertiesValidator
import com.github.elimxim.flashcardsinspace.shared.validation.CompositeValidator
import com.github.elimxim.flashcardsinspace.tasks.config.UserTaskProperties
import com.github.elimxim.flashcardsinspace.tasks.config.UserTaskPropertiesValidator
import org.springframework.beans.factory.config.BeanDefinition
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.MessageSource
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Role
import org.springframework.context.support.ReloadableResourceBundleMessageSource
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.core.env.Environment
import org.springframework.validation.Validator

@Configuration
@EnableConfigurationProperties(
    MailProperties::class,
    DevProperties::class,
    UserTaskProperties::class,
)
@EnableScheduling
class AppConfig {
    @Bean
    fun messageSource(): MessageSource {
        val messageSource = ReloadableResourceBundleMessageSource()
        messageSource.setBasename("classpath:messages")
        messageSource.setDefaultEncoding("UTF-8")
        return messageSource
    }

    companion object {
        @Bean
        @JvmStatic
        @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
        fun configurationPropertiesValidator(environment: Environment): Validator =
            CompositeValidator(
                MailPropertiesValidator(environment),
                SecurityPropertiesValidator(environment),
                UserTaskPropertiesValidator(),
            )
    }
}
