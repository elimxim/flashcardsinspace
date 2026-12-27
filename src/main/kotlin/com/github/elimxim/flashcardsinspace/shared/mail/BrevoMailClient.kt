package com.github.elimxim.flashcardsinspace.shared.mail

import com.fasterxml.jackson.annotation.JsonInclude
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient

private const val BREVO_API_URL = "https://api.brevo.com/v3"

/** Sends mail through the REST API of Brevo.
 *
 * See: [Brevo Dev Docs](https://developers.brevo.com/reference/sendtransacemail) */
@Service
@ConditionalOnBooleanProperty("app.mail.enabled")
class BrevoMailClient(
    private val mailProperties: MailProperties,
    restClientBuilder: RestClient.Builder,
) : MailClient {

    private val restClient = restClientBuilder
        .baseUrl(BREVO_API_URL)
        .defaultHeader("api-key", mailProperties.apiKey)
        .build()

    private val welcomeEmail: String
        get() = "welcome@${mailProperties.senderDomain}"

    private val securityEmail: String
        get() = "security@${mailProperties.senderDomain}"

    override fun send(recipient: Recipient, mail: Mail) {
        val request = BrevoEmailRequest(
            sender = BrevoContact(getSenderEmail(mail), mailProperties.senderName),
            to = listOf(BrevoContact(recipient.email, recipient.name)),
            replyTo = BrevoContact(mailProperties.replyToEmail),
            subject = mail.subject,
            htmlContent = mail.htmlContent,
        )

        restClient.post()
            .uri("/smtp/email")
            .contentType(MediaType.APPLICATION_JSON)
            .accept(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .toBodilessEntity()
    }

    private fun getSenderEmail(mail: Mail) = when (mail) {
        is Mail.WelcomeMail -> welcomeEmail
        is Mail.SecurityMail -> securityEmail
    }
}

private data class BrevoEmailRequest(
    val sender: BrevoContact,
    val to: List<BrevoContact>,
    val replyTo: BrevoContact,
    val subject: String,
    val htmlContent: String,
)

@JsonInclude(JsonInclude.Include.NON_NULL)
private data class BrevoContact(val email: String, val name: String? = null)
