package com.github.elimxim.flashcardsinspace.shared.mail

import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient

class BrevoMailClientTest {

    private val restClientBuilder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(restClientBuilder).build()
    private val mailClient = BrevoMailClient(
        MailProperties(
            enabled = true,
            apiKey = "test-api-key",
            senderName = "Flashcards in Space",
            senderDomain = "example.com",
            replyToEmail = "reply@example.com",
        ),
        restClientBuilder,
    )

    @Test
    fun `should send a security mail`() {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("api-key", "test-api-key"))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.sender.email").value("security@example.com"))
            .andExpect(jsonPath("$.sender.name").value("Flashcards in Space"))
            .andExpect(jsonPath("$.to.length()").value(1))
            .andExpect(jsonPath("$.to[0].email").value("neil@example.com"))
            .andExpect(jsonPath("$.to[0].name").value("Neil"))
            .andExpect(jsonPath("$.replyTo.email").value("reply@example.com"))
            .andExpect(jsonPath("$.subject").value("Your code"))
            .andExpect(jsonPath("$.htmlContent").value("<b>1234</b> – código"))
            .andRespond(withStatus(HttpStatus.CREATED))

        mailClient.send(Recipient("neil@example.com", "Neil"), Mail.SecurityMail("Your code", "<b>1234</b> – código"))

        server.verify()
    }

    @Test
    fun `should send a welcome mail from the welcome address`() {
        server.expect(jsonPath("$.sender.email").value("welcome@example.com"))
            .andRespond(withStatus(HttpStatus.CREATED))

        mailClient.send(Recipient("neil@example.com", "Neil"), Mail.WelcomeMail("Welcome", "Hi"))

        server.verify()
    }

    @Test
    fun `should leave out a missing name`() {
        server.expect(jsonPath("$.to[0].name").doesNotHaveJsonPath())
            .andExpect(jsonPath("$.replyTo.name").doesNotHaveJsonPath())
            .andRespond(withStatus(HttpStatus.CREATED))

        mailClient.send(Recipient("neil@example.com"), Mail.SecurityMail("Your code", "1234"))

        server.verify()
    }

    @Test
    fun `should throw if Brevo rejects the mail`() {
        server.expect(requestTo("https://api.brevo.com/v3/smtp/email"))
            .andRespond(withStatus(HttpStatus.UNAUTHORIZED))

        assertThatThrownBy {
            mailClient.send(Recipient("neil@example.com"), Mail.SecurityMail("Your code", "1234"))
        }.isInstanceOf(HttpClientErrorException.Unauthorized::class.java)
    }
}
