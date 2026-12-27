package com.github.elimxim.flashcardsinspace.user

import com.github.elimxim.flashcardsinspace.language.Language
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpForbiddenException
import com.github.elimxim.flashcardsinspace.shared.UserIdentity
import jakarta.persistence.*
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails
import java.time.ZonedDateTime

@Entity
@Table(name = "astro_user")
class User(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    override val id: Long = 0,

    @Column(nullable = false, unique = true)
    var email: String,

    @Column(nullable = false)
    var emailVerified: Boolean,

    @Column(nullable = false)
    var name: String,

    @Column(nullable = false)
    var secret: String,

    @Column(nullable = false)
    var roles: String,

    @Column(nullable = false)
    var registeredAt: ZonedDateTime,

    @Column(nullable = true)
    var lastLoginAt: ZonedDateTime? = null,

    @Column(nullable = true)
    var lastUpdatedAt: ZonedDateTime? = null,

    @Column(nullable = false)
    var timezone: String = "UTC",

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "language_id", referencedColumnName = "id")
    var language: Language,

    ) : UserIdentity, UserDetails {
    override fun getAuthorities(): Collection<GrantedAuthority> =
        roles.split(",").map { SimpleGrantedAuthority(it.trim()) }

    override fun getPassword(): String = secret
    override fun getUsername(): String = email
    override fun isAccountNonExpired(): Boolean = true
    override fun isAccountNonLocked(): Boolean = true
    override fun isCredentialsNonExpired(): Boolean = true
    override fun isEnabled(): Boolean = true
}

fun User.checkVerified() {
    if (!this.emailVerified) {
        throw HttpForbiddenException(ApiErrorCode.UFO403, "User ${this.id} is not verified")
    }
}
