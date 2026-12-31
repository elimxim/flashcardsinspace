package com.github.elimxim.flashcardsinspace.auth

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.auth.token.PASSWORD_RESET_TOKEN_COOKIE
import com.github.elimxim.flashcardsinspace.auth.token.VERIFICATION_TOKEN_COOKIE
import com.github.elimxim.flashcardsinspace.auth.verification.VerificationType
import com.github.elimxim.flashcardsinspace.shared.mail.MailClient
import com.github.elimxim.flashcardsinspace.user.User
import jakarta.servlet.http.Cookie
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.post

private const val PASSWORD = "Password-1"
private const val OTHER_PASSWORD = "Password-2"

@IntegrationTest
@TestPropertySource(properties = ["app.mail.enabled=true"])
class PasswordResetIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
    private val jdbcTemplate: JdbcTemplate,
) {
    @MockitoBean
    private lateinit var mailClient: MailClient

    private lateinit var user: User

    @BeforeEach
    fun setUp() {
        user = testData.user()
    }

    @Test
    fun `should reset the password with the code from the email`() {
        assertThat(reset(resetToken(), PASSWORD)).isEqualTo(200)

        assertThat(login(PASSWORD)).isEqualTo(200)
    }

    @Test
    fun `should clear the reset cookie after a reset`() {
        val response = sendReset(resetToken(), PASSWORD)

        assertThat(response.getCookie(PASSWORD_RESET_TOKEN_COOKIE)?.maxAge).isEqualTo(0)
    }

    @Test
    fun `should not accept the old password after a reset`() {
        reset(resetToken(), PASSWORD)
        reset(resetToken(), OTHER_PASSWORD)

        assertThat(login(PASSWORD)).isEqualTo(401)
        assertThat(login(OTHER_PASSWORD)).isEqualTo(200)
    }

    @Test
    fun `should log in with the new password when it was typed with a space at the end`() {
        reset(resetToken(), "$PASSWORD ")

        assertThat(login("$PASSWORD ")).isEqualTo(200)
        assertThat(login(PASSWORD)).isEqualTo(200)
    }

    @Test
    fun `should accept the fifth code and refuse to send a sixth`() {
        repeat(4) { requestCode(VerificationType.PASSWORD_RESET_REQUEST) }

        assertThat(reset(resetToken(), PASSWORD)).isEqualTo(200)

        assertThat(requestCode(VerificationType.PASSWORD_RESET_REQUEST).status).isEqualTo(429)
    }

    @Test
    fun `should reset the password of the email's owner, even if someone else is logged in`() {
        val loggedIn = testData.user()

        val response = requestCode(VerificationType.PASSWORD_RESET_REQUEST, loggedIn)

        assertThat(response.status).isEqualTo(200)
        assertThat(codeOwner()).isEqualTo(user.id)
    }

    @Test
    fun `should not verify a user with a code sent to someone else's email`() {
        val loggedIn = testData.user()

        requestCode(VerificationType.REGISTRATION_REQUEST, loggedIn)

        assertThat(codeOwner()).isEqualTo(user.id)
    }

    @Test
    fun `should not give access without a code`() {
        val response = requestCode(VerificationType.PASSWORD_RESET_ACCESS)

        assertThat(response.status).isEqualTo(400)
        assertThat(response.getCookie(VERIFICATION_TOKEN_COOKIE)).isNull()
        assertThat(testData.number("SELECT count(*) FROM verification_intent WHERE user_id = ?", user.id)).isZero()
    }

    @Test
    fun `should not reset the password before the code is entered`() {
        val verificationToken = verificationToken(requestCode(VerificationType.PASSWORD_RESET_REQUEST))

        assertThat(reset(verificationToken, PASSWORD)).isEqualTo(401)
        assertThat(login(PASSWORD)).isNotEqualTo(200)
    }

    @Test
    fun `should not reset the password twice with one token`() {
        val resetToken = resetToken()
        reset(resetToken, PASSWORD)

        assertThat(reset(resetToken, OTHER_PASSWORD)).isEqualTo(401)
        assertThat(login(PASSWORD)).isEqualTo(200)
    }

    @Test
    fun `should not reset the password with an expired token`() {
        val resetToken = resetToken()
        jdbcTemplate.update("UPDATE verification_intent SET expires_at = now() - interval '1 second' WHERE user_id = ?", user.id)

        assertThat(reset(resetToken, PASSWORD)).isEqualTo(401)
        assertThat(login(PASSWORD)).isNotEqualTo(200)
    }

    @Test
    fun `should not reset the password after it was cancelled`() {
        val resetToken = resetToken()

        val response = cancelReset(resetToken)

        assertThat(response.status).isEqualTo(200)
        assertThat(response.getCookie(PASSWORD_RESET_TOKEN_COOKIE)?.maxAge).isEqualTo(0)
        assertThat(reset(resetToken, PASSWORD)).isEqualTo(401)
        assertThat(login(PASSWORD)).isNotEqualTo(200)
    }

    @Test
    fun `should cancel nothing without a reset token`() {
        assertThat(cancelReset(null).status).isEqualTo(200)
    }

    @Test
    fun `should not cancel a code that was not entered yet`() {
        val verificationToken = verificationToken(requestCode(VerificationType.PASSWORD_RESET_REQUEST))

        cancelReset(verificationToken)

        assertThat(testData.number("SELECT count(*) FROM verification_intent WHERE user_id = ? AND used_at IS NOT NULL", user.id)).isZero()
    }

    @Test
    fun `should clear the reset cookie at a successful login`() {
        reset(resetToken(), PASSWORD)

        assertThat(sendLogin(PASSWORD).getCookie(PASSWORD_RESET_TOKEN_COOKIE)?.maxAge).isEqualTo(0)
        assertThat(sendLogin(OTHER_PASSWORD).getCookie(PASSWORD_RESET_TOKEN_COOKIE)).isNull()
    }

    @Test
    fun `should not exchange a reset token for a new one`() {
        val resetToken = resetToken()

        val response = mockMvc.post("/auth/verification/request") {
            cookie(Cookie(VERIFICATION_TOKEN_COOKIE, resetToken))
        }.andReturn().response

        assertThat(response.status).isEqualTo(401)
        assertThat(response.getCookie(VERIFICATION_TOKEN_COOKIE)).isNull()
    }

    private fun codeOwner(): Long =
        testData.number("SELECT user_id FROM verification_intent WHERE email = ? ORDER BY id DESC LIMIT 1", user.email)

    private fun requestCode(type: VerificationType, loggedIn: User? = null): MockHttpServletResponse =
        mockMvc.post("/auth/verification/request") {
            loggedIn?.let { with(user(it)) }
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "${user.email}", "type": "$type"}"""
        }.andReturn().response

    private fun verificationToken(response: MockHttpServletResponse): String =
        checkNotNull(response.getCookie(VERIFICATION_TOKEN_COOKIE)).value

    private fun resetToken(): String {
        val verificationToken = verificationToken(requestCode(VerificationType.PASSWORD_RESET_REQUEST))
        val code = testData.text("SELECT code FROM verification_intent WHERE user_id = ? ORDER BY id DESC LIMIT 1", user.id)
        val response = mockMvc.post("/auth/verification/code") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"code": "$code"}"""
            cookie(Cookie(VERIFICATION_TOKEN_COOKIE, verificationToken))
        }.andReturn().response
        return checkNotNull(response.getCookie(PASSWORD_RESET_TOKEN_COOKIE)).value
    }

    private fun reset(resetToken: String, password: String): Int = sendReset(resetToken, password).status

    private fun sendReset(resetToken: String, password: String): MockHttpServletResponse =
        mockMvc.post("/auth/password-reset") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"secret": "$password"}"""
            cookie(Cookie(PASSWORD_RESET_TOKEN_COOKIE, resetToken))
        }.andReturn().response

    private fun cancelReset(resetToken: String?): MockHttpServletResponse =
        mockMvc.delete("/auth/password-reset") {
            resetToken?.let { cookie(Cookie(PASSWORD_RESET_TOKEN_COOKIE, it)) }
        }.andReturn().response

    private fun login(password: String): Int = sendLogin(password).status

    private fun sendLogin(password: String): MockHttpServletResponse =
        mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "${user.email}", "secret": "$password", "timezone": "UTC"}"""
        }.andReturn().response
}
