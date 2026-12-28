package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.shared.exception.HttpException
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.checkVerified
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.authorization.AuthorizationDecision
import org.springframework.security.authorization.AuthorizationManager
import org.springframework.security.web.access.intercept.RequestAuthorizationContext

@Configuration
class FlashcardSetAccessConfig(
    private val flashcardSetRepository: FlashcardSetRepository,
) {
    @Bean
    fun canUseFlashcardSet(): AuthorizationManager<RequestAuthorizationContext> =
        flashcardSetRule { user, set ->
            set.verifyOwner(user)
            set.verifyNotArchived()
        }

    @Bean
    fun ownsFlashcardSet(): AuthorizationManager<RequestAuthorizationContext> =
        flashcardSetRule { user, set -> set.verifyOwner(user) }

    private fun flashcardSetRule(
        verify: (User, FlashcardSet) -> Unit,
    ) = AuthorizationManager<RequestAuthorizationContext> { authentication, context ->
        val user = authentication.get()?.principal as? User
        val setId = context.variables["setId"]?.toLongOrNull()

        if (user == null || setId == null) {
            AuthorizationDecision(false)
        } else {
            try {
                user.checkVerified()
                verify(user, flashcardSetRepository.getSet(setId))
            } catch (e: HttpException) {
                throw AccessDeniedException(e.message.orEmpty(), e)
            }
            AuthorizationDecision(true)
        }
    }
}
