package com.github.elimxim.flashcardsinspace.auth

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.auth.token.ACCESS_TOKEN_COOKIE
import com.github.elimxim.flashcardsinspace.auth.token.REFRESH_TOKEN_COOKIE
import com.github.elimxim.flashcardsinspace.auth.token.VERIFICATION_TOKEN_COOKIE
import com.github.elimxim.flashcardsinspace.shared.mail.Mail
import com.github.elimxim.flashcardsinspace.shared.mail.MailClient
import com.github.elimxim.flashcardsinspace.shared.mail.Recipient
import jakarta.servlet.http.Cookie
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mockingDetails
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.Executors

private const val PASSWORD = "Password-1"

@IntegrationTest
@TestPropertySource(properties = ["app.mail.enabled=true"])
class AuthIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    @MockitoBean
    private lateinit var mailClient: MailClient

    private val email = newEmail()

    @Test
    fun `should sign up, verify the email, log in, refresh the login and log out`() {
        val signUp = signUp(email)
        assertThat(signUp.status).isEqualTo(200)
        assertThat(emailVerified(email)).isEqualTo("false")
        assertThat(mailsTo(email)).hasExactlyElementsOfTypes(Mail.WelcomeMail::class.java, Mail.SecurityMail::class.java)

        val verified = enterCode(codeFor(email), signUp.cookie(VERIFICATION_TOKEN_COOKIE))
        assertThat(verified.contentAsString).contains("SUCCESS")
        assertThat(emailVerified(email)).isEqualTo("true")

        val login = login(email, PASSWORD)
        assertThat(login.status).isEqualTo(200)
        assertThat(currentUser(login.cookie(ACCESS_TOKEN_COOKIE)).contentAsString).contains(email)

        val refresh = post("/auth/refresh", login.cookie(REFRESH_TOKEN_COOKIE))
        assertThat(refresh.status).isEqualTo(200)
        assertThat(currentUser(refresh.cookie(ACCESS_TOKEN_COOKIE)).contentAsString).contains(email)

        val logout = post("/auth/logout")
        assertThat(logout.cookie(ACCESS_TOKEN_COOKIE).maxAge).isZero()
        assertThat(logout.cookie(REFRESH_TOKEN_COOKIE).maxAge).isZero()
    }

    @Test
    fun `should not verify the email with a wrong code`() {
        val signUp = signUp(email)
        val wrongCode = if (codeFor(email) == "0000") "1111" else "0000"

        val response = enterCode(wrongCode, signUp.cookie(VERIFICATION_TOKEN_COOKIE))

        assertThat(response.contentAsString).contains("INVALID")
        assertThat(emailVerified(email)).isEqualTo("false")
        assertThat(testData.number("SELECT attempts FROM verification_intent WHERE email = ?", email)).isEqualTo(1)
    }

    @Test
    fun `should check only three wrong codes when many come at the same moment`() {
        val token = signUp(email).cookie(VERIFICATION_TOKEN_COOKIE)
        val code = codeFor(email)
        val wrongCodes = (1000..1050).map { it.toString() }.filter { it != code }

        val responses = Executors.newFixedThreadPool(wrongCodes.size).use { pool ->
            pool.invokeAll(wrongCodes.map { Callable { enterCode(it, token).contentAsString } }).map { it.get() }
        }

        // only a code that was checked is answered with the number of attempts
        assertThat(responses.filterNot { it.contains(""""attempts":null""") }).hasSize(3)
        assertThat(enterCode(code, token).contentAsString).contains("LOCKED")
    }

    @Test
    fun `should not sign up twice with one email`() {
        signUp(email)

        val response = signUp(email.uppercase())

        assertThat(response.status).isEqualTo(409)
        assertThat(response.contentAsString).contains("EAT409")
        assertThat(response.cookies).isEmpty()
    }

    @Test
    fun `should tell how the verification is going`() {
        val token = signUp(email).cookie(VERIFICATION_TOKEN_COOKIE)
        assertThat(verificationContext(token)).contains("FOUND", "REGISTRATION_REQUEST", "\"attempts\":0")

        enterCode(if (codeFor(email) == "0000") "1111" else "0000", token)
        assertThat(verificationContext(token)).contains("FOUND", "\"attempts\":1")

        enterCode(codeFor(email), token)
        assertThat(verificationContext(token)).contains("USED")
        assertThat(verificationContext(Cookie(VERIFICATION_TOKEN_COOKIE, "broken"))).contains("NOT_FOUND")
        assertThat(verificationContext(null)).contains("SESSION_EXPIRED")
    }

    @Test
    fun `should drop the code of another user at the login`() {
        val token = signUp(email).cookie(VERIFICATION_TOKEN_COOKIE)
        val otherEmail = newEmail()
        signUp(otherEmail)

        assertThat(login(email, PASSWORD, token).getCookie(VERIFICATION_TOKEN_COOKIE)).isNull()
        assertThat(login(otherEmail, PASSWORD, token).cookie(VERIFICATION_TOKEN_COOKIE).maxAge).isZero()
    }

    @Test
    fun `should not tell a wrong password from an unknown email`() {
        signUp(email)

        val wrongPassword = login(email, "Password-2")
        val unknownEmail = login(newEmail(), PASSWORD)

        assertThat(listOf(wrongPassword, unknownEmail)).allSatisfy {
            assertThat(it.status).isEqualTo(401)
            assertThat(it.contentAsString).contains("AUF401")
            assertThat(it.cookies).isEmpty()
        }
    }

    @Test
    fun `should move an unverified user to a new email and send the code there`() {
        val signUp = signUp(email)
        val newEmail = newEmail()

        val change = changeEmail(newEmail, signUp.cookie(ACCESS_TOKEN_COOKIE))

        assertThat(change.status).isEqualTo(200)
        // the token names the user by the email, so the old one no longer works
        assertThat(currentUser(signUp.cookie(ACCESS_TOKEN_COOKIE)).status).isEqualTo(401)
        assertThat(currentUser(change.cookie(ACCESS_TOKEN_COOKIE)).contentAsString).contains(newEmail)
        val verified = enterCode(codeFor(newEmail), change.cookie(VERIFICATION_TOKEN_COOKIE))
        assertThat(verified.contentAsString).contains("SUCCESS")
        assertThat(emailVerified(newEmail)).isEqualTo("true")
    }

    @Test
    fun `should not move a user to a taken email`() {
        val takenEmail = testData.user().email
        val signUp = signUp(email)

        val change = changeEmail(takenEmail, signUp.cookie(ACCESS_TOKEN_COOKIE))

        assertThat(change.status).isEqualTo(409)
        assertThat(change.contentAsString).contains("EAT409")
        assertThat(currentUser(signUp.cookie(ACCESS_TOKEN_COOKIE)).contentAsString).contains(email)
        assertThat(mailsTo(takenEmail)).isEmpty()
    }

    @Test
    fun `should refuse a refresh token that is broken or has the old email`() {
        val signUp = signUp(email)
        changeEmail(newEmail(), signUp.cookie(ACCESS_TOKEN_COOKIE))

        assertThat(post("/auth/refresh", Cookie(REFRESH_TOKEN_COOKIE, "broken")).status).isEqualTo(401)
        assertThat(post("/auth/refresh", signUp.cookie(REFRESH_TOKEN_COOKIE)).status).isEqualTo(401)
    }

    @Test
    fun `should refuse a broken access token`() {
        assertThat(currentUser(Cookie(ACCESS_TOKEN_COOKIE, "broken")).status).isEqualTo(401)
    }

    private fun signUp(email: String) = post(
        "/auth/signup",
        json = """{"email": "$email", "name": "Stacy", "secret": "$PASSWORD", "languageId": "$languageId", "timezone": "UTC"}""",
    )

    private fun login(email: String, password: String, token: Cookie? = null) =
        post("/auth/login", token, """{"email": "$email", "secret": "$password", "timezone": "UTC"}""")

    private fun enterCode(code: String, token: Cookie) =
        post("/auth/verification/code", token, """{"code": "$code"}""")

    private fun changeEmail(email: String, accessToken: Cookie) =
        post("/auth/verification/email", accessToken, """{"email": "$email"}""")

    private fun verificationContext(token: Cookie?): String =
        mockMvc.get("/auth/verification/context") { token?.let { cookie(it) } }.andReturn().response.contentAsString

    private fun currentUser(accessToken: Cookie): MockHttpServletResponse =
        mockMvc.get("/api/users/me") { cookie(accessToken) }.andReturn().response

    private fun post(url: String, cookie: Cookie? = null, json: String? = null): MockHttpServletResponse =
        mockMvc.post(url) {
            contentType = MediaType.APPLICATION_JSON
            cookie?.let { cookie(it) }
            content = json
        }.andReturn().response

    private fun MockHttpServletResponse.cookie(name: String): Cookie = checkNotNull(getCookie(name)) { "No $name" }

    private fun mailsTo(email: String): List<Mail> = mockingDetails(mailClient).invocations
        .filter { it.getArgument<Recipient>(0).email == email }
        .map { it.getArgument(1) }

    /** The code is the only paragraph of the email with nothing but digits */
    private fun codeFor(email: String): String {
        val mail = mailsTo(email).filterIsInstance<Mail.SecurityMail>().last()
        return checkNotNull(Regex(""">(\d+)</p>""").find(mail.htmlContent)) { "No code in the email" }.groupValues[1]
    }

    private fun emailVerified(email: String) =
        testData.text("SELECT email_verified::text FROM astro_user WHERE email = ?", email)

    private val languageId get() = testData.number("SELECT min(id) FROM language")

    private fun newEmail() = "${UUID.randomUUID()}@test.com"
}
