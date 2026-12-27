package com.github.elimxim.flashcardsinspace

import com.github.elimxim.flashcardsinspace.auth.security.SecurityProperties
import com.github.elimxim.flashcardsinspace.auth.verification.VerificationIntentRepository
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardRepository
import com.github.elimxim.flashcardsinspace.flashcards.audio.FlashcardAudioRepository
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronodayRepository
import com.github.elimxim.flashcardsinspace.flashcards.chrono.streak.DayStreakRepository
import com.github.elimxim.flashcardsinspace.flashcards.picture.FlashcardPictureRepository
import com.github.elimxim.flashcardsinspace.flashcards.picture.FlashcardPictureThumbnailRepository
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetRepository
import com.github.elimxim.flashcardsinspace.language.LanguageRepository
import com.github.elimxim.flashcardsinspace.review.ReviewSessionRepository
import com.github.elimxim.flashcardsinspace.tasks.UserTaskRepository
import com.github.elimxim.flashcardsinspace.tasks.UserTaskStateRepository
import com.github.elimxim.flashcardsinspace.tasks.engine.UserTaskRunRepository
import com.github.elimxim.flashcardsinspace.user.UserRepository
import io.mockk.mockk
import jakarta.persistence.EntityManager
import org.springframework.boot.autoconfigure.EnableAutoConfiguration
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration
import org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.transaction.PlatformTransactionManager

@Configuration
@EnableAutoConfiguration(
    exclude = [
        DataSourceAutoConfiguration::class,
        DataSourceTransactionManagerAutoConfiguration::class,
        HibernateJpaAutoConfiguration::class,
        LiquibaseAutoConfiguration::class,
        DataJpaRepositoriesAutoConfiguration::class,
    ]
)
@EnableConfigurationProperties(SecurityProperties::class)
class UnitTestConfigurationContext {
    @Bean
    fun userRepository() = mockk<UserRepository>()

    @Bean
    fun languageRepository() = mockk<LanguageRepository>()

    @Bean
    fun flashcardSetRepository() = mockk<FlashcardSetRepository>()

    @Bean
    fun flashcardRepository() = mockk<FlashcardRepository>()

    @Bean
    fun chronodayRepository() = mockk<ChronodayRepository>()

    @Bean
    fun flashcardAudioRepository() = mockk<FlashcardAudioRepository>()

    @Bean
    fun flashcardPictureRepository() = mockk<FlashcardPictureRepository>()

    @Bean
    fun flashcardPictureThumbnailRepository() = mockk<FlashcardPictureThumbnailRepository>()

    @Bean
    fun dayStreakRepository() = mockk<DayStreakRepository>()

    @Bean
    fun reviewSessionRepository() = mockk<ReviewSessionRepository>()

    @Bean
    fun verificationIntentRepository() = mockk<VerificationIntentRepository>()

    @Bean
    fun userTaskRepository() = mockk<UserTaskRepository>()

    @Bean
    fun userTaskRunRepository() = mockk<UserTaskRunRepository>()

    @Bean
    fun userTaskStateRepository() = mockk<UserTaskStateRepository>()

    @Bean
    fun entityManager() = mockk<EntityManager>()

    @Bean
    fun transactionManager() = mockk<PlatformTransactionManager>(relaxed = true)
}
