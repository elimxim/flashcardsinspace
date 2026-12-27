package com.github.elimxim.flashcardsinspace.auth.token

import com.github.elimxim.flashcardsinspace.auth.security.JwtProperties
import com.github.elimxim.flashcardsinspace.auth.security.SecurityProperties
import io.mockk.every
import io.mockk.mockk
import jakarta.servlet.http.Cookie
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import java.util.Base64

class JwtAuthFilterTest {
    private val stacy = User("stacy@example.com", "secret", emptyList())
    private val userDetailsService = mockk<UserDetailsService>()
    private val filter = JwtAuthFilter(jwtService(), userDetailsService)

    @BeforeEach
    fun setUp() {
        SecurityContextHolder.clearContext()
        every { userDetailsService.loadUserByUsername(stacy.username) } returns stacy
    }

    @AfterEach
    fun tearDown() = SecurityContextHolder.clearContext()

    @Test
    fun `should log in the user of a valid token`() {
        assertThat(userAfter(accessToken(jwtService()))).isEqualTo(stacy)
    }

    @Test
    fun `should log in nobody without a token`() {
        assertThat(userAfter(token = null)).isNull()
    }

    @Test
    fun `should log in nobody with a broken token`() {
        assertThat(userAfter("broken")).isNull()
    }

    @Test
    fun `should log in nobody with an expired token`() {
        assertThat(userAfter(accessToken(jwtService(expirationMs = -1000)))).isNull()
    }

    @Test
    fun `should log in nobody with a token signed with another key`() {
        assertThat(userAfter(accessToken(jwtService(keyByte = 2)))).isNull()
    }

    @Test
    fun `should log in nobody when the user is gone`() {
        every { userDetailsService.loadUserByUsername(stacy.username) } throws UsernameNotFoundException("gone")

        assertThat(userAfter(accessToken(jwtService()))).isNull()
    }

    /** The request always goes on: whether it needs a login is decided later */
    private fun userAfter(token: String?): Any? {
        val request = MockHttpServletRequest()
        token?.let { request.setCookies(Cookie(ACCESS_TOKEN_COOKIE, it)) }
        val chain = MockFilterChain()

        filter.doFilter(request, MockHttpServletResponse(), chain)

        assertThat(chain.request).isEqualTo(request)
        return SecurityContextHolder.getContext().authentication?.principal
    }

    private fun accessToken(jwtService: JwtService, user: UserDetails = stacy): String {
        val response = MockHttpServletResponse()
        jwtService.setCookies(user, response)
        return response.getCookie(ACCESS_TOKEN_COOKIE)!!.value
    }

    private fun jwtService(expirationMs: Long = 60_000, keyByte: Byte = 1) = JwtService(
        SecurityProperties(
            jwt = JwtProperties(
                secret = Base64.getEncoder().encodeToString(ByteArray(64) { keyByte }),
                accessTokenExpirationMs = expirationMs,
                refreshTokenExpirationMs = expirationMs,
            ),
            verificationTokens = mockk(),
        )
    ).apply { init() }
}
