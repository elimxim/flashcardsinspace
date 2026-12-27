package com.github.elimxim.flashcardsinspace.auth.verification

import com.github.elimxim.flashcardsinspace.user.User
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.ZonedDateTime

@Entity
@Table(name = "verification_intent")
class VerificationIntent(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false)
    val email: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var type: VerificationType,

    @Column(nullable = false, columnDefinition = "CHAR(64)")
    @JdbcTypeCode(SqlTypes.CHAR)
    val tokenHash: String,

    @Column(nullable = true)
    val code: String? = null,

    @Column(nullable = false)
    var attempts: Int = 0,

    @Column(nullable = false)
    val createdAt: ZonedDateTime,

    @Column(nullable = false)
    val expiresAt: ZonedDateTime,

    @Column(nullable = true)
    var usedAt: ZonedDateTime? = null,

    @Column(nullable = true)
    var lastUpdatedAt: ZonedDateTime? = null,

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    var user: User,
)

enum class VerificationType {
    REGISTRATION_REQUEST,
    PASSWORD_RESET_REQUEST,
    PASSWORD_RESET_ACCESS,
}

fun VerificationIntent.isUsed(): Boolean = usedAt != null

fun VerificationIntent.isExpired(): Boolean = expiresAt.isBefore(ZonedDateTime.now())
