package com.github.elimxim.flashcardsinspace.auth

import com.github.elimxim.flashcardsinspace.auth.verification.VerificationType
import com.github.elimxim.flashcardsinspace.shared.mail.Mail
import com.github.elimxim.flashcardsinspace.shared.mail.MailClient
import com.github.elimxim.flashcardsinspace.shared.mail.Recipient
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.thymeleaf.spring6.SpringTemplateEngine
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver

class EmailServiceTest {
    private val mail = slot<Mail>()
    private val mailClient = mockk<MailClient> {
        every { send(any(), capture(mail)) } returns Unit
    }
    private val templateEngine = SpringTemplateEngine().apply {
        setTemplateResolver(ClassLoaderTemplateResolver().apply {
            prefix = "templates/"
            suffix = ".html"
        })
    }
    private val emailService = EmailService(mailClient, templateEngine)

    @Test
    fun `should put the welcome content into the layout`() {
        emailService.sendWelcomeEmail(Recipient("neil@example.com", "Neil"))

        assertThat(mail.captured.htmlContent)
            .contains("<title>Welcome Aboard!</title>", ">Neil</span>!", "Your journey begins now", "Ad Astra")
            .contains("All rights reserved")
            .doesNotContain("th:block", "th:text", "th:replace", "suppress")
    }

    @Test
    fun `should escape the name in the welcome email`() {
        emailService.sendWelcomeEmail(Recipient("neil@example.com", "<b>Neil</b>"))

        assertThat(mail.captured.htmlContent)
            .contains("&lt;b&gt;Neil&lt;/b&gt;")
            .doesNotContain("<b>Neil")
    }

    @Test
    fun `should write the verification code as one piece of text to copy`() {
        emailService.sendVerificationIntentEmail(
            Recipient("neil@example.com"), "1969", VerificationType.PASSWORD_RESET_REQUEST, maxAgeSeconds = 600,
        )

        assertThat(mail.captured.htmlContent)
            .contains("<title>Verification Code</title>", ">1969</p>", "Reset Your Password", "10 minutes")
            .doesNotContain("th:block", "th:text", "th:replace", "suppress")
    }
}
